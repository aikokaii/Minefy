package dev.minefy;

import com.mojang.blaze3d.audio.Channel;
import com.mojang.blaze3d.audio.Library.Pool;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.sounds.SoundSource;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

public final class Player {
    private static Player instance;
    public static Player get() {
        if (instance == null) instance = new Player();
        return instance;
    }
    public static boolean active() { return instance != null && instance.queue.current() != null; }

    final Library library = new Library(FabricLoader.getInstance().getConfigDir().resolve("minefy.json"));
    final PlayQueue queue = library.queue;
    private final Minecraft mc = Minecraft.getInstance();
    private CompletableFuture<VorbisStream> loading;
    private ChannelAccess.ChannelHandle handle;
    private ByteBuffer encoded;
    private float volume = -1;
    int lastVolume = 50;
    private long duration, offset, generation;
    private Track lastStarted;
    // The sound thread publishes the start time only after OpenAL is actually playing.
    private static final class Start { volatile long nanos; }
    private Start start;
    private int waitingTicks;
    boolean paused;
    String error = "";

    private Player() {}

    // Keep titles in English even when Minecraft is using a different language.
    private JsonObject english;
    private JsonObject englishLabels() {
        if (english != null) return english;
        var file = GameAccess.resources().getResource(
                PackType.CLIENT_RESOURCES, Identifier.withDefaultNamespace("lang/en_us.json"));
        if (file != null) {
            try (var reader = new InputStreamReader(file.get(), StandardCharsets.UTF_8)) {
                english = JsonParser.parseReader(reader).getAsJsonObject();
                return english;
            } catch (IOException | RuntimeException e) {
                LoggerFactory.getLogger("Minefy").warn("Could not load English song titles", e);
            }
        }
        return new JsonObject();
    }

    /** Ask the built-in pack directly, so a server or a resource pack cannot add or replace songs. */
    Map<String, Track> scan() {
        var found = new HashMap<String, Track>();
        var base = GameAccess.resources();
        var labels = englishLabels();
        for (String folder : List.of("sounds/music", "sounds/records")) {
            base.listResources(PackType.CLIENT_RESOURCES, "minecraft", folder, (id, supplier) -> {
                String path = id.getPath();
                if (!path.endsWith(".ogg") || !path.startsWith(folder + "/")) return;
                String key = Track.key(path);
                String label = labels.has(key) ? labels.get(key).getAsString()
                        : path.substring(path.lastIndexOf('/') + 1, path.length() - 4).replace('_', ' ');
                found.put(path, Track.from(path, label));
            });
        }
        var sorted = new LinkedHashMap<String, Track>();
        found.values().stream().sorted(Comparator.comparing(Track::disc)
                        .thenComparing(Track::title, String.CASE_INSENSITIVE_ORDER))
                .forEach(song -> sorted.put(song.path(), song));
        return sorted;
    }

    void play(List<Track> songs, Track selected) {
        if (songs.isEmpty()) return;
        if (!active()) mc.getMusicManager().stopPlaying();
        queue.start(songs, selected);
        restart();
    }

    void skip(boolean forward) {
        if (!active()) return;
        if (forward) queue.advance(true);
        else queue.previous();
        restart();
    }

    void stop() {
        queue.clear();
        restart();
    }

    void toggleNowPlaying() {
        library.toggleNowPlaying();
        if (!library.nowPlaying()) SongToast.dismiss();
    }

    // Wait for a successful audio start. A seek, a resume or a device reset
    // replaces the stream but does not change the song.
    private void announceStart() {
        if (start == null || start.nanos == 0 || queue.current().equals(lastStarted)) return;
        lastStarted = queue.current();
        if (library.nowPlaying()) SongToast.show(lastStarted);
    }

    private void restart() {
        if (!active()) {
            lastStarted = null;
            SongToast.dismiss();
        }
        generation++;
        release();
        encoded = null;
        duration = offset = 0;
        paused = false;
        error = "";
    }

    private void release() {
        if (handle != null) handle.execute(Channel::stop);
        handle = null;
        if (loading != null) loading.thenAccept(VorbisStream::close);
        loading = null;
        start = null;
        waitingTicks = 0;
    }

    long generation() { return generation; }
    long durationMs() { return duration; }
    long positionMs() {
        long now = start == null ? 0 : start.nanos;
        long elapsed = now == 0 ? 0 : Math.max(0, System.nanoTime() - now) / 1_000_000L;
        return Math.min(duration, offset + elapsed);
    }

    void seek(long millis) {
        if (!active() || duration <= 0) return;
        // Queued OpenAL buffers contain the old position. Replace that channel on the next
        // tick, keeping both the queue and the user's pause state intact.
        release();
        offset = Math.clamp(millis, 0L, duration);
    }

    void pauseOrResume() {
        if (!active()) return;
        paused = !paused;
        if (handle == null) return;
        if (paused) {
            offset = positionMs();
            start = null;
            handle.execute(Channel::pause);
        } else {
            updateVolume();
            Start resumed = start = new Start();
            handle.execute(c -> {
                c.unpause();
                resumed.nanos = System.nanoTime();
            });
        }
    }

    private CompletableFuture<VorbisStream> openAt(long target) {
        ByteBuffer cached = encoded;
        var file = GameAccess.resources().getResource(PackType.CLIENT_RESOURCES,
                Identifier.withDefaultNamespace(queue.current().path()));
        return CompletableFuture.supplyAsync(() -> {
            try {
                ByteBuffer data = cached;
                if (data == null) {
                    if (file == null) throw new IOException("Missing music file");
                    try (var input = file.get()) {
                        byte[] bytes = input.readAllBytes();
                        if (bytes.length == 0) throw new IOException("Empty music file");
                        data = ByteBuffer.allocateDirect(bytes.length).put(bytes).flip();
                    }
                }
                return new VorbisStream(data, target);
            } catch (IOException ex) {
                throw new CompletionException(ex);
            }
        });
    }

    /** The game resumes every channel when leaving Esc. Keep a user-paused song paused. */
    public void afterResume() {
        if (paused && handle != null) handle.execute(Channel::pause);
    }

    /** World and audio device transitions invalidate the game-owned channels. */
    public void engineReset() {
        offset = positionMs();
        handle = null;
        start = null;
        waitingTicks = 0;
    }

    void updateVolume() {
        if (handle == null) return;
        float gain = mc.options.getFinalSoundSourceVolume(SoundSource.MUSIC);
        if (gain == volume) return;
        volume = gain;
        handle.execute(c -> c.setVolume(gain));
    }

    public void tick(ChannelAccess channels, boolean loaded) {
        if (!active() || (paused && duration > 0)) return;
        if (!loaded) {
            if (++waitingTicks > 100) fail("Audio device unavailable");
            return;
        }
        if (handle != null) {
            if (handle.isStopped()) {
                handle = null;
                queue.advance(false);
                restart();
            } else {
                updateVolume();
                announceStart();
            }
            return;
        }

        if (duration > 0 && offset >= duration) {
            queue.advance(false);
            restart();
            return;
        }
        // Opening and seeking happen off the game thread. OpenAL stays on its own executor.
        VorbisStream stream = null;
        try {
            if (loading == null) {
                loading = openAt(offset);
                waitingTicks = 0;
                return;
            }
            if (!loading.isDone()) {
                if (++waitingTicks > 400) fail("Song loading timed out");
                return;
            }
            stream = loading.join();
            loading = null;
            encoded = stream.encoded();
            duration = stream.durationMs();
            if (paused) {
                stream.close();
                return;
            }
            handle = channels.createHandle(Pool.STREAMING).join();
            if (handle == null) {
                stream.close();
                fail("No free audio channel. Try again.");
                return;
            }
            float gain = mc.options.getFinalSoundSourceVolume(SoundSource.MUSIC);
            volume = gain;
            VorbisStream ready = stream;
            Start playing = start = new Start();
            handle.execute(channel -> {
                channel.setRelative(true);
                channel.disableAttenuation();
                channel.setPitch(1f);
                channel.setVolume(gain);
                channel.attachBufferStream(ready);
                channel.play();
                playing.nanos = System.nanoTime();
            });
            waitingTicks = 0;
        } catch (RuntimeException e) {
            if (stream != null) stream.close();
            LoggerFactory.getLogger("Minefy").warn("Unable to load {}", queue.current().path(), e);
            fail("Could not load song");
        }
    }

    private void fail(String message) { stop(); error = message; }
}
