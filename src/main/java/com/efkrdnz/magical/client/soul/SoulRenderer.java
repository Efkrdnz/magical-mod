package com.efkrdnz.magical.client.soul;

import com.efkrdnz.magical.client.renderer.iris.DeferredWorldShaders;
import com.efkrdnz.magical.magic.kinesis.soul.Cord;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;

/**
 * A soul, in the shape of the body it is of: whatever that body's own renderer draws first, any mod's, drawn again
 * as light. It comes away from its feet last, so the lower a part of it is, the more it is still drawn out toward
 * the body ({@link Cord#drawn}).
 */
public final class SoulRenderer {
    private static final float UNIT = 128.0F;
    private static final float AGE_UNIT = 8.0F;
    private static final float BLINK = 8.0F;
    private static final int CORD_STEPS = 28;
    private static final double CORD_HALF = 0.2D;
    private static boolean drawing;
    /** The soul being drawn is Soul Sight's: as its body stands, through walls. */
    private static boolean seen;

    /**
     * How one looks.
     *
     * @param yaw    the way it is turned
     * @param flail  0 hanging still to 1 fighting it
     * @param strain 0 at ease to 1 about to be torn off
     * @param struck 1 as something strikes it, to 0
     * @param toward where it is still held, and drawn out to; null for nowhere
     */
    public record Look(float yaw, float age, float flail, float strain, float struck, float alpha, Vec3 toward) {}

    private SoulRenderer() {}

    /** A soul is being drawn now, by the renderer of its body: what that posts is not for the body. */
    static boolean isDrawing() {
        return drawing;
    }

    /** 1 as it is struck, to 0. */
    static float blink(float since) {
        return Mth.clamp(1.0F - since / BLINK, 0.0F, 1.0F);
    }

    /**
     * Soul Sight's soul: in the pose its body has, drawn through whatever is in the way, straight to
     * {@code buffers} (the caller has set the camera up for the frame's last pass itself).
     */
    public static void drawSeen(PoseStack pose, MultiBufferSource buffers, Vec3 feet, LivingEntity body, Look look, float partial) {
        seen = true;
        try {
            draw(pose, buffers, feet, body, look, partial);
        } finally {
            seen = false;
        }
    }

    /** {@code pose} is at its feet, which are {@code feet} off the camera. */
    public static void draw(PoseStack pose, MultiBufferSource buffers, Vec3 feet, LivingEntity body, Look look, float partial) {
        if (drawing || look.alpha() <= 0.01F) {
            return;
        }
        EntityRenderer<? super LivingEntity, ?> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(body);
        drawing = true;
        pose.pushPose();
        try {
            draw(renderer, pose, buffers, feet, body, look, partial);
        } finally {
            pose.popPose();
            drawing = false;
        }
    }

    private static <S extends EntityRenderState> void draw(EntityRenderer<? super LivingEntity, S> renderer, PoseStack pose, MultiBufferSource buffers,
            Vec3 feet, LivingEntity body, Look look, float partial) {
        S state = renderer.createRenderState(body, partial);
        if (seen) {
            bare(state);
        } else {
            stand(state, look);
        }
        Pen pen = new Pen(buffers, texture(renderer, state), feet, Math.max(0.2F, body.getBbHeight()), look);
        Vec3 offset = renderer.getRenderOffset(state);
        pose.translate(offset.x, offset.y, offset.z);
        renderer.render(state, pose, pen, LightTexture.FULL_BRIGHT);
    }

    /** As the body stands, without what is hung on it. */
    private static void bare(EntityRenderState state) {
        state.nameTag = null;
        state.leashState = null;
        state.displayFireAnimation = false;
        state.isInvisible = false;
        if (state instanceof LivingEntityRenderState living) {
            living.hasRedOverlay = false;
            living.customName = null;
        }
        if (state instanceof PlayerRenderState player) {
            player.scoreText = null;
        }
    }

    /** It stands up and fights, whatever its body is doing. */
    private static void stand(EntityRenderState state, Look look) {
        state.nameTag = null;
        state.leashState = null;
        state.displayFireAnimation = false;
        state.isInvisible = false;
        if (state instanceof LivingEntityRenderState living) {
            living.bodyRot = look.yaw();
            living.yRot = 14.0F * look.flail() * Mth.sin(look.age() * 0.5F);
            living.xRot = -16.0F * look.flail() + 10.0F * look.flail() * Mth.sin(look.age() * 0.7F);
            living.deathTime = 0.0F;
            living.hasRedOverlay = false;
            living.walkAnimationPos = look.age() * (0.55F + 0.6F * look.strain());
            living.walkAnimationSpeed = 0.25F + 0.75F * look.flail();
            living.pose = Pose.STANDING;
            living.bedOrientation = null;
            living.customName = null;
        }
        if (state instanceof PlayerRenderState player) {
            player.isCrouching = false;
            player.swimAmount = 0.0F;
            player.scoreText = null;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static ResourceLocation texture(EntityRenderer renderer, EntityRenderState state) {
        return renderer instanceof LivingEntityRenderer living && state instanceof LivingEntityRenderState livingState
                ? living.getTextureLocation(livingState) : null;
    }

    /** The first thing it draws is the body; what it wears over that stays on the body. */
    private static final class Pen implements MultiBufferSource {
        private final MultiBufferSource buffers;
        private final ResourceLocation texture;
        private final Vec3 feet;
        private final float height;
        private final Look look;
        private RenderType first;
        private VertexConsumer ink;

        private Pen(MultiBufferSource buffers, ResourceLocation texture, Vec3 feet, float height, Look look) {
            this.buffers = buffers;
            this.texture = texture;
            this.feet = feet;
            this.height = height;
            this.look = look;
        }

        @Override
        public VertexConsumer getBuffer(RenderType type) {
            if (first == null) {
                first = type;
                ink = new Ink(seen ? buffers.getBuffer(SoulRenderTypes.seen(texture))
                        : DeferredWorldShaders.buffer(buffers, SoulRenderTypes.body(texture)), feet, height, look);
            }
            return type == first ? ink : NOTHING;
        }
    }

    /** Corners as the body's renderer gives them, moved and told what the shader asks. */
    private static final class Ink implements VertexConsumer {
        private final VertexConsumer out;
        private final Vec3 feet;
        private final float height;
        private final Look look;
        private final Vec3 toward;
        private float x;
        private float y;
        private float z;
        private float u;
        private float v;

        private Ink(VertexConsumer out, Vec3 feet, float height, Look look) {
            this.out = out;
            this.feet = feet;
            this.height = height;
            this.look = look;
            this.toward = look.toward() == null ? null : look.toward().subtract(feet);
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.x = x;
            this.y = y;
            this.z = z;
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            this.u = u;
            this.v = v;
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float nx, float ny, float nz) {
            float lx = x - (float) feet.x;
            float ly = y - (float) feet.y;
            float lz = z - (float) feet.z;
            float up = Mth.clamp(ly / height, 0.0F, 1.0F);
            float age = look.age();
            float shiver = (0.03F + 0.05F * look.strain() + 0.08F * look.struck()) * (1.15F - up) * height;
            float ox = lx + Mth.sin(ly * 3.1F - age * 0.28F) * shiver;
            float oz = lz + Mth.cos(ly * 2.7F - age * 0.23F) * shiver;
            float oy = ly;
            if (toward != null) {
                float drawn = (float) Cord.drawn(up, look.strain());
                // What has been drawn out is drawn thin.
                float thin = 1.0F - 0.75F * drawn;
                ox = Mth.lerp(drawn, ox * thin, (float) toward.x);
                oy = Mth.lerp(drawn, oy, (float) toward.y);
                oz = Mth.lerp(drawn, oz * thin, (float) toward.z);
            }
            out.addVertex((float) feet.x + ox, (float) feet.y + oy, (float) feet.z + oz)
                    .setColor(part(look.strain()), part(up), part(look.struck()), part(look.alpha())).setUv(u, v)
                    .setUv1(unit(lx, UNIT), unit(lz, UNIT)).setUv2(unit(ly, UNIT), unit(age, AGE_UNIT)).setNormal(nx, ny, nz);
            return this;
        }
    }

    private static int part(float value) {
        return Mth.clamp((int) (value * 255.0F), 0, 255);
    }

    private static int unit(float value, float unit) {
        return Mth.clamp((int) (value * unit), Short.MIN_VALUE, Short.MAX_VALUE);
    }

    private static final VertexConsumer NOTHING = new VertexConsumer() {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    };

    // ---- the cord ----

    /** From a body to its soul, both off the camera: slack it hangs, strained it is straight, thin and shaking. */
    static void cord(MultiBufferSource buffers, Vec3 from, Vec3 to, float strain, float age, float alpha) {
        double length = from.distanceTo(to);
        if (length < 0.15D || alpha <= 0.01F) {
            return;
        }
        VertexConsumer out = DeferredWorldShaders.buffer(buffers, SoulRenderTypes.cord());
        Vec3 middle = from.add(to).scale(0.5D).subtract(0.0D, (1.0F - strain) * Math.min(1.1D, length * 0.16D), 0.0D);
        Vec3[] at = new Vec3[CORD_STEPS + 1];
        for (int i = 0; i <= CORD_STEPS; i++) {
            double t = i / (double) CORD_STEPS;
            double shake = strain * strain * 0.07D * Math.sin(Math.PI * t);
            at[i] = from.scale((1.0D - t) * (1.0D - t)).add(middle.scale(2.0D * t * (1.0D - t))).add(to.scale(t * t))
                    .add(shake * Math.sin(age * 3.9D + t * 21.0D), shake * Math.cos(age * 4.7D + t * 17.0D), shake * Math.sin(age * 3.3D - t * 19.0D));
        }
        double half = CORD_HALF * (1.0D - 0.45D * strain);
        float along = 0.0F;
        Vec3 side = side(at, 0);
        for (int i = 0; i < CORD_STEPS; i++) {
            Vec3 next = side(at, i + 1);
            float further = along + (float) at[i].distanceTo(at[i + 1]);
            corner(out, at[i].add(side.scale(half)), along, 1.0F, (float) length, strain, age, alpha);
            corner(out, at[i].subtract(side.scale(half)), along, -1.0F, (float) length, strain, age, alpha);
            corner(out, at[i + 1].subtract(next.scale(half)), further, -1.0F, (float) length, strain, age, alpha);
            corner(out, at[i + 1].add(next.scale(half)), further, 1.0F, (float) length, strain, age, alpha);
            along = further;
            side = next;
        }
    }

    /** Turned to the eye, which is where everything is measured from. */
    private static Vec3 side(Vec3[] at, int i) {
        Vec3 along = at[Math.min(at.length - 1, i + 1)].subtract(at[Math.max(0, i - 1)]);
        Vec3 side = along.cross(at[i]);
        return side.lengthSqr() < 1.0E-8D ? new Vec3(0.0D, 1.0D, 0.0D) : side.normalize();
    }

    private static void corner(VertexConsumer out, Vec3 at, float along, float across, float length, float strain, float age, float alpha) {
        out.addVertex((float) at.x, (float) at.y, (float) at.z).setColor(part(strain), 0, 0, part(alpha)).setUv(0.0F, 0.0F)
                .setUv1(unit(along, UNIT), unit(across, UNIT)).setUv2(unit(length, UNIT), unit(age, AGE_UNIT)).setNormal(0.0F, 0.0F, 0.0F);
    }

    /** Off the camera, at its chest. */
    static Vec3 chest(Entity body, Vec3 camera, float partial) {
        return body.getPosition(partial).add(0.0D, body.getBbHeight() * com.efkrdnz.magical.magic.kinesis.soul.SoulMath.CHEST, 0.0D).subtract(camera);
    }
}
