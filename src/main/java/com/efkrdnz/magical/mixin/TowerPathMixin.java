package com.efkrdnz.magical.mixin;

import com.efkrdnz.magical.tower.site.TowerMobs;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Creatures keep out of the overworld tower unless they are chasing a player. Every cell a walking,
 * flying or amphibious mob plans through is typed here (the fly and amphibious evaluators inherit
 * this method), so a cell inside the tower answers BLOCKED to a creature with no reason to go in and
 * it routes round the doorway instead of through it.
 */
@Mixin(WalkNodeEvaluator.class)
public abstract class TowerPathMixin {
    @Inject(method = "getPathTypeOfMob(Lnet/minecraft/world/level/pathfinder/PathfindingContext;IIILnet/minecraft/world/entity/Mob;)Lnet/minecraft/world/level/pathfinder/PathType;",
            at = @At("HEAD"), cancellable = true)
    private void tower$keepOut(PathfindingContext context, int x, int y, int z, Mob mob, CallbackInfoReturnable<PathType> cir) {
        if (TowerMobs.barsPath(mob, x, y, z)) {
            cir.setReturnValue(PathType.BLOCKED);
        }
    }
}
