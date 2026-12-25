package dev.minefy;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;

import static dev.minefy.Widgets.*;

/** One replaceable top-right notification, sharing Minecraft's toast layout. */
final class SongToast implements Toast {
    private static final long DURATION = 4_000_000_000L;
    private static final int[] BARS = {3, 6, 9, 5, 3};
    private Track track;
    private long started;

    static void show(Track song) {
        var manager = GameAccess.toasts();
        SongToast toast = manager.getToast(SongToast.class, NO_TOKEN);
        if (toast == null) {
            toast = new SongToast();
            manager.addToast(toast);
        }
        toast.track = song;
        toast.started = System.nanoTime();
    }

    static void dismiss() {
        SongToast toast = GameAccess.toasts().getToast(SongToast.class, NO_TOKEN);
        if (toast != null) toast.track = null;
    }

    @Override public int width() { return 198; }
    @Override public int height() { return 46; }

    @Override public Visibility getWantedVisibility() {
        return track == null ? Visibility.HIDE : Visibility.SHOW;
    }

    @Override public void update(ToastManager manager, long visibleMillis) {
        if (System.nanoTime() - started >= DURATION) track = null;
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, Font font, long visibleMillis) {
        if (track == null) return;
        int w = width()-7;
        frame(g, 1, 6, w, 38);
        g.fill(1, 6, 4, 44, MINT);
        disc(g, 9, 11, track.disc() ? WARM : MINT);
        g.text(font, "Now Playing", 44, 10, MINT, false);
        g.text(font, fit(font, track.title(), w-49), 44, 21, TEXT, false);
        g.text(font, fit(font, track.artist(), w-49), 44, 32, SUB, false);
        for (int i=0; i<5; i++) {
            int height = BARS[i];
            int x = w-20+i*3;
            g.fill(x, 14-height/2, x+2, 14+(height+1)/2, MINT);
        }
    }
}
