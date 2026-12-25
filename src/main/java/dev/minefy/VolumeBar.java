package dev.minefy;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;

import static dev.minefy.Widgets.*;

/** A second view of the game's Music option. Apply immediately, write once per drag. */
final class VolumeBar extends GameUi.Control {
    private final Player player;
    private final Minecraft mc = Minecraft.getInstance();
    private boolean dragging;
    private boolean dirty;

    VolumeBar(Player player, int x, int y, int width) {
        super(x, y, width, 18, Component.literal("Music volume"));
        this.player = player;
    }

    private int start() { return getX() + 4; }
    private int end() { return getRight() - 31; }

    int percent() {
        return Math.round(mc.options.getSoundSourceVolume(SoundSource.MUSIC) * 100f);
    }

    private void set(int value) {
        int before = percent();
        value = Math.clamp(value, 0, 100);
        if (before == value) return;
        if (before > 0 && !dragging) player.lastVolume = before;
        mc.options.getSoundSourceOptionInstance(SoundSource.MUSIC).set(value / 100.0);
        player.updateVolume();
        dirty = true;
    }

    void toggleMute() {
        set(percent() == 0 ? player.lastVolume : 0);
        save();
    }

    void save() {
        dragging = false;
        if (dirty) {
            mc.options.save();
            dirty = false;
        }
    }

    private void slide(MouseButtonEvent event) {
        set((int) Timeline.target(event.x(), start(), end(), 100));
    }

    @Override public void playDownSound(SoundManager sounds) {}

    @Override public void onClick(MouseButtonEvent event, boolean twice) {
        if (percent() > 0) player.lastVolume = percent();
        dragging = true;
        slide(event);
    }

    @Override protected void onDrag(MouseButtonEvent event, double dx, double dy) {
        if (dragging) slide(event);
    }

    @Override public void onRelease(MouseButtonEvent event) {
        if (!dragging) return;
        slide(event);
        save();
    }

    @Override public boolean keyPressed(KeyEvent event) {
        if (!event.isLeft() && !event.isRight()) return false;
        set(percent() + (event.isLeft() ? -5 : 5));
        save();
        return true;
    }

    @Override protected void drawControl(GuiGraphicsExtractor g, boolean hot) {
        int value = percent(), y = getY() + getHeight() / 2;
        int cursor = Timeline.pixel(value, 100, start(), end());
        var font = mc.font;
        String label = value + "%";
        g.fill(start(), y-1, end(), y+1, 0xff54636e);
        if (cursor > start()) g.fill(start(), y-1, cursor, y+1, MINT);
        int color = hot || dragging ? MINT : TEXT;
        g.fill(cursor-2, y-3, cursor+2, y+3, color);
        g.fill(cursor-3, y-2, cursor+3, y+2, color);
        g.text(font, label, getRight()-font.width(label), y-4, color, false);
    }

    @Override protected void updateWidgetNarration(NarrationElementOutput out) {
        out.add(NarratedElementType.TITLE, "Music volume, " + percent() + "%");
        out.add(NarratedElementType.USAGE, "Use Left or Right to adjust by five percent.");
    }
}
