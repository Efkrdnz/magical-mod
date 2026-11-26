package com.efkrdnz.magical.mixin;

import com.efkrdnz.magical.client.inscription.InscriptionLayer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An inscribed item wears what is cut into it, wherever it is drawn. */
@Mixin(ItemModelResolver.class)
abstract class ItemModelResolverMixin {
    @Inject(method = "updateForTopItem", at = @At("TAIL"))
    private void magical$inscribed(ItemStackRenderState state, ItemStack stack, ItemDisplayContext context, boolean leftHand, Level level,
            LivingEntity entity, int seed, CallbackInfo info) {
        InscriptionLayer.add(state, stack);
    }
}
