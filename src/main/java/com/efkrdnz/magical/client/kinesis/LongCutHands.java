package com.efkrdnz.magical.client.kinesis;

import com.efkrdnz.magical.client.kinesis.ResoundHandsRenderer.Stand;
import com.efkrdnz.magical.client.swordhand.ArmTints;
import com.efkrdnz.magical.client.swordhand.LongBlade;
import com.efkrdnz.magical.entity.steel.LongCutEntity;
import com.efkrdnz.magical.magic.kinesis.steel.LongCut;
import com.efkrdnz.magical.magic.kinesis.steel.LongPose;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** The Long Cut: the swords going into it, the blade, and where its two hands are ({@link LongCut}, {@link LongPose}). */
final class LongCutHands {
    /** Ticks a sword is on its way into it, how far one is behind another, and when there is a blade. */
    private static final double COMES = 9.0D;
    private static final double AFTER = 0.5D;
    private static final double STANDS = 4.0D;
    private static final double SHAPES = 11.0D;
    /** It comes apart over so many ticks, so many before it is over. */
    private static final double LEAVES = 9.0D;
    private static final double PARTS = 7.0D;
    private static final double ROUND = 1.7D;

    /** The upper hand on it, and how it lies. */
    record Grip(Vec3 at, Vec3 blade, Vec3 edge) {
        Grip toward(Grip other, double u) {
            return u <= 0.0D ? this : u >= 1.0D ? other
                    : new Grip(at.lerp(other.at, u), blade.lerp(other.blade, u).normalize(), edge.lerp(other.edge, u).normalize());
        }
    }

    private record Drawn(Grip grip, double length, double width, double hand, int[] tints, int light) {}

    private static final List<Drawn> BLADES = new ArrayList<>();

    private LongCutHands() {}

    static LongCutEntity of(Minecraft minecraft, int wielder) {
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof LongCutEntity cut && cut.ownerId() == wielder) {
                return cut;
            }
        }
        return null;
    }

    /** Where it is held now, in the world. */
    static Grip grip(LongCutEntity cut, Stand stand, float partial) {
        LongCut falling = cut.cut();
        LongPose pose = LongPose.grown(cut.grown(partial), cut.charge(partial));
        Grip grown = new Grip(stand.at(pose.grip()), stand.way(pose.blade()), stand.way(pose.edge()));
        if (falling == null) {
            return grown;
        }
        double t = cut.falling(partial);
        return grown.toward(new Grip(falling.grip(t), falling.blade(t), falling.edge(t)), smooth(t / Math.max(1.0D, falling.hangs() * 0.8D)));
    }

    /** 0 while it is in the hands, 1 when they are their own again. */
    static double let(LongCutEntity cut, float partial) {
        LongCut falling = cut.cut();
        return falling == null ? 0.0D : smooth((cut.falling(partial) - (falling.over() - LEAVES)) / PARTS);
    }

    /** Every one there is. */
    static void blades(Minecraft minecraft, float partial) {
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof LongCutEntity cut) {
                Entity wielder = minecraft.level.getEntity(cut.ownerId());
                if (wielder != null && !cut.arms().isEmpty()) {
                    blade(minecraft, cut, wielder, partial);
                }
            }
        }
    }

    private static void blade(Minecraft minecraft, LongCutEntity cut, Entity wielder, float partial) {
        Stand stand = Stand.of(wielder, wielder == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson(), partial);
        Grip grip = grip(cut, stand, partial);
        double length = cut.length(partial);
        double there = smooth((cut.grown(partial) - STANDS) / SHAPES);
        double left = 1.0D - let(cut, partial);
        int light = SwordhandRenderer.light(minecraft, wielder.getEyePosition(partial));
        double hand = LongPose.hand(cut.charge(partial));
        if (there > 0.02D && left > 0.02D) {
            double shown = there * left;
            BLADES.add(new Drawn(grip, length * (0.3D + 0.7D * there) * (0.15D + 0.85D * left), LongCut.width(cut.charge(partial)) * shown, hand * Math.min(1.0D, 2.0D * shown),
                    ArmTints.of(cut.arms()), light));
        }
        swords(cut, stand, grip, length, left, light, partial);
    }

    /** They come from round the wielder and lie along it, and go home the same way. */
    private static void swords(LongCutEntity cut, Stand stand, Grip grip, double length, double left, int light, float partial) {
        int count = cut.arms().size();
        double t = cut.grown(partial);
        for (int i = 0; i < count; i++) {
            double into = Mth.clamp((t - AFTER * i) / COMES, 0.0D, 1.0D);
            double u = left < 1.0D ? Math.min(1.0D, left * 1.6D) : into;
            if (u >= 1.0D || u <= 0.02D && left < 1.0D) {
                continue;
            }
            double eased = u * u * (3.0D - 2.0D * u);
            double angle = Math.PI * 2.0D * (i + 0.5D) / count + 1.4D * eased;
            Vec3 ring = stand.eye().add(0.0D, -0.5D, 0.0D).add(stand.side().scale(ROUND * Math.cos(angle))).add(0.0D, 0.7D * ROUND * Math.sin(angle) + 0.5D, 0.0D)
                    .subtract(stand.look().scale(0.35D));
            Vec3 spot = grip.at().add(grip.blade().scale(0.4D + (length * 0.8D) * (i + 0.5D) / count));
            Vec3 blade = new Vec3(0.0D, 1.0D, 0.0D).lerp(grip.blade(), Math.min(1.0D, eased * 1.6D)).normalize();
            ItemStack stack = cut.arms().get(i);
            float size = (float) (1.3D * (1.0D - 0.55D * eased * eased));
            SwordhandRenderer.add(stack, ring.lerp(spot, eased), blade, grip.edge(), size, light);
        }
    }

    static void draw(PoseStack pose, MultiBufferSource buffers, Vec3 camera) {
        for (Drawn drawn : BLADES) {
            pose.pushPose();
            pose.translate(drawn.grip.at.x - camera.x, drawn.grip.at.y - camera.y, drawn.grip.at.z - camera.z);
            LongBlade.draw(pose, buffers, drawn.grip.blade, drawn.grip.edge, drawn.length, drawn.width, drawn.hand, drawn.tints, drawn.light);
            pose.popPose();
        }
    }

    static boolean isEmpty() {
        return BLADES.isEmpty();
    }

    static void clear() {
        BLADES.clear();
    }

    static double smooth(double u) {
        double t = Mth.clamp(u, 0.0D, 1.0D);
        return t * t * (3.0D - 2.0D * t);
    }
}
