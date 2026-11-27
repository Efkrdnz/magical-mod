package com.efkrdnz.magical.client.model.beast;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

/**
 * What {@link ThunderhornWolfModel} needs for one frame. The renderer's {@code extractRenderState}
 * copies the entity's rank (1-5) and its {@link AnimationState}s here; the entity starts and stops
 * those states on the server's word (an entity event or synced data), as vanilla's Warden and
 * Breeze do.
 */
public class ThunderhornWolfRenderState extends LivingEntityRenderState {
    /** 0 a wolf; 1 running as lightning; 2 hanging in the sky as it (ThunderhornWolfEntity.boltForm). */
    public byte bolt;
    public int rank = 1;
    /** Lit levels of the horn gauge; the glow pass draws only those segments. */
    public int charges;
    /** The age's ordinal (BeastAge): its coat, pace and posture. */
    public int age = 1;
    /** How fast the idle and the walk play: a Yearling quick, a Grizzled slow. */
    public float pace = 1.0F;
    /** The glow's strength by age (BeastAge.glow): over 1 adds a second pass. */
    public float glow = 1.0F;
    /** The aura of arcs round the body, 0 to 1 ({@code ThunderhornRules.aura}). */
    public float aura;
    public int auraSeed;
    public long auraTime;
    public final AnimationState idle = new AnimationState();
    public final AnimationState run = new AnimationState();
    public final AnimationState bite = new AnimationState();
    public final AnimationState spitBolt = new AnimationState();
    public final AnimationState callStrike = new AnimationState();
    public final AnimationState dashWindup = new AnimationState();
    public final AnimationState dash = new AnimationState();
    public final AnimationState dodgeLeft = new AnimationState();
    public final AnimationState dodgeRight = new AnimationState();
    public final AnimationState overcharge = new AnimationState();
    public final AnimationState hurt = new AnimationState();
    public final AnimationState death = new AnimationState();
}
