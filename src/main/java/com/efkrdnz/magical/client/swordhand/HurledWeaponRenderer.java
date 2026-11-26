package com.efkrdnz.magical.client.swordhand;

import com.efkrdnz.magical.entity.steel.HurledWeaponEntity;
import com.efkrdnz.magical.magic.kinesis.steel.WeaponKind;
import com.efkrdnz.magical.magic.skill.kinesis.steel.SwordWeapons;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A pole in flight, or an arrow as long as a pillar: its picture twice, crosswise, so that it is never seen edge on. */
public final class HurledWeaponRenderer extends EntityRenderer<HurledWeaponEntity, HurledWeaponRenderer.State> {
    private static final float SPINS = 0.5F;
    /** How much of it is behind the place it is at, in flight and in what it has struck. */
    private static final float BEHIND = 0.5F;
    private static final double NEAR = 1.2D;
    private static final float STUCK_BEHIND = 0.92F;

    public static final class State extends EntityRenderState {
        ItemStack stack = ItemStack.EMPTY;
        WeaponKind kind = WeaponKind.SWORD;
        Vec3 way = new Vec3(0.0D, 0.0D, 1.0D);
        float length;
        boolean spins;
    }

    public HurledWeaponRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(HurledWeaponEntity entity, State state, float partial) {
        super.extractRenderState(entity, state, partial);
        state.stack = entity.stack();
        boolean isArrow = entity.state() == HurledWeaponEntity.ARROW || entity.state() == HurledWeaponEntity.STUCK;
        state.kind = isArrow ? WeaponKind.SWORD : SwordWeapons.kind(entity.stack());
        state.way = entity.way();
        // Straight off the eyes, or back at them, it would be the whole view.
        double far = entity.getPosition(partial).distanceTo(entityRenderDispatcher.camera.getPosition());
        state.length = entity.length() * (float) Mth.clamp((far - NEAR) / entity.length(), 0.0D, 1.0D);
        state.spins = entity.state() != HurledWeaponEntity.STUCK;
    }

    @Override
    public void render(State state, PoseStack pose, MultiBufferSource buffers, int light) {
        Vec3 side = state.way.cross(new Vec3(0.0D, 1.0D, 0.0D));
        side = side.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : side.normalize();
        Vec3 up = side.cross(state.way);
        pose.pushPose();
        Vec3 back = state.way.scale(-state.length * (state.spins ? BEHIND : STUCK_BEHIND));
        pose.translate(back.x, back.y, back.z);
        float turn = state.spins ? state.ageInTicks * SPINS : 0.6F;
        for (int i = 0; i < 2; i++) {
            double angle = turn + i * Math.PI * 0.5D;
            WeaponDraw.draw(pose, buffers, state.stack, state.kind, state.way, side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle))), state.length, light);
        }
        pose.popPose();
    }
}
