package com.efkrdnz.magical.mixin;

import com.efkrdnz.magical.tower.site.TowerGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * No fluid flows into the overworld tower. A spreading fluid washes out what it flows into - drops a
 * torch, a button - before it writes itself, so the write the tower would refuse comes too late;
 * the spread is stopped before it begins.
 */
@Mixin(FlowingFluid.class)
public abstract class TowerFluidMixin {
    @Inject(method = "spreadTo", at = @At("HEAD"), cancellable = true)
    private void tower$spreadTo(LevelAccessor level, BlockPos pos, BlockState blockState, Direction direction, FluidState fluidState, CallbackInfo ci) {
        if (level instanceof Level real && TowerGuard.protects(real, pos)) {
            ci.cancel();
        }
    }
}
