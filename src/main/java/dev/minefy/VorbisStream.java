package dev.minefy;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import javax.sound.sampled.AudioFormat;
import net.minecraft.client.sounds.AudioStream;
import org.lwjgl.stb.STBVorbisInfo;
import org.lwjgl.system.MemoryStack;
import static org.lwjgl.stb.STBVorbis.*;

/**
 * Keep one compressed track in memory. Each seek opens an independent cursor
 * so the game can release the previous OpenAL channel on its own sound thread.
 */
final class VorbisStream implements AudioStream {
    private final ByteBuffer encoded;
    private final AudioFormat format;
    private long decoder;
    private final long durationMs;
    private final int frames;
    private int position;

    VorbisStream(ByteBuffer bytes, long offsetMs) throws IOException {
        encoded = bytes.asReadOnlyBuffer();
        try (var stack = MemoryStack.stackPush()) {
            var error = stack.callocInt(1);
            decoder = stb_vorbis_open_memory(encoded, error, null);
            if (decoder == 0) throw new IOException("Cannot open Vorbis stream (" + error.get(0) + ")");
            var info = stb_vorbis_get_info(decoder, STBVorbisInfo.malloc(stack));
            int rate = info.sample_rate(), channels = info.channels();
            frames = stb_vorbis_stream_length_in_samples(decoder);
            if (rate <= 0 || frames <= 0 || channels < 1 || channels > 2)
                throw new IOException("Unsupported Vorbis stream");
            format = new AudioFormat(rate, 16, channels, true, ByteOrder.nativeOrder() == ByteOrder.BIG_ENDIAN);
            durationMs = (frames * 1000L + rate - 1) / rate;
            long offset = Math.clamp(offsetMs, 0L, durationMs);
            position = (int)Math.min(frames - 1L, offset * rate / 1000);
            if (position > 0 && !stb_vorbis_seek(decoder, position))
                throw new IOException("Cannot seek to " + offsetMs + " ms");
        } catch (IOException | RuntimeException | Error ex) {
            close();
            throw ex;
        }
    }

    ByteBuffer encoded() { return encoded.asReadOnlyBuffer(); }
    long durationMs() { return durationMs; }
    @Override public AudioFormat getFormat() { return format; }

    @Override public ByteBuffer read(int byteCount) throws IOException {
        if (decoder == 0 || position >= frames) return null;
        int count = Math.min(frames-position, byteCount / format.getFrameSize());
        if (count <= 0) return null;
        ByteBuffer out = ByteBuffer.allocateDirect(count * format.getFrameSize()).order(ByteOrder.nativeOrder());
        int read = stb_vorbis_get_samples_short_interleaved(decoder, format.getChannels(), out.asShortBuffer());
        if (read <= 0) {
            position = frames;
            return null;
        }
        position += read;
        return out.limit(read * format.getFrameSize());
    }

    @Override public void close() {
        if (decoder == 0) return;
        stb_vorbis_close(decoder);
        decoder = 0;
        java.lang.ref.Reference.reachabilityFence(encoded);
    }
}
