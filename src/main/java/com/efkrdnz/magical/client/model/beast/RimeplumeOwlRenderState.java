package com.efkrdnz.magical.client.model.beast;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

/**
 * What {@link RimeplumeOwlModel} needs for one frame. The renderer's {@code extractRenderState}
 * copies the entity's rank (1-5), its gaze and its {@link AnimationState}s here; the entity starts
 * and stops those states on the server's word (an entity event or synced data), as vanilla's
 * Warden and Breeze do.
 *
 * <p>There is no state for {@code walk}: the model drives it from limb swing whenever neither
 * {@link #fly} nor {@link #glide} is started.
 */
public class RimeplumeOwlRenderState extends LivingEntityRenderState {
	public int rank = 1;
	/** BeastAge ordinal, its pace (the gaits' speed) and how strong its glow is. */
	public int age = 1;
	public float pace = 1.0F;
	public float glow = 1.0F;
	/** The Glacial Gaze: 0 off, 1 the aiming line, 2 the beam; where it ends, relative to the owl's feet. */
	public byte beam;
	public net.minecraft.world.phys.Vec3 beamEnd = net.minecraft.world.phys.Vec3.ZERO;
	public long beamTime;
	/**
	 * Which way the head is turned from the body, in degrees, with the sign of vanilla's head yaw
	 * (positive turns it to the owl's right).
	 * This is the gauge. Copy the entity's own gaze here; for an ordinary head look, copy
	 * {@link #yRot}. The model clamps it to {@link RimeplumeOwlModel#MAX_GAZE}.
	 */
	public float gaze;
	public final AnimationState idle = new AnimationState();
	public final AnimationState fly = new AnimationState();
	public final AnimationState glide = new AnimationState();
	/** The {@code gaze} animation: the locked stare while the owl's look is freezing something. */
	public final AnimationState stare = new AnimationState();
	public final AnimationState swoop = new AnimationState();
	public final AnimationState quillVolley = new AnimationState();
	public final AnimationState headSnap = new AnimationState();
	public final AnimationState wingEyes = new AnimationState();
	public final AnimationState screech = new AnimationState();
	public final AnimationState rake = new AnimationState();
	public final AnimationState takeoff = new AnimationState();
	public final AnimationState land = new AnimationState();
	public final AnimationState deadStillness = new AnimationState();
	public final AnimationState hurt = new AnimationState();
	public final AnimationState death = new AnimationState();
}
