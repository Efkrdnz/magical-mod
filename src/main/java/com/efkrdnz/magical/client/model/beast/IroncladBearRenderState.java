package com.efkrdnz.magical.client.model.beast;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

/**
 * What {@link IroncladBearModel} needs for one frame. The renderer's {@code extractRenderState}
 * copies the entity's rank (1-5) and its {@link AnimationState}s here; the entity starts and stops
 * those states on the server's word (an entity event or synced data), as vanilla's Warden and
 * Breeze do.
 */
public class IroncladBearRenderState extends LivingEntityRenderState {
	public int rank = 1;
	/** The plates as the wire carries them (PlateArmour.pack): which show, how cracked, which are hot. */
	public int plates;
	/** How full the back is of kept magic, 0..1: the seams light with it. */
	public float stored;
	/** BeastAge ordinal, its pace (the animations' speed) and how strong its glow is. */
	public int age = 1;
	public float pace = 1.0F;
	public float glow = 1.0F;
	public final AnimationState idle = new AnimationState();
	public final AnimationState run = new AnimationState();
	public final AnimationState charge = new AnimationState();
	public final AnimationState swipeLeft = new AnimationState();
	public final AnimationState swipeRight = new AnimationState();
	public final AnimationState rearSlam = new AnimationState();
	public final AnimationState rearSlamQuick = new AnimationState();
	public final AnimationState chargeWindup = new AnimationState();
	public final AnimationState stagger = new AnimationState();
	public final AnimationState brace = new AnimationState();
	public final AnimationState shakeOff = new AnimationState();
	public final AnimationState ironfall = new AnimationState();
	public final AnimationState hurt = new AnimationState();
	public final AnimationState death = new AnimationState();
}
