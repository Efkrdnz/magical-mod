package com.efkrdnz.magical.client.swordhand;

import com.efkrdnz.magical.forge.weapon.MagicalWeapons;
import com.efkrdnz.magical.client.kinesis.finish.SkinSword;
import com.efkrdnz.magical.magic.kinesis.steel.DrawnTrait;
import com.efkrdnz.magical.magic.kinesis.steel.WeaponKind;
import com.efkrdnz.magical.magic.skill.kinesis.steel.DrawnSword;
import com.efkrdnz.magical.registry.MagicalItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A weapon of any size, laid along a line by its grip. Its picture is drawn lying from the lower left to the upper right
 * as every weapon's is; Duskfall, the one that is a real model, stands up in its own.
 */
public final class WeaponDraw {
    /** From the grip of a picture to its point, and from the middle of it down to the grip. */
    private static final float SPAN = 1.2F;
    private static final float GRIP = 0.54F;
    /** A pole is held nearer its middle than a blade is. */
    private static final float POLE_GRIP = 0.4F;
    private static final float POLE_SPAN = 1.06F;
    /** A bow from tip to tip, and how far its grip is out from the middle of the picture. */
    private static final float BOW_SPAN = 1.25F;
    private static final float BOW_GRIP = 0.16F;
    private static final float THIN = 0.65F;
    /** From Duskfall's grip to its point. */
    private static final float DUSKFALL = 1.5F;

    /** A flat picture stood on its edge faces away from both of the world's lights: half of every face is lit from above. */
    private record Lit(VertexConsumer to) implements VertexConsumer {
        private static final float ABOVE = 1.1F;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            to.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            to.setColor(red, green, blue, alpha);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            to.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            to.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            to.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            float up = y + ABOVE;
            float length = Math.max(1.0E-4F, Mth.sqrt(x * x + up * up + z * z));
            to.setNormal(x / length, up / length, z / length);
            return this;
        }
    }

    /** What is past a point that way is not drawn; both are from the grip. */
    public record Cover(Vec3 at, Vec3 into) {
        private MultiBufferSource over(PoseStack.Pose pose, MultiBufferSource buffers) {
            Vector3f point = pose.pose().transformPosition(at.toVector3f());
            Vector3f way = pose.transformNormal(into.toVector3f(), new Vector3f());
            return type -> new Clipped(buffers.getBuffer(type), point, way);
        }
    }

    private WeaponDraw() {}

    /** With the grip at the origin of the pose; {@code cover} may be null. */
    public static void draw(PoseStack pose, MultiBufferSource buffers, ItemStack stack, WeaponKind kind, Vec3 blade, Vec3 edge, float length, int light, Cover cover) {
        draw(pose, cover == null ? buffers : cover.over(pose.last(), buffers), stack, kind, blade, edge, length, light);
    }

    /** With the grip at the origin of the pose. */
    public static void draw(PoseStack pose, MultiBufferSource buffers, ItemStack stack, WeaponKind kind, Vec3 blade, Vec3 edge, float length, int light) {
        if (stack.isEmpty() || length <= 0.01F) {
            return;
        }
        DrawnSword drawn = DrawnSword.of(stack);
        if (drawn != null && drawn.trait() != DrawnTrait.GROUND) {
            Vec3 square = edge.subtract(blade.scale(edge.dot(blade))).normalize();
            SkinSword.draw(pose, buffers, drawn, blade, square, length, light);
            return;
        }
        Vector3f y = blade.toVector3f().normalize();
        Vector3f x = edge.scale(-1.0D).toVector3f();
        x.sub(new Vector3f(y).mul(x.dot(y)));
        if (x.lengthSquared() < 1.0E-6F) {
            x.set(1.0F, 0.0F, 0.0F).sub(new Vector3f(y).mul(y.x));
        }
        x.normalize();
        Vector3f z = new Vector3f(x).cross(y);
        pose.pushPose();
        pose.mulPose(new Quaternionf().setFromNormalized(new Matrix3f(x, y, z)));
        if (drawn != null) {
            GroundSwordDraw.draw(pose, buffers, drawn, length, light);
            pose.popPose();
            return;
        }
        boolean isModel = stack.is(MagicalItems.weapon(MagicalWeapons.DUSKFALL.id()).get());
        if (isModel) {
            float scale = length / DUSKFALL;
            pose.scale(scale, scale, scale);
        } else {
            float scale = length / (kind.isDrawn() ? BOW_SPAN : kind == WeaponKind.POLE ? POLE_SPAN : SPAN);
            pose.scale(scale, scale, scale * THIN);
            if (kind.isDrawn()) {
                pose.translate(BOW_GRIP, 0.0F, 0.0F);
            } else {
                pose.translate(0.0F, kind == WeaponKind.POLE ? POLE_GRIP : GRIP, 0.0F);
            }
            pose.mulPose(Axis.ZP.rotationDegrees(45.0F));
        }
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, isModel ? ItemDisplayContext.NONE : ItemDisplayContext.GUI, light,
                OverlayTexture.NO_OVERLAY, pose, type -> new Lit(buffers.getBuffer(type)), Minecraft.getInstance().level, 0);
        pose.popPose();
    }
}
