package com.efkrdnz.magical.mixin;

import com.efkrdnz.magical.magic.skill.kinesis.soul.Spirits;
import net.minecraft.world.entity.player.Player;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A player who is out of their body goes through things, as a spectator does: the one line that decides it is asked again. */
@Mixin(Player.class)
public abstract class PlayerSpiritMixin {
    @Inject(method = "tick", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/player/Player;noPhysics:Z", opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER, ordinal = 0))
    private void magical$passThrough(CallbackInfo info) {
        Player player = (Player) (Object) this;
        if (!Spirits.none(player.level().isClientSide) && Spirits.isOut(player)) {
            player.noPhysics = true;
            player.setOnGround(false);
        }
    }
}
