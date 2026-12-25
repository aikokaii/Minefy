package dev.minefy;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import static dev.minefy.ToastMotion.tint;

final class Widgets {
    static final int BASE = 0xff101821, PANEL = 0xff17242f, SOFT = 0xff213341, EDGE = 0xff354956;
    static final int OVER = 0xff314858, SELECT = 0xff19433f, INK = 0xff09241f, MINT = 0xff70edbe;
    static final int TEXT = 0xffedf6fa, SUB = 0xffa1b5c3, PINK = 0xffff879d, WARM = 0xffffcb78;

    enum Icon {
        SPEAKER("00001000100","00011000010","00111001001","11111000101","11111000101","11111000101","00111001001","00011000010","00001000100"),
        MUTED("00001000000","00011000000","00111010001","11111001010","11111000100","11111001010","00111010001","00011000000","00001000000"),
        NOTE("001111111","001111111","001000001","001000001","001000111","001000111","111000010","111000000","010000000"),
        HEART("011000110","111101111","111111111","111111111","011111110","001111100","000111000","000010000"),
        EMPTY("011000110","100101001","100010001","100000001","010000010","001000100","000101000","000010000"),
        DISC("001111100","011111110","111000111","110111011","110101011","110111011","111000111","011111110","001111100"),
        LIST("110111111","000000000","000000000","110111111","000000000","000000000","110111111"),
        ADD("000010000","000010000","000010000","111111111","000010000","000010000","000010000"),
        YES("000000001","000000011","000000110","100001100","110011000","011110000","001100000"),
        EDIT("000000011","000000111","000001110","000011100","000111000","001110000","011100000","111000000","110000000"),
        PLAY("011000000","011110000","011111100","011111111","011111111","011111100","011110000","011000000"),
        PAUSE("011100111","011100111","011100111","011100111","011100111","011100111","011100111","011100111"),
        NEXT("110000011","111100011","111111011","111111111","111111111","111111011","111100011","110000011"),
        PREV("110000011","110001111","110111111","111111111","111111111","110111111","110001111","110000011"),
        STOP("011111110","011111110","011111110","011111110","011111110","011111110","011111110"),
        SHUFFLE("00000001000","00000000100","11100011110","00010100100","00001001000","00010100100","11100011110","00000000100","00000001000"),
        REPEAT("00000001000","00000000100","01111111110","10000000100","10000000001","00100000001","01111111110","00100000000","00010000000"),
        BACK("000100000","001000000","010000000","111111111","010000000","001000000","000100000"),
        CLOSE("1000001","0100010","0010100","0001000","0010100","0100010","1000001");

        final String[] pixels;
        Icon(String... pixels) { this.pixels = pixels; }

        void draw(GuiGraphicsExtractor g, int cx, int cy, int color) {
            int x = cx - pixels[0].length()/2, y = cy - pixels.length/2;
            for (String row : pixels) {
                for (int i = 0; i < row.length();) {
                    if (row.charAt(i) == '0') { i++; continue; }
                    int j = i + 1;
                    while (j < row.length() && row.charAt(j) == '1') j++;
                    g.fill(x+i, y, x+j, y+1, color);
                    i = j;
                }
                y++;
            }
        }
    }

    static String fit(Font font, String text, int max) {
        return font.width(text) <= max ? text : font.plainSubstrByWidth(text, Math.max(0, max - font.width("..."))) + "...";
    }

    static void frame(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        frame(g, x, y, w, h, 1f);
    }

    static void frame(GuiGraphicsExtractor g, int x, int y, int w, int h, float opacity) {
        // Keep the shadow and outline outside the body to avoid stacking translucent layers.
        int shadow = tint(0x90000000, opacity), edge = tint(EDGE, opacity);
        g.fill(x+w+1, y+3, x+w+3, y+h+1, shadow);
        g.fill(x+3, y+h+1, x+w+3, y+h+3, shadow);
        g.fill(x-1, y-1, x+w+1, y, edge);
        g.fill(x-1, y+h, x+w+1, y+h+1, edge);
        g.fill(x-1, y, x, y+h, edge);
        g.fill(x+w, y, x+w+1, y+h, edge);
        g.fill(x, y, x+w, y+h, tint(BASE, opacity));
    }

    static void scrollBar(GuiGraphicsExtractor g, int x, int y, int h, int offset, int rows, int count) {
        if (count <= rows) return;
        int size = Math.max(9, h * rows / count);
        int pos = y + (h-size)*offset/(count-rows);
        g.fill(x, y, x+2, y+h, SOFT);
        g.fill(x, pos, x+2, pos+size, MINT);
    }

    static void disc(GuiGraphicsExtractor g, int x, int y, int color) {
        disc(g, x, y, color, 1f);
    }

    static void disc(GuiGraphicsExtractor g, int x, int y, int color, float opacity) {
        int label = tint(color, opacity), vinyl = tint(0xff091019, opacity);
        int edge = tint(EDGE, opacity);
        g.fill(x, y, x+28, y+28, tint(SOFT, opacity));
        for (int i=0; i<24; i++) {
            int r = (int)Math.round(Math.sqrt(144 - (i-11.5)*(i-11.5)));
            g.fill(x+14-r, y+2+i, x+14+r, y+3+i, vinyl);
        }
        g.fill(x+10, y+9, x+18, y+10, label);
        g.fill(x+9, y+10, x+19, y+18, label);
        g.fill(x+10, y+18, x+18, y+19, label);
        g.fill(x+13, y+13, x+15, y+15, tint(BASE, opacity));
        for (int i=0; i<4; i++) {
            g.fill(x+5+i, y+9-i, x+7+i, y+11-i, edge);
            g.fill(x+17+i, y+21-i, x+19+i, y+23-i, edge);
        }
    }

    @FunctionalInterface
    interface Painter { void draw(GuiGraphicsExtractor g, Tile t, boolean hot); }

    static final class Tile extends GameUi.Control {
        private final Runnable action;
        private final Painter painter;
        private String label = "";

        Tile(int x, int y, int w, int h, String label, Runnable action, Painter painter) {
            super(x, y, w, h, Component.literal(label));
            this.action = action;
            this.painter = painter;
            setTooltipDelay(java.time.Duration.ofMillis(420));
            describe(label, true);
        }
        void describe(String newLabel, boolean tooltip) {
            if (newLabel.equals(label)) return;
            label = newLabel;
            setMessage(Component.literal(label));
            setTooltip(tooltip ? Tooltip.create(getMessage()) : null);
        }
        @Override public void onClick(MouseButtonEvent e, boolean twice) { action.run(); }
        @Override public boolean keyPressed(KeyEvent e) {
            if (!isActive() || !e.isSelection()) return false;
            if (!held(e)) {
                playDownSound(Minecraft.getInstance().getSoundManager());
                action.run();
            }
            return true;
        }
        @Override protected void drawControl(GuiGraphicsExtractor g, boolean hot) {
            painter.draw(g, this, hot);
        }
        @Override protected void updateWidgetNarration(NarrationElementOutput out) { defaultButtonNarrationText(out); }
        int cx() { return getX() + getWidth()/2; }
        int cy() { return getY() + getHeight()/2; }
        void fill(GuiGraphicsExtractor g, int c) { g.fill(getX(), getY(), getRight(), getBottom(), c); }
    }

    static Tile textButton(int x, int y, int w, String label, int color, Runnable action) {
        return new Tile(x, y, w, 20, label, action, (g, t, hot) -> {
            t.fill(g, hot ? (color == MINT ? 0xffa5ffda : OVER) : color);
            Font f = Minecraft.getInstance().font;
            g.text(f, label, t.cx()-f.width(label)/2, t.cy()-4, color == MINT ? INK : TEXT, false);
        });
    }
}
