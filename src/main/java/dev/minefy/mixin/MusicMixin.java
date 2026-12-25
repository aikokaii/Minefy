package dev.minefy.mixin;

import dev.minefy.Player;
import net.minecraft.client.sounds.MusicManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MusicManager.class)
abstract class MusicMixin {
    @Inject(method = {"tick", "startPlaying"}, at = @At("HEAD"), cancellable = true)
    private void minefy$holdVanilla(CallbackInfo ci) {
        if (Player.active()) ci.cancel();
    }
}
