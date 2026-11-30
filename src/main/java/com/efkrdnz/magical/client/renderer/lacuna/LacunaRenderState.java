package com.efkrdnz.magical.client.renderer.lacuna;

import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

/** What the Lacuna's renderer reads off it for one frame. */
public final class LacunaRenderState extends HumanoidRenderState {
    boolean casting;
    float crack;
    float dying;
    float time;
    float bodyYaw;
}
