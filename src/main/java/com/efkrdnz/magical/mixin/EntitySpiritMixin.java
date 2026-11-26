package com.efkrdnz.magical.mixin;

import com.efkrdnz.magical.magic.skill.kinesis.soul.Spirits;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A plate or a tripwire does not feel somebody who is out of their body. */
@Mixin(Entity.class)
public abstract class EntitySpiritMixin {
    @Inject(method = "isIgnoringBlockTriggers", at = @At("HEAD"), cancellable = true)
    private void magical$weighsNothing(CallbackInfoReturnable<Boolean> info) {
        if ((Object) this instanceof Player player && Spirits.isOut(player)) {
            info.setReturnValue(true);
        }
    }
}
