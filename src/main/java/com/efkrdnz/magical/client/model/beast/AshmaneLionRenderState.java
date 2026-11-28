package com.efkrdnz.magical.client.model.beast;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

/**
 * What {@link AshmaneLionModel} needs for one frame. The renderer's {@code extractRenderState}
 * copies the entity's rank (1-5), its mane gauge (0-3) and its {@link AnimationState}s here; the
 * entity starts and stops those states on the server's word (an entity event or synced data), as
 * vanilla's Warden and Breeze do.
 *
 * <p>There is no state for {@code flames} or {@code walk}: the model plays the flame layer on
 * {@code ageInTicks} all the time, and drives the walk from limb swing whenever neither
 * {@link #stalk} nor {@link #run} is started.
 */
public class AshmaneLionRenderState extends LivingEntityRenderState {
	public int rank = 1;
	/** The mane gauge, 0 (bare ruff) to {@link AshmaneLionModel#MANE_MAX} (full mane and drape). */
	public int mane = AshmaneLionModel.MANE_MAX;
	/** BeastAge ordinal, its pace (the gaits' speed) and how strong its glow is. */
	public int age = 1;
	public float pace = 1.0F;
	public float glow = 1.0F;
	public final AnimationState idle = new AnimationState();
	public final AnimationState stalk = new AnimationState();
	public final AnimationState run = new AnimationState();
	public final AnimationState swipeLeft = new AnimationState();
	public final AnimationState swipeRight = new AnimationState();
	public final AnimationState spitEmber = new AnimationState();
	public final AnimationState roar = new AnimationState();
	public final AnimationState leapWindup = new AnimationState();
	public final AnimationState leap = new AnimationState();
	public final AnimationState answerFire = new AnimationState();
	public final AnimationState doused = new AnimationState();
	public final AnimationState sunRoar = new AnimationState();
	public final AnimationState hurt = new AnimationState();
	public final AnimationState death = new AnimationState();
}
