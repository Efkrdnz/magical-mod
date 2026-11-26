package com.efkrdnz.magical.client.kinesis.finish;

import com.efkrdnz.magical.client.kinesis.finish.CorpseMesh.Face;
import com.efkrdnz.magical.client.swordhand.LongBlade;
import com.efkrdnz.magical.magic.skill.kinesis.steel.DrawnSword;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** A sword that was drawn out of a creature: steel that wears its hide, its head for a guard. */
public final class SkinSword {
    private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();
    private static final int MOST = 32;
    private static final int[] STEEL = {0xFFFFFF};
    private static final double WIDTH = 0.17D;
    private static final double HEAD = 0.27D;
    private static final double HAND = 0.3D;
    /** How much of it the hide is on, and where from the edge the blade is thickest. */
    private static final double HIDE = 0.78D;
    private static final double SHOULDER = 0.33D;
    private static final double OFF = 0.006D;
    private static final int PIECES = 6;

    private record Key(ResourceLocation type, int entity) {}

    /** What there is of it: its head, about its own middle and one block across, and the piece of hide the blade wears. */
    private record Skin(List<Face> head, Face hide) {}

    private static final Map<Key, Skin> SKINS = new HashMap<>();
    private static ClientLevel of;

    private SkinSword() {}

    /** With the grip at the origin of the pose. */
    public static void draw(PoseStack pose, MultiBufferSource buffers, DrawnSword sword, Vec3 blade, Vec3 edge, double length, int light) {
        Vec3 flat = blade.cross(edge);
        double width = WIDTH * length;
        double hand = HAND * length * 0.5D;
        LongBlade.draw(pose, buffers, blade, edge, length, width, hand, STEEL, light);
        Skin skin = skin(sword);
        if (skin.hide != null) {
            hide(pose, buffers.getBuffer(skin.hide.type()), skin.hide, blade, edge, flat, length, width, LongBlade.foot(hand), light);
        }
        double size = HEAD * length;
        Vec3 middle = blade.scale(LongBlade.foot(hand) + 0.1D * size);
        for (Face face : skin.head) {
            VertexConsumer to = buffers.getBuffer(face.type());
            Vec3 normal = edge.scale(face.normal().x).add(blade.scale(face.normal().y)).add(flat.scale(face.normal().z));
            for (int i = 0; i < 4; i++) {
                Vec3 at = face.at()[i];
                Vec3 to3 = middle.add(edge.scale(at.x * size)).add(blade.scale(at.y * size)).add(flat.scale(at.z * size));
                corner(pose, to, to3, face.color(), face.u()[i], face.v()[i], normal, light);
            }
        }
    }

    private static void hide(PoseStack pose, VertexConsumer to, Face hide, Vec3 blade, Vec3 edge, Vec3 flat, double length, double width, double foot, int light) {
        double[] at = {-HIDE, -SHOULDER, SHOULDER, HIDE};
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < PIECES; i++) {
                double a = 0.03D + 0.93D * i / PIECES;
                double b = 0.03D + 0.93D * (i + 1) / PIECES;
                double wa = LongBlade.wide(a) * width * 0.5D;
                double wb = LongBlade.wide(b) * width * 0.5D;
                double da = foot + (length - foot) * a;
                double db = foot + (length - foot) * b;
                // Every other piece upside down, so that one runs into the next.
                double va = i % 2 == 0 ? 0.0D : 1.0D;
                for (int j = 0; j < 3; j++) {
                    Vec3 normal = flat.scale(side).add(edge.scale(0.28D * (j - 1)));
                    piece(pose, to, hide, at(blade, edge, flat, da, at[j] * wa, side * (thick(at[j]) * wa + OFF)), (at[j] + HIDE) / (2 * HIDE), va, normal, light);
                    piece(pose, to, hide, at(blade, edge, flat, db, at[j] * wb, side * (thick(at[j]) * wb + OFF)), (at[j] + HIDE) / (2 * HIDE), 1 - va, normal, light);
                    piece(pose, to, hide, at(blade, edge, flat, db, at[j + 1] * wb, side * (thick(at[j + 1]) * wb + OFF)), (at[j + 1] + HIDE) / (2 * HIDE), 1 - va, normal, light);
                    piece(pose, to, hide, at(blade, edge, flat, da, at[j + 1] * wa, side * (thick(at[j + 1]) * wa + OFF)), (at[j + 1] + HIDE) / (2 * HIDE), va, normal, light);
                }
            }
        }
    }

    private static double thick(double across) {
        return Math.abs(across) <= SHOULDER ? 0.2D : 0.2D * (1.0D - Math.abs(across)) / (1.0D - SHOULDER);
    }

    private static Vec3 at(Vec3 blade, Vec3 edge, Vec3 flat, double far, double aside, double out) {
        return blade.scale(far).add(edge.scale(aside)).add(flat.scale(out));
    }

    private static void piece(PoseStack pose, VertexConsumer to, Face hide, Vec3 at, double s, double t, Vec3 normal, int light) {
        float u = (float) Mth.lerp(t, Mth.lerp(s, hide.u()[0], hide.u()[1]), Mth.lerp(s, hide.u()[3], hide.u()[2]));
        float v = (float) Mth.lerp(t, Mth.lerp(s, hide.v()[0], hide.v()[1]), Mth.lerp(s, hide.v()[3], hide.v()[2]));
        corner(pose, to, at, hide.color(), u, v, normal, light);
    }

    private static void corner(PoseStack pose, VertexConsumer to, Vec3 at, int color, float u, float v, Vec3 normal, int light) {
        Vector3f lit = pose.last().transformNormal(new Vec3(normal.x, normal.y + 1.1D, normal.z).normalize().toVector3f(), new Vector3f());
        to.addVertex(pose.last(), (float) at.x, (float) at.y, (float) at.z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(lit.x, lit.y, lit.z);
    }

    // ---- off the creature ----

    private static Skin skin(DrawnSword sword) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != of || SKINS.size() > MOST) {
            SKINS.clear();
            of = level;
        }
        return SKINS.computeIfAbsent(new Key(sword.type(), sword.entity()), key -> read(level, key));
    }

    private static Skin read(ClientLevel level, Key key) {
        LivingEntity body = null;
        try {
            body = body(level, key);
        } catch (RuntimeException cannotBeMade) {
            LOGGER.debug("No {} to take a hide off", key.type, cannotBeMade);
        }
        if (body == null) {
            return new Skin(List.of(), null);
        }
        List<Face> faces = CorpseReader.read(body, 1.0F).faces;
        List<Face> head = faces.stream().filter(Face::isHead).toList();
        Face hide = null;
        for (Face face : faces) {
            if (!face.isHead() && (hide == null || area(face) > area(hide))) {
                hide = face;
            }
        }
        return new Skin(about(head), hide != null || head.isEmpty() ? hide : head.getFirst());
    }

    /** Itself, or another of its kind. */
    private static LivingEntity body(ClientLevel level, Key key) {
        Entity there = level.getEntity(key.entity);
        if (there instanceof LivingEntity living && BuiltInRegistries.ENTITY_TYPE.getKey(there.getType()).equals(key.type)) {
            return living;
        }
        return BuiltInRegistries.ENTITY_TYPE.getOptional(key.type).map(type -> type.create(level, EntitySpawnReason.LOAD))
                .filter(LivingEntity.class::isInstance).map(LivingEntity.class::cast).orElse(null);
    }

    private static double area(Face face) {
        return face.at()[1].subtract(face.at()[0]).cross(face.at()[3].subtract(face.at()[0])).length();
    }

    private static List<Face> about(List<Face> faces) {
        if (faces.isEmpty()) {
            return faces;
        }
        double[] low = {1.0E9D, 1.0E9D, 1.0E9D};
        double[] high = {-1.0E9D, -1.0E9D, -1.0E9D};
        for (Face face : faces) {
            for (Vec3 at : face.at()) {
                double[] xyz = {at.x, at.y, at.z};
                for (int i = 0; i < 3; i++) {
                    low[i] = Math.min(low[i], xyz[i]);
                    high[i] = Math.max(high[i], xyz[i]);
                }
            }
        }
        Vec3 middle = new Vec3((low[0] + high[0]) * 0.5D, (low[1] + high[1]) * 0.5D, (low[2] + high[2]) * 0.5D);
        double size = Math.max(0.05D, Math.max(high[0] - low[0], Math.max(high[1] - low[1], high[2] - low[2])));
        return faces.stream().map(face -> face.moved(at -> at.subtract(middle).scale(1.0D / size))).toList();
    }
}
