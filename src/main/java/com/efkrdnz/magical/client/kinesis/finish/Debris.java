package com.efkrdnz.magical.client.kinesis.finish;

import com.efkrdnz.magical.client.kinesis.finish.CorpseMesh.Face;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A piece of a body that nothing holds any more: it falls, tumbles, bounces off blocks, lies there and is gone. */
final class Debris {
    private static final double GRAVITY = 0.055D;
    private static final double DRAG = 0.985D;
    private static final double BOUNCE = 0.32D;
    private static final int SHRINK_TICKS = 10;
    /** Blocks across a chunk of something that has burst. */
    private static final double CHUNK = 0.34D;
    private static final float TIP_FASTER = 0.03F;
    private static final float TIP_MOST = 0.24F;
    /** A piece this much longer than it is wide does not stay on its end. */
    private static final double TIPS = 1.25D;

    private final CorpseMesh mesh;
    private final List<Core> cores;
    private final Matter matter;
    private final Vec3 half;
    private final int life;
    private Vec3 at;
    private Vec3 last;
    private Vec3 velocity;
    private final Quaternionf turn = new Quaternionf();
    private final Quaternionf lastTurn = new Quaternionf();
    private final Vector3f spin;
    private int age;
    private boolean hasLanded;
    /** Comes apart where it lands, or after this many ticks; 0 for never. */
    private final int fuse;

    private Debris(List<Face> faces, List<Core> cores, Matter matter, Vec3 velocity, Vector3f spin, int life, int fuse) {
        Vec3 min = new Vec3(Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE);
        Vec3 max = min.scale(-1.0D);
        for (Face face : faces) {
            for (Vec3 corner : face.at()) {
                min = new Vec3(Math.min(min.x, corner.x), Math.min(min.y, corner.y), Math.min(min.z, corner.z));
                max = new Vec3(Math.max(max.x, corner.x), Math.max(max.y, corner.y), Math.max(max.z, corner.z));
            }
        }
        Vec3 middle = min.add(max).scale(0.5D);
        this.mesh = new CorpseMesh(faces.stream().map(face -> face.moved(corner -> corner.subtract(middle))).toList(), null, 0.0D);
        this.cores = cores.stream().map(core -> core.moved(middle.scale(-1.0D))).toList();
        this.matter = matter;
        this.half = max.subtract(min).scale(0.5D);
        this.at = middle;
        this.last = middle;
        this.velocity = velocity;
        this.spin = spin;
        this.life = life;
        this.fuse = fuse;
    }

    /** One piece; {@code faces} and {@code cores} are where they are in the world. */
    static Debris piece(List<Face> faces, List<Core> cores, Matter matter, Vec3 velocity, float spinning, int life, int fuse, RandomSource random) {
        Vector3f spin = new Vector3f(random.nextFloat() - 0.5F, (random.nextFloat() - 0.5F) * 0.6F, random.nextFloat() - 0.5F);
        return new Debris(faces, cores, matter, velocity, spin.normalize(spinning), life, fuse);
    }

    /** All of it at once, out from {@code from}: each stiff part a piece, and the rest in chunks. */
    static List<Debris> shatter(Collection<Face> faces, Matter matter, Vec3 from, Vec3 velocity, double force, RandomSource random) {
        return shatter(faces, matter, from, velocity, force, null, 0.0D, random);
    }

    /** Out from a line through {@code from} along {@code axis}, and spun about it by {@code spin}, as from a blade turned in it. */
    static List<Debris> shatter(Collection<Face> faces, Matter matter, Vec3 from, Vec3 velocity, double force, Vec3 axis, double spin, RandomSource random) {
        Map<String, List<Face>> groups = new TreeMap<>();
        for (Face face : faces) {
            Vec3 off = face.middle().subtract(from);
            String group = face.anchor() != null ? "part " + face.part()
                    : Mth.floor(off.x / CHUNK) + " " + Mth.floor(off.y / CHUNK) + " " + Mth.floor(off.z / CHUNK);
            groups.computeIfAbsent(group, any -> new ArrayList<>()).add(face);
        }
        List<Debris> pieces = new ArrayList<>();
        for (List<Face> group : groups.values()) {
            Vec3 middle = Vec3.ZERO;
            for (Face face : group) {
                middle = middle.add(face.middle());
            }
            Vec3 out = middle.scale(1.0D / group.size()).subtract(from);
            if (axis != null) {
                out = out.subtract(axis.scale(out.dot(axis)));
            }
            Vec3 way = out.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 1.0D, 0.0D) : out.normalize();
            Vec3 thrown = velocity.add(way.scale(force * (0.7D + random.nextDouble() * 0.6D))).add(0.0D, force * 0.6D, 0.0D);
            if (axis != null) {
                thrown = thrown.add(axis.cross(way).scale(spin));
            }
            pieces.add(piece(group, List.of(), matter, thrown, 0.35F + random.nextFloat() * 0.4F, 24 + random.nextInt(18), 0, random));
        }
        return pieces;
    }

    boolean isOver() {
        return age >= life;
    }

    /** What it has come apart into this tick; itself still flying is nothing. */
    List<Debris> tick(ClientLevel level) {
        age++;
        last = at;
        lastTurn.set(turn);
        velocity = velocity.add(0.0D, -GRAVITY, 0.0D).scale(DRAG);
        move(level);
        turned(1.0F);
        boolean isOnGround = stand(level);
        if (isOnGround) {
            velocity = new Vec3(velocity.x * 0.7D, velocity.y, velocity.z * 0.7D);
            tip();
        }
        if (fuse > 0 && (age >= fuse || hasLanded)) {
            age = life;
            matter.burst(level, at, new Vec3(0.0D, 0.12D, 0.0D), half.length(), 40);
            FinishSounds.burst(level, at, matter);
            return shatter(mesh.faces.stream().map(face -> face.moved(this::placed)).toList(), matter, at, velocity.scale(0.3D), 0.22D, level.random);
        }
        if (age == life - 1) {
            for (int i = 0; i < 4; i++) {
                level.addParticle(ParticleTypes.POOF, at.x + level.random.triangle(0.0D, half.x), at.y, at.z + level.random.triangle(0.0D, half.z), 0.0D, 0.02D, 0.0D);
            }
        } else if (!hasLanded && matter.isWet() && !cores.isEmpty()) {
            matter.drip(level, placed(cores.getFirst().at()), 0.1D);
        }
        return List.of();
    }

    private Vec3 placed(Vec3 local) {
        Vector3f to = turn.transform(local.toVector3f());
        return at.add(to.x, to.y, to.z);
    }

    private void move(ClientLevel level) {
        Vec3 to = at.add(velocity);
        BlockHitResult hit = level.clip(new ClipContext(at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        if (hit.getType() == HitResult.Type.MISS || hit.isInside()) {
            at = to;
            return;
        }
        Vec3 normal = hit.getDirection().getUnitVec3();
        at = hit.getLocation().add(normal.scale(0.02D));
        double into = velocity.dot(normal);
        velocity = velocity.subtract(normal.scale(into * (1.0D + BOUNCE)));
        met(level);
    }

    /** Held up by what is under it, as far as it reaches down the way it is turned now. */
    private boolean stand(ClientLevel level) {
        double reach = support();
        BlockHitResult under = level.clip(new ClipContext(at, at.add(0.0D, -reach, 0.0D), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        if (under.getType() == HitResult.Type.MISS || under.isInside()) {
            return false;
        }
        double up = under.getLocation().y + reach - at.y;
        at = at.add(0.0D, Math.min(up, 0.35D), 0.0D);
        if (velocity.y < -0.2D) {
            velocity = new Vec3(velocity.x * 0.75D, -velocity.y * BOUNCE, velocity.z * 0.75D);
            spin.mul(0.6F);
            met(level);
        } else if (velocity.y < 0.0D) {
            velocity = new Vec3(velocity.x, 0.0D, velocity.z);
            if (!hasLanded) {
                met(level);
            }
        }
        return true;
    }

    private void met(ClientLevel level) {
        if (hasLanded) {
            return;
        }
        hasLanded = true;
        if (fuse == 0) {
            matter.burst(level, at.add(0.0D, -support() * 0.8D, 0.0D), new Vec3(0.0D, 0.05D, 0.0D), half.length() * 0.7D, 8);
            level.playLocalSound(at.x, at.y, at.z, FinishSounds.landing(matter), SoundSource.PLAYERS, 0.5F, 0.8F + level.random.nextFloat() * 0.3F, false);
        }
    }

    private double support() {
        Vector3f x = turn.transform(new Vector3f(1.0F, 0.0F, 0.0F));
        Vector3f y = turn.transform(new Vector3f(0.0F, 1.0F, 0.0F));
        Vector3f z = turn.transform(new Vector3f(0.0F, 0.0F, 1.0F));
        return Math.abs(x.y) * half.x + Math.abs(y.y) * half.y + Math.abs(z.y) * half.z;
    }

    private void turned(float ticks) {
        float rate = spin.length() * ticks;
        if (rate > 1.0E-4F) {
            Vector3f axis = new Vector3f(spin).normalize();
            turn.premul(new Quaternionf().fromAxisAngleRad(axis, rate)).normalize();
        }
    }

    /** On the ground: what is tall goes over, and what is not comes to rest. */
    private void tip() {
        boolean isTall = half.y > Math.max(half.x, half.z) * TIPS;
        Vector3f up = turn.transform(new Vector3f(0.0F, 1.0F, 0.0F));
        float lean = Math.abs(up.y);
        if (!isTall || lean < 0.12F) {
            spin.mul(0.45F);
            return;
        }
        Vector3f way = new Vector3f(up.x, 0.0F, up.z);
        if (way.lengthSquared() < 1.0E-4F) {
            way.set(spin.x + 0.01F, 0.0F, spin.z + 0.02F);
        }
        way.normalize();
        float faster = Math.min(TIP_MOST, spin.length() * 0.6F + TIP_FASTER * (1.0F + 2.0F * (1.0F - lean)));
        // Up cross a direction is the axis that takes up to it; one that is upside down goes the other way round.
        Vector3f axis = new Vector3f(0.0F, 1.0F, 0.0F).cross(way);
        spin.set(up.y >= 0.0F ? axis : axis.negate()).normalize(faster);
    }

    void draw(ClientLevel level, PoseStack pose, MultiBufferSource buffers, Vec3 camera, float partial) {
        Vec3 now = last.lerp(at, partial);
        float shrink = Mth.clamp((life - age - partial) / SHRINK_TICKS, 0.02F, 1.0F);
        int light = LevelRenderer.getLightColor(level, BlockPos.containing(now));
        pose.pushPose();
        pose.translate(now.x - camera.x, now.y - camera.y, now.z - camera.z);
        pose.mulPose(new Quaternionf(lastTurn).slerp(turn, partial));
        pose.scale(shrink, shrink, shrink);
        mesh.draw(pose, buffers, light, null);
        for (Core core : cores) {
            core.draw(pose, buffers, light);
        }
        pose.popPose();
    }
}
