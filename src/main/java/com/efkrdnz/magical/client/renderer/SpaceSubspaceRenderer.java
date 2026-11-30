package com.efkrdnz.magical.client.renderer;

import com.efkrdnz.magical.client.hud.HudPalette;
import com.efkrdnz.magical.magic.SpaceRuleChange;
import com.efkrdnz.magical.client.renderer.fx.FxMesh;
import com.efkrdnz.magical.client.renderer.fx.MagicVertex;
import com.efkrdnz.magical.client.renderer.fx.MagicalFxRenderTypes;
import com.efkrdnz.magical.client.renderer.iris.DeferredWorldShaders;
import com.efkrdnz.magical.client.renderer.space.SubspaceCrossings;
import com.efkrdnz.magical.client.renderer.space.SubspaceKind;
import com.efkrdnz.magical.client.renderer.space.SubspaceLedger;
import com.efkrdnz.magical.client.renderer.space.SubspaceLod;
import com.efkrdnz.magical.client.renderer.space.SubspaceOptics;
import com.efkrdnz.magical.client.renderer.space.SubspaceSun;
import com.efkrdnz.magical.client.renderer.space.SubspaceGrid;
import com.efkrdnz.magical.entity.SpaceSubspaceEntity;
import com.efkrdnz.magical.magic.SpaceRuleCategory;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The boundary of a subspace: a coordinate grid laid on the sphere, bent by every law written in it.
 *
 * <p>Nothing about the grid is built here: the wall is one shell, and the shader draws the grid on
 * it from the shell's own coordinates and the laws this domain carries on its vertices
 * ({@link SubspaceGrid}). Gravity sags it, velocity sets how fast it flows round the wall, time
 * flow the pace of the light climbing it, and a law that stops or holds a thing freezes the part
 * of the grid it governs. What is built here are the ripples: one runs out from where something
 * crossed the wall, and one from a law's own bearing as it is written.
 */
public final class SpaceSubspaceRenderer extends EntityRenderer<SpaceSubspaceEntity, SpaceSubspaceRenderer.State> {

    /** The wall fades up over half a second; its radius never takes part, so it is never a bubble. */
    private static final float BIRTH_TICKS = 12.0F;
    /** How far out a crossing ring runs, in degrees from the point it started at. */
    private static final float RIPPLE_REACH = 62.0F;
    private static final float RIPPLE_HALF_WIDTH = 1.1F;
    /** The ring mesh is cached per step rather than per frame, which is what makes it free. */
    private static final int RIPPLE_STEPS = 8;
    private static final int CATEGORIES = SpaceRuleCategory.values().length;

    /** Where a law's ripple runs out from on its bearing, in degrees of latitude. */
    private static final float LAW_RIPPLE_LATITUDE = 18.0F;

    public SpaceSubspaceRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    /**
     * The box the frustum test uses, which is the domain itself rather than the entity declared
     * size.
     *
     * <p>An entity bounding box hangs from its feet and a domain is a ball around its middle, so
     * the registered 32x32 box covers the whole upper hemisphere and none of the lower one: a
     * caster looking down at the floor of their own subspace had it culled out from under them the
     * moment the centre left the frustum.
     */
    @Override
    protected AABB getBoundingBoxForCulling(SpaceSubspaceEntity entity) {
        double reach = Math.max(entity.radius(), entity.shownRadius(1.0F)) + 2.0D;
        return new AABB(entity.getX() - reach, entity.getY() - reach, entity.getZ() - reach,
                entity.getX() + reach, entity.getY() + reach, entity.getZ() + reach);
    }

    @Override
    public void extractRenderState(SpaceSubspaceEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.radius = entity.shownRadius(partialTick);
        // A following domain is drawn on its owner's interpolated position. Its own position is
        // set to theirs once a tick, a tick behind the camera that rides with them, so drawn from
        // itself it stepped and shivered round a walking caster.
        state.followX = 0.0;
        state.followY = 0.0;
        state.followZ = 0.0;
        if (entity.followsOwner() && entity.ownerOnClient() instanceof net.minecraft.world.entity.Entity owner && owner.isAlive()) {
            Vec3 at = owner.getPosition(partialTick).add(0.0D, owner.getBbHeight() * 0.5D, 0.0D);
            state.followX = at.x - state.x;
            state.followY = at.y - state.y;
            state.followZ = at.z - state.z;
        }
        state.age = entity.tickCount + partialTick;
        state.opacity = Math.min(1.0F, state.age / BIRTH_TICKS);
        state.sunLift = SubspaceSun.lift(entity.level().getSkyDarken());

        SubspaceLedger ledger = SubspaceLedger.of(entity.lawOrdinals());
        state.sealed = ledger.sealed();
        state.lawCount = ledger.lawCount();
        for (int slot = 0; slot < CATEGORIES; slot++) {
            state.change[slot] = ledger.change(slot);
            state.codes[slot] = SubspaceGrid.code(ledger.change(slot));
            state.settle[slot] = entity.lawSettle01(slot, state.age);
        }
        state.packed = SubspaceGrid.pack(state.codes, SubspaceGrid.footLevel(state.radius));

        // The camera, not the entity own position, decides everything about cost and about which
        // walls are emitted - a domain is the one effect in the mod you can stand inside.
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double distanceSq = camera.distanceToSqr(state.x + state.followX, state.y + state.followY, state.z + state.followZ);
        state.rung = SubspaceLod.rungFor(state.radius, distanceSq);
        state.inside = distanceSq < state.radius * state.radius;

        SubspaceCrossings crossings = entity.crossings();
        for (int slot = 0; slot < SubspaceCrossings.SLOTS; slot++) {
            state.ripplePhase[slot] = crossings.live(slot, state.age) ? crossings.phase(slot, state.age) : -1.0F;
            state.rippleBearing[slot] = (float) Math.toDegrees(Math.atan2(crossings.x(slot), -crossings.z(slot)));
            state.rippleLatitude[slot] = (float) Math.toDegrees(Math.asin(Mth.clamp(crossings.y(slot), -1.0F, 1.0F)));
        }
    }

    @Override
    public void render(State state, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.translate(state.followX, state.followY, state.followZ);
        drawPane(state, poseStack, buffer);
        drawRipples(state, poseStack, buffer);
        poseStack.popPose();
        super.render(state, poseStack, buffer, packedLight);
    }

    /**
     * The wall. One shell from inside, two from outside, the far one coarse because it is read
     * through the near one and they share a silhouette.
     */
    private void drawPane(State state, PoseStack poseStack, MultiBufferSource buffer) {
        VertexConsumer consumer = DeferredWorldShaders.buffer(buffer, MagicalFxRenderTypes.subspaceShell());
        float radius = state.radius;
        int segments = SubspaceLod.segments(state.rung);
        int rings = SubspaceLod.rings(state.rung);
        int flags = (state.sealed ? 1 : 0) | (state.inside ? 0 : 2);
        SubspaceGrid.Packed laws = state.packed;
        // The laws ride on every vertex: the colour carries eight of them, the phase, seed and mode
        // the other four and the depth of the floor (SubspaceGrid).
        int packed = MagicVertex.pack(SubspaceKind.MEMBRANE, sunStep(state), flags,
                laws.phase() / 255.0F, laws.seed(), laws.mode());

        if (state.inside) {
            emit(consumer, poseStack, FxMesh.globeInverted(segments, rings), radius, laws.rgb(), state.opacity, packed);
            return;
        }
        // Far wall first: the blend is premultiplied and the type does not sort, so emission order
        // is the depth order, and it is already correct without a single comparison.
        int far = Math.min(SubspaceLod.RUNGS - 1, state.rung + 2);
        emit(consumer, poseStack, FxMesh.globeInverted(SubspaceLod.segments(far), SubspaceLod.rings(far)),
                radius, laws.rgb(), state.opacity, packed);
        emit(consumer, poseStack, FxMesh.globe(segments, rings), radius, laws.rgb(), state.opacity, packed);
    }

    /**
     * The only things on the wall that are meshes of their own: a ring running out from where
     * something crossed it, and one from a law's own bearing for as long as it is being written.
     */
    private void drawRipples(State state, PoseStack poseStack, MultiBufferSource buffer) {
        VertexConsumer consumer = DeferredWorldShaders.buffer(buffer, MagicalFxRenderTypes.subspaceMark());
        int lift = sunStep(state);
        for (int slot = 0; slot < SubspaceCrossings.SLOTS; slot++) {
            float phase = state.ripplePhase[slot];
            if (phase >= 0.0F) {
                ripple(consumer, poseStack, state, lift, phase, state.rippleBearing[slot], state.rippleLatitude[slot],
                        SubspaceOptics.BURNISH);
            }
        }
        for (int slot = 0; slot < CATEGORIES; slot++) {
            int change = state.change[slot];
            float settle = state.settle[slot];
            if (change >= 0 && settle < 1.0F) {
                ripple(consumer, poseStack, state, lift, settle, (float) SubspaceLedger.slotBearingDegrees(slot),
                        LAW_RIPPLE_LATITUDE, HudPalette.change(SpaceRuleChange.values()[change]));
            }
        }
    }

    private void ripple(VertexConsumer consumer, PoseStack poseStack, State state, int lift, float phase,
            float bearing, float latitude, int rgb) {
        // Quantised so the ring is one of eight cached meshes rather than a rebuild per frame.
        int step = Math.min(RIPPLE_STEPS - 1, (int) (phase * RIPPLE_STEPS));
        float reach = RIPPLE_REACH * (step + 0.5F) / RIPPLE_STEPS;
        float[] ring = FxMesh.shellBand(20, 90.0F - reach, RIPPLE_HALF_WIDTH, 360.0F);
        // The ring is built round the north pole, so swinging the pole onto the point takes the
        // same two rotations everything else here uses.
        place(consumer, poseStack, ring, state.radius, bearing, latitude - 90.0F, rgb, state.opacity,
                MagicVertex.pack(SubspaceKind.RIPPLE, lift, 0, phase, 0, 0));
    }

    /**
     * Puts a mesh built at bearing zero somewhere else on the shell.
     *
     * <p>The two rotations are stacked so that the latitude is applied first and the bearing
     * second: a turn about the vertical preserves latitude and a turn about the horizontal does
     * not, so the other order would drag a mark off its own line.
     */
    private static void place(VertexConsumer consumer, PoseStack poseStack, float[] mesh, float radius,
            float bearingDegrees, float latitudeDegrees, int rgb, float opacity, int packed) {
        poseStack.pushPose();
        // Bearing runs east from north and a positive turn about +Y runs the other way.
        poseStack.mulPose(Axis.YP.rotationDegrees(-bearingDegrees));
        poseStack.mulPose(Axis.XP.rotationDegrees(latitudeDegrees));
        emit(consumer, poseStack, mesh, radius, rgb, opacity, packed);
        poseStack.popPose();
    }

    private static void emit(VertexConsumer consumer, PoseStack poseStack, float[] mesh, float radius,
            int rgb, float opacity, int packed) {
        FxMesh.emit(consumer, poseStack.last().pose(), mesh, radius, radius, radius, rgb, opacity, packed);
    }

    /** The sun own height, folded into the six bits the vertex has spare for it. */
    private static int sunStep(State state) {
        return Mth.clamp(Math.round(state.sunLift * 63.0F), 0, 63);
    }

    public static final class State extends EntityRenderState {
        private float radius = 5.0F;
        private float age;
        private float opacity;
        private float sunLift = 1.0F;
        private int rung;
        private int lawCount;
        private boolean inside;
        private boolean sealed;
        private final int[] change = new int[CATEGORIES];
        private final int[] codes = new int[CATEGORIES];
        private double followX;
        private double followY;
        private double followZ;
        private SubspaceGrid.Packed packed = SubspaceGrid.pack(new int[CATEGORIES], 0);
        private final float[] settle = new float[CATEGORIES];
        private final float[] ripplePhase = new float[SubspaceCrossings.SLOTS];
        private final float[] rippleBearing = new float[SubspaceCrossings.SLOTS];
        private final float[] rippleLatitude = new float[SubspaceCrossings.SLOTS];
    }
}
