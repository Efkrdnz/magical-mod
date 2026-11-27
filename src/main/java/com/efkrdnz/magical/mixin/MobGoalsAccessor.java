package com.efkrdnz.magical.mixin;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Reaches a mob's target selector, which vanilla keeps protected: the beast arena hands an iron golem
 * it spawned the same foe goal the beasts carry ({@code BeastArena.foeGoal}), so a golem side fights
 * golems and beasts alike rather than only what vanilla calls an enemy.
 */
@Mixin(Mob.class)
public interface MobGoalsAccessor {
    @Accessor("targetSelector")
    GoalSelector magical$targetSelector();
}
