package com.efkrdnz.magical.mixin;

import com.efkrdnz.magical.client.fx.primordial.PrimordialScreen;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Runs the Primordial screen pass over the finished world, at the one place vanilla runs its own
 * post effects: after the level and the entity outlines, before the GUI. There is no event there.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Shadow
    @Final
    private CrossFrameResourcePool resourcePool;

    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;doEntityOutline()V", shift = At.Shift.AFTER))
    private void magical$primordialScreen(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        PrimordialScreen.process(resourcePool);
    }
}
