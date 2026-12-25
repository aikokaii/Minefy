package dev.minefy;

import com.google.gson.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public final class Library {
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final class Data {
        LinkedHashSet<String> liked = new LinkedHashSet<>();
        LinkedHashMap<String, LinkedHashSet<String>> playlists = new LinkedHashMap<>();
        PlayQueue.Repeat repeat = PlayQueue.Repeat.OFF;
        boolean shuffle;
        boolean nowPlaying = true;
    }

    private final Path file;
    private Data data = new Data();
    private boolean readOnly;
    public String warning = "";
    public final PlayQueue queue;

    public Library(Path file) {
        this.file = file;
        if (Files.exists(file)) {
            try {
                Data d = JSON.fromJson(Files.readString(file), Data.class);
                if (d == null || d.liked == null || d.playlists == null || d.repeat == null
                        || d.playlists.containsValue(null)) throw new JsonParseException("Incomplete library data");
                data = d;
            } catch (IOException | RuntimeException error) {
                readOnly = true;
                warning = "Cannot read " + file.getFileName() + ". Changes are unsaved.";
            }
        }
        queue = new PlayQueue(data.shuffle, data.repeat, new Random());
    }

    public boolean nowPlaying() { return data.nowPlaying; }

    public void toggleNowPlaying() {
        data.nowPlaying = !data.nowPlaying;
        save();
    }

    public void save() {
        if (readOnly) return;
        data.repeat = queue.repeat();
        data.shuffle = queue.shuffled();
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(tmp, JSON.toJson(data) + "\n");
            try {
                Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
            warning = "";
        } catch (IOException ex) {
            warning = "Could not save minefy.json";
        }
    }

    public List<String> names() { return List.copyOf(data.playlists.keySet()); }
    public Set<String> ids(String name) {
        return Collections.unmodifiableSet(name == null ? data.liked : data.playlists.get(name));
    }

    public void toggle(String name, Track track) {
        var set = name == null ? data.liked : data.playlists.get(name);
        if (!set.add(track.path())) set.remove(track.path());
        save();
    }

    public boolean renameOrCreate(String oldName, String name) {
        name = name.strip();
        if (name.isEmpty() || name.length() > 32) return false;
        for (String existing : names()) {
            if (!existing.equals(oldName) && existing.equalsIgnoreCase(name)) return false;
        }
        if (oldName == null) {
            data.playlists.put(name, new LinkedHashSet<>());
        } else {
            if (!data.playlists.containsKey(oldName)) return false;
            var updated = new LinkedHashMap<String, LinkedHashSet<String>>();
            for (var entry : data.playlists.entrySet()) {
                updated.put(entry.getKey().equals(oldName) ? name : entry.getKey(), entry.getValue());
            }
            data.playlists = updated;
        }
        save();
        return true;
    }

    public void delete(String name) { data.playlists.remove(name); save(); }
}
