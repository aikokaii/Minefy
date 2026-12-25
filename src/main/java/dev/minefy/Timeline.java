package dev.minefy;

/** Playback positions are in milliseconds. Each UI frame uses one position for both labels. */
final class Timeline {
    private Timeline() {}

    static String format(long millis) {
        long s = Math.max(0, millis) / 1000;
        return s/60 + ":" + (s%60 < 10 ? "0" : "") + s%60;
    }

    static String remaining(long millis, long duration) {
        return "-" + format(Math.max(0, duration - Math.clamp(millis, 0L, duration)) + 999L);
    }

    static long target(double mouse, int start, int end, long duration) {
        if (end <= start || duration <= 0) return 0;
        return Math.round(Math.clamp((mouse-start)/(end-start),0.0,1.0) * duration);
    }

    static int pixel(long millis, long duration, int start, int end) {
        if (duration <= 0 || end <= start) return start;
        return start + (int)Math.round((end-start) * (double)Math.clamp(millis,0L,duration) / duration);
    }
}
