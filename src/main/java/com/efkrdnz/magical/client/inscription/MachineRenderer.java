package com.efkrdnz.magical.client.inscription;

import com.efkrdnz.magical.client.machine.ManaFlowDraw;
import com.efkrdnz.magical.inscription.ChargeCodec;
import com.efkrdnz.magical.inscription.Inscription;
import com.efkrdnz.magical.inscription.MachineBlockEntity;
import com.efkrdnz.magical.inscription.MachineKind;
import com.efkrdnz.magical.inscription.core.Charge;
import com.efkrdnz.magical.inscription.core.PlateKind;
import com.efkrdnz.magical.machine.core.TurretAim;
import com.efkrdnz.magical.registry.MagicalBlocks;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * A machine's moving and lit parts: the plate of its core (on a turret's pedestal, on a relay's top), a
 * turret's head turned the way it looks, the orb at its muzzle that grows with the slots it has ready,
 * and the thread to what it has in its sights.
 */
public final class MachineRenderer implements BlockEntityRenderer<MachineBlockEntity> {
    private static final float TURRET_CELL = 8.0F / 13.0F / 16.0F;
    private static final float RELAY_CELL = 12.0F / 13.0F / 16.0F;
    private static final float PEDESTAL_OUT = 5.0F / 16.0F + 0.003F;
    private static final float PEDESTAL_MIDDLE = 6.0F / 16.0F;
    private static final float RELAY_TOP = 4.0F / 16.0F + 0.003F;
    private static final PlatePlacement TURRET_PLATE = PlatePlacement.written(PlateKind.CORE, TURRET_CELL, 0.0F, 0.0F, 1.0F, 0.0F, cell -> true);
    private static final PlatePlacement RELAY_PLATE = PlatePlacement.written(PlateKind.CORE, RELAY_CELL, 0.0F, 0.0F, 1.0F, 0.0F, cell -> true);
    private static final float ORB_LEAST = 0.05F;
    private static final float ORB_A_SLOT = 0.025F;
    private static final int ORB_MOST_SLOTS = 6;
    private static final int SIGHTS = 0xFF8A5C;

    public MachineRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(MachineBlockEntity machine, float partial, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        Inscription inscription = machine.core().isEmpty() ? null : Inscription.of(machine.core());
        boolean turret = machine.kind() == MachineKind.TURRET;
        if (inscription != null && inscription.design().plate() == PlateKind.CORE && !inscription.design().isEmpty()) {
            Charge charge = ChargeCodec.of(machine.core());
            PlateFrame frame = turret ? front(machine.facing()) : top(machine.facing());
            PlateLight.draw(InscriptionLayer.laid(inscription, charge, turret ? TURRET_PLATE : RELAY_PLATE), frame, inscription, charge,
                    PlateLight.FINE, poses, buffers, light);
        }
        if (turret) {
            head(machine, partial, poses, buffers, light, inscription);
        }
    }

    private static void head(MachineBlockEntity machine, float partial, PoseStack poses, MultiBufferSource buffers, int light, Inscription inscription) {
        TurretAim aim = machine.shownAim(partial);
        poses.pushPose();
        poses.translate(0.5D, MachineBlockEntity.PIVOT, 0.5D);
        poses.mulPose(Axis.YP.rotationDegrees(-aim.yaw()));
        poses.mulPose(Axis.XP.rotationDegrees(aim.pitch()));
        poses.translate(-0.5D, -0.5D, -0.5D);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(MagicalBlocks.ARCANE_TURRET_HEAD.get().defaultBlockState(), poses, buffers, light,
                OverlayTexture.NO_OVERLAY);
        poses.popPose();
        if (inscription == null) {
            return;
        }
        Matrix4f pose = poses.last().pose();
        Vector3f eye = ManaFlowDraw.eye(pose);
        double[] look = aim.look();
        float reach = (float) MachineBlockEntity.MUZZLE;
        Vector3f muzzle = new Vector3f(0.5F + (float) look[0] * reach, (float) MachineBlockEntity.PIVOT + (float) look[1] * reach,
                0.5F + (float) look[2] * reach);
        ClientInscriptions.Live live = ClientInscriptions.of(inscription.id());
        float flare = live == null ? 0.0F : live.castFlash();
        int slots = Math.min(ORB_MOST_SLOTS, machine.ready());
        float radius = ORB_LEAST + ORB_A_SLOT * slots + 0.12F * flare;
        float alpha = slots > 0 || flare > 0.0F ? 0.9F : 0.35F;
        ManaFlowDraw.orb(ManaFlowDraw.buffer(buffers), pose, eye, muzzle, radius, ManaFlowDraw.MANA, alpha);
        Entity target = machine.targetId() < 0 || machine.getLevel() == null ? null : machine.getLevel().getEntity(machine.targetId());
        if (target != null) {
            Vec3 at = target.getPosition(partial).add(0.0D, target.getBbHeight() * 0.5D, 0.0D).subtract(Vec3.atLowerCornerOf(machine.getBlockPos()));
            ManaFlowDraw.thread(ManaFlowDraw.buffer(buffers), pose, eye, muzzle, new Vector3f((float) at.x, (float) at.y, (float) at.z), 0.06F,
                    SIGHTS, 0.6F);
        }
    }

    /** Upright on the pedestal's front, its top up. */
    private static PlateFrame front(Direction way) {
        Direction right = way.getCounterClockWise();
        return new PlateFrame(0.5F + way.getStepX() * PEDESTAL_OUT, PEDESTAL_MIDDLE, 0.5F + way.getStepZ() * PEDESTAL_OUT,
                right.getStepX(), 0.0F, right.getStepZ(), 0.0F, -1.0F, 0.0F, 0.0F, false);
    }

    /** Flat on the relay's top, its top toward the relay's front. */
    private static PlateFrame top(Direction way) {
        Direction down = way.getOpposite();
        Direction right = down.getCounterClockWise();
        return new PlateFrame(0.5F, RELAY_TOP, 0.5F, right.getStepX(), 0.0F, right.getStepZ(), down.getStepX(), 0.0F, down.getStepZ(), 0.0F, false);
    }

    @Override
    public AABB getRenderBoundingBox(MachineBlockEntity machine) {
        AABB block = new AABB(machine.getBlockPos());
        return machine.kind() == MachineKind.TURRET ? block.inflate(MachineBlockEntity.RANGE) : block;
    }
}
