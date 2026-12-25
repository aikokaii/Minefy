package dev.minefy;

/** The same animation clock drives position and opacity, including mid-slide reversals. */
final class ToastMotion {
    static final long SLIDE_NS = 600_000_000L;
    static final long EXIT_AFTER_NS = 4_000_000_000L;
    private boolean showing;
    private long changedAt;
    private float from;

    boolean showing() { return showing; }

    void setShowing(boolean show, long now) {
        if (show == showing) return;
        from = progress(now);
        changedAt = now;
        showing = show;
    }

    private float progress(long now) {
        float elapsed = Math.max(0L, now - changedAt) / (float) SLIDE_NS;
        return Math.clamp(from + (showing ? elapsed : -elapsed), 0f, 1f);
    }

    float opacity(long now) {
        float t = progress(now);
        return t * t * (3f - 2f * t);
    }

    static float slide(float opacity) {
        // Bring the text into view early and let it fade before it leaves the screen.
        float remaining = 1f - opacity;
        return 1f - remaining * remaining * remaining;
    }

    static int tint(int argb, float opacity) {
        return (Math.round((argb >>> 24) * opacity) << 24) | (argb & 0x00ffffff);
    }
}
