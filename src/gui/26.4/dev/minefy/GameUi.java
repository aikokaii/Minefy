package dev.minefy;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** Minecraft 26.4 UI callbacks. The player and library are shared across versions. */
public final class GameUi {
    private GameUi() {}

    public static boolean visible(AbstractWidget widget) {
        return widget.isVisible();
    }

    abstract static class Panel extends Screen {
        Panel(Component title) { super(title); }

        protected abstract void drawPanel(GuiGraphicsExtractor g);

        @Override public final void extractRenderState(GuiGraphicsExtractor g) {
            drawPanel(g);
            super.extractRenderState(g);
        }
    }

    abstract static class Note extends Button {
        Note(int x, int y, int w, int h, Component title, OnPress action) {
            super(x, y, w, h, title, action, DEFAULT_NARRATION);
        }

        protected abstract void drawNote(GuiGraphicsExtractor g);

        @Override protected final void extractContents(GuiGraphicsExtractor g) {
            drawNote(g);
        }
    }

    abstract static class Control extends AbstractWidget {
        Control(int x, int y, int w, int h, Component title) {
            super(x, y, w, h, title);
        }

        protected abstract void drawControl(GuiGraphicsExtractor g, boolean hot);

        @Override protected final void extractWidgetRenderState(GuiGraphicsExtractor g) {
            drawControl(g, isHighlighted());
        }

        final boolean held(KeyEvent event) { return event.repeat(); }
    }
}
