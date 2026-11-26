package com.efkrdnz.magical.mixin;

import com.efkrdnz.magical.client.soul.ClientSpirits;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** From inside rock a spectator sees the world, and so does somebody out of their body. */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererSpiritMixin {
    @ModifyArg(method = "renderLevel", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;setupRender(Lnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/culling/Frustum;ZZ)V"), index = 3)
    private boolean magical$seeThrough(boolean isSpectator) {
        return isSpectator || ClientSpirits.isOwnOut();
    }
}
