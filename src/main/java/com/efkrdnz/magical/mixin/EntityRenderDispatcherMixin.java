package com.efkrdnz.magical.mixin;

import com.efkrdnz.magical.client.kinesis.finish.ClientFinishers;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A body in a finisher is drawn by its finisher: the model, its shadow and its name are not drawn as well. A body
 * in a rift the viewer is not in is not drawn at all.
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void magical$hideFinished(E entity, Frustum frustum, double x, double y, double z, CallbackInfoReturnable<Boolean> result) {
        if (ClientFinishers.hides(entity) || com.efkrdnz.magical.client.rend.ClientRift.hides(entity)) {
            result.setReturnValue(false);
        }
    }
}
