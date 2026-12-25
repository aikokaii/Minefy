package dev.minefy;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.server.packs.PackResources;

final class GameAccess {
    private GameAccess() {}

    static void open(Screen screen) {
        Minecraft.getInstance().gui.setScreen(screen);
    }

    static ToastManager toasts() {
        return Minecraft.getInstance().gui.toastManager();
    }

    static PackResources resources() {
        return Minecraft.getInstance().getVanillaPackResources().fullResources();
    }
}
