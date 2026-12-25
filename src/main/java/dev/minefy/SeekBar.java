package dev.minefy;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;

import static dev.minefy.Widgets.*;

/** Preview on drag, then replace the stream once on release. */
final class SeekBar extends GameUi.Control {
    private final Player player;
    private long dragGeneration = -1;
    private long preview;

    SeekBar(Player player, int x, int y, int w) {
        super(x, y, w, 18, Component.literal("Seek"));
        this.player = player;
        refresh();
    }

    private boolean dragging() { return dragGeneration == player.generation(); }
    private long shown() { return dragging() ? preview : player.positionMs(); }
    private int start() { return getX() + 33; }
    private int end() { return getRight() - 38; }

    void refresh() {
        active = player.durationMs() > 0;
        if (!dragging() || !active) dragGeneration = -1;
    }

    private long at(double mouseX) {
        return Timeline.target(mouseX, start(), end(), player.durationMs());
    }

    @Override public void playDownSound(SoundManager sounds) {}

    @Override public void onClick(MouseButtonEvent event, boolean twice) {
        if (!active) return;
        dragGeneration = player.generation();
        preview = at(event.x());
    }

    @Override protected void onDrag(MouseButtonEvent event, double dx, double dy) {
        if (dragging()) preview = at(event.x());
    }

    @Override public void onRelease(MouseButtonEvent event) {
        if (dragging()) player.seek(at(event.x()));
        dragGeneration = -1;
    }

    @Override public boolean keyPressed(KeyEvent event) {
        if (!active || (!event.isLeft() && !event.isRight())) return false;
        player.seek(player.positionMs() + (event.isLeft() ? -5000 : 5000));
        return true;
    }

    @Override protected void drawControl(GuiGraphicsExtractor g, boolean hot) {
        var font = Minecraft.getInstance().font;
        long duration = player.durationMs(), pos = shown();
        int x = start(), end = end(), y = getY() + getHeight()/2;
        int cursor = Timeline.pixel(pos, duration, x, end);
        boolean highlight = active && (hot || dragging());
        int label = active ? TEXT : SUB;
        String left = Timeline.format(pos);
        String right = duration > 0 ? Timeline.remaining(pos, duration) : "-0:00";
        g.text(font, left, x-7-font.width(left), y-4, label, false);
        g.text(font, right, end+7, y-4, label, false);
        g.fill(x, y-1, end, y+1, active ? 0xff54636e : EDGE);
        if (cursor > x) g.fill(x, y-1, cursor, y+1, highlight ? MINT : 0xfffafafa);
        if (highlight) {
            g.fill(cursor-2, y-3, cursor+2, y+3, TEXT);
            g.fill(cursor-3, y-2, cursor+3, y+2, TEXT);
        }
    }

    @Override protected void updateWidgetNarration(NarrationElementOutput out) {
        out.add(NarratedElementType.TITLE, "Seek, " + Timeline.format(shown()) + " of "
                + Timeline.format(player.durationMs()));
        out.add(NarratedElementType.USAGE, "Use Left or Right to skip five seconds.");
    }
}
