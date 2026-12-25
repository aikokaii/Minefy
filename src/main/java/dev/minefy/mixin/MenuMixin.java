package dev.minefy.mixin;

import dev.minefy.MinefyScreen;
import dev.minefy.GameUi;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.*;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({TitleScreen.class, PauseScreen.class})
abstract class MenuMixin extends Screen {
    protected MenuMixin(Component title) { super(title); }

    @Inject(method = "init()V", at = @At("TAIL"))
    private void minefy$addNote(CallbackInfo ci) {
        Screen here = this;
        if (here instanceof PauseScreen pause && !pause.showsPauseMenu()) return;
        int x = width - 26, firstY = 6;
        // The tutorial and advancement toasts occupy the upper right in a world.
        if (here instanceof PauseScreen) {
            firstY = height / 4 + 8;
            int best = height;
            for (var child : children()) {
                if (child instanceof Button button && GameUi.visible(button) && button.getWidth() >= 190
                        && button.getY() < best && button.getRight()+28 <= width) {
                    firstY = best = button.getY();
                    x = button.getRight()+4;
                }
            }
        }
        for (int attempt = 0; attempt < height/24+1; attempt++) {
            int y = firstY + attempt*24;
            if (y > height-22) {
                x = width-26;
                y = 6 + (attempt-1)*24;
            }
            boolean overlap = false;
            for (var child : children()) {
                if (child instanceof AbstractWidget w && GameUi.visible(w) && w.getRight() > x - 2
                        && w.getX() < x + 22 && w.getBottom() > y - 2 && w.getY() < y + 22) {
                    overlap = true;
                    break;
                }
            }
            if (!overlap) {
                addRenderableWidget(MinefyScreen.noteButton(here, x, y));
                return;
            }
        }
        addRenderableWidget(MinefyScreen.noteButton(here, width-26, 6));
    }
}
