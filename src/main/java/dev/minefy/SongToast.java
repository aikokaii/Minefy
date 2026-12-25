package dev.minefy;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;

import static dev.minefy.Widgets.*;
import static dev.minefy.ToastMotion.tint;

/** One replaceable top-right notification, sharing Minecraft's toast layout. */
final class SongToast implements Toast {
    private final ToastMotion motion = new ToastMotion();
    private static final int[] BARS = {3, 6, 9, 5, 3};
    private Track track;
    private long started;
    private float opacity;

    static void show(Track song) {
        var manager = GameAccess.toasts();
        SongToast toast = manager.getToast(SongToast.class, NO_TOKEN);
        if (toast == null) {
            toast = new SongToast();
            manager.addToast(toast);
        }
        toast.track = song;
        toast.started = System.nanoTime();
        toast.motion.setShowing(true, toast.started);
    }

    static void dismiss() {
        SongToast toast = GameAccess.toasts().getToast(SongToast.class, NO_TOKEN);
        if (toast != null) toast.motion.setShowing(false, System.nanoTime());
    }

    @Override public int width() { return 198; }
    @Override public int height() { return 46; }

    @Override public Visibility getWantedVisibility() {
        return motion.showing() ? Visibility.SHOW : Visibility.HIDE;
    }

    @Override public void update(ToastManager manager, long visibleMillis) {
        long now = System.nanoTime();
        if (now - started >= ToastMotion.EXIT_AFTER_NS) motion.setShowing(false, now);
    }

    // Minecraft calls xPos just before drawing. Sample the clock once for the whole card.
    @Override public float xPos(int screenWidth, float visiblePortion) {
        opacity = motion.opacity(System.nanoTime());
        return screenWidth - width() * ToastMotion.slide(opacity);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, Font font, long visibleMillis) {
        // Keep the track through the exit. Very low text alpha can render as opaque.
        if (track == null || opacity < 4f / 255f) return;
        int w = width()-7;
        int accent = tint(MINT, opacity);
        frame(g, 1, 6, w, 38, opacity);
        g.fill(1, 6, 4, 44, accent);
        disc(g, 9, 11, track.disc() ? WARM : MINT, opacity);
        g.text(font, "Now Playing", 44, 10, accent, false);
        g.text(font, fit(font, track.title(), w-49), 44, 21, tint(TEXT, opacity), false);
        g.text(font, fit(font, track.artist(), w-49), 44, 32, tint(SUB, opacity), false);
        for (int i=0; i<5; i++) {
            int height = BARS[i];
            int x = w-20+i*3;
            g.fill(x, 14-height/2, x+2, 14+(height+1)/2, accent);
        }
    }
}
