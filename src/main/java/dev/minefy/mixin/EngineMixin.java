package dev.minefy.mixin;

import dev.minefy.Player;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SoundEngine.class)
abstract class EngineMixin {
    @Shadow @Final private ChannelAccess channelAccess;
    @Shadow private boolean loaded;

    @Inject(method = "tick", at = @At("TAIL"))
    private void minefy$tick(boolean paused, CallbackInfo ci) {
        if (Player.active()) Player.get().tick(channelAccess, loaded);
    }

    @Inject(method = "stopAll", at = @At("HEAD"))
    private void minefy$reset(CallbackInfo ci) {
        if (Player.active()) Player.get().engineReset();
    }

    @Inject(method = "resume", at = @At("TAIL"))
    private void minefy$resume(CallbackInfo ci) {
        if (Player.active()) Player.get().afterResume();
    }
}
