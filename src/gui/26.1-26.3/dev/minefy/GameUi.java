package dev.minefy;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** Minecraft 26.1-26.3 UI callbacks. The player and library are shared across versions. */
public final class GameUi {
    private GameUi() {}

    public static boolean visible(AbstractWidget widget) {
        return widget.visible;
    }

    abstract static class Panel extends Screen {
        Panel(Component title) { super(title); }

        protected abstract void drawPanel(GuiGraphicsExtractor g);

        @Override public final void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
            drawPanel(g);
            super.extractRenderState(g, mouseX, mouseY, partialTick);
        }
    }

    abstract static class Note extends Button {
        Note(int x, int y, int w, int h, Component title, OnPress action) {
            super(x, y, w, h, title, action, DEFAULT_NARRATION);
        }

        protected abstract void drawNote(GuiGraphicsExtractor g);

        @Override protected final void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
            drawNote(g);
        }
    }

    abstract static class Control extends AbstractWidget {
        Control(int x, int y, int w, int h, Component title) {
            super(x, y, w, h, title);
        }

        protected abstract void drawControl(GuiGraphicsExtractor g, boolean hot);

        @Override protected final void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
            drawControl(g, isHoveredOrFocused());
        }

        private boolean pressed;
        final boolean held(KeyEvent event) {
            boolean prior = pressed;
            pressed = true;
            return prior;
        }
        @Override public boolean keyReleased(KeyEvent event) {
            if (event.isSelection()) pressed = false;
            return super.keyReleased(event);
        }
        @Override public void setFocused(boolean focused) {
            if (!focused) pressed = false;
            super.setFocused(focused);
        }
    }
}
