package dev.minefy;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.server.packs.PackResources;

final class GameAccess {
    private GameAccess() {}

    static void open(Screen screen) {
        Minecraft.getInstance().setScreen(screen);
    }

    static ToastManager toasts() {
        return Minecraft.getInstance().getToastManager();
    }

    static PackResources resources() {
        return Minecraft.getInstance().getVanillaPackResources();
    }
}
