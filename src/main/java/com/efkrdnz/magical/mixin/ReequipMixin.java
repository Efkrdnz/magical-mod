package com.efkrdnz.magical.mixin;

import com.efkrdnz.magical.inscription.Inscription;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.ClientHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** An inscribed item whose charge has changed is the same item still in the same hand: it does not bob. */
@Mixin(value = ClientHooks.class, remap = false)
abstract class ReequipMixin {
    @Inject(method = "shouldCauseReequipAnimation", at = @At("RETURN"), cancellable = true)
    private static void magical$sameItem(ItemStack from, ItemStack to, int slot, CallbackInfoReturnable<Boolean> info) {
        if (info.getReturnValueZ() && ItemStack.isSameItem(from, to)) {
            Inscription before = Inscription.of(from);
            Inscription after = Inscription.of(to);
            if (before != null && after != null && before.id().equals(after.id())) {
                info.setReturnValue(false);
            }
        }
    }
}
