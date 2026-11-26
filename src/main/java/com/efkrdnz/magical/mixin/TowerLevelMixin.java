package com.efkrdnz.magical.mixin;

import com.efkrdnz.magical.tower.site.TowerGuard;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The overworld tower's last line: every block write in a level ends in {@code setBlock}, so a write
 * that would change the tower is refused there, whoever asked for it - a hand, a mob, a fire, a skill
 * of this mod or of another. {@code destroyBlock} is refused before it starts, because it drops the
 * block's loot first and only then writes, and a refused write after the drop is a free block.
 */
@Mixin(Level.class)
public abstract class TowerLevelMixin {
    @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z", at = @At("HEAD"), cancellable = true)
    private void tower$setBlock(BlockPos pos, BlockState state, int flags, int recursionLeft, CallbackInfoReturnable<Boolean> cir) {
        if (TowerGuard.refusesChange((Level) (Object) this, pos, state)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;I)Z", at = @At("HEAD"), cancellable = true)
    private void tower$destroyBlock(BlockPos pos, boolean dropBlock, @Nullable Entity entity, int recursionLeft, CallbackInfoReturnable<Boolean> cir) {
        if (TowerGuard.protects((Level) (Object) this, pos)) {
            cir.setReturnValue(false);
        }
    }
}
