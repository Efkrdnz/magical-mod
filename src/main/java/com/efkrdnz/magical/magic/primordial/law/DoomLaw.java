package com.efkrdnz.magical.magic.primordial.law;

import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.apex.ApexQuake;
import com.efkrdnz.magical.magic.primordial.PrimordialDamage;
import com.efkrdnz.magical.magic.primordial.PrimordialEdits;
import com.efkrdnz.magical.magic.primordial.PrimordialRules;
import com.efkrdnz.magical.magic.primordial.shape.DoomShape;
import com.efkrdnz.magical.magic.service.Bodies;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Doom on the server: the star's descent (and, for Seed, its pursuit), each landing's verdict on the
 * bodies under it, and the sphere of ground it plans to erase. The geometry is {@link DoomShape}'s.
 *
 * <p>A body inside a landing sphere loses {@link PrimordialRules#doomSlice} of its health as true
 * damage, and no totem answers it ({@link PrimordialDamage#finalEnding}). A body under the shadow
 * but outside the sphere is struck by the shock: a lesser blow, and a mob is thrown outward.
 */
public final class DoomLaw extends PrimordialLaw {
    /** The shock's share of a body's health, for a body under the shadow but outside the sphere. */
    private static final float SHOCK_SLICE = 0.12F;
    /** How close to the aim a Seed looks for its mark. */
    private static final double SEED_SEARCH = 12.0D;

    private final DoomShape shape;
    private final boolean[] landed;
    private UUID mark;

    public DoomLaw(PrimordialEntity cast) {
        super(cast);
        this.shape = cast.doom();
        this.landed = new boolean[shape.stars()];
    }

    @Override
    public int length() {
        return shape.length();
    }

    @Override
    public int aftermath() {
        return DoomShape.WOUND_TICKS;
    }

    @Override
    public AABB reach() {
        double across = shape.starfall() ? cast.radius() + shape.shadowRadius() : shape.shadowRadius() + 2.0D;
        return cast.getBoundingBox().inflate(across, shape.eraseRadius() + 6.0D, across);
    }

    @Override
    public void begin(ServerLevel level) {
        if (!shape.seed()) {
            return;
        }
        Vec3 aim = cast.position();
        Bodies.of(level, LivingEntity.class, new AABB(aim, aim).inflate(SEED_SEARCH),
                        body -> body.isAlive() && !cast.exempts(body.getId()))
                .stream().min(Comparator.comparingDouble(body -> body.distanceToSqr(aim)))
                .ifPresent(body -> {
                    mark = body.getUUID();
                    cast.setMark(body.getId());
                });
    }

    @Override
    public void tick(ServerLevel level, List<LivingEntity> bodies, int age) {
        if (mark != null && age < shape.lockTick()) {
            Entity body = level.getEntity(mark);
            if (body != null && body.isAlive()) {
                cast.setPos(body.getX(), body.getY(), body.getZ());
            }
        }
        if (age < shape.impact(shape.stars() - 1) && age % 20 == 0) {
            // A heartbeat that quickens as the star comes, heard well beyond the shadow.
            float fall = (float) shape.fall(0, age);
            level.playSound(null, cast.getX(), cast.getY(), cast.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE,
                    3.0F + 3.0F * fall, 0.5F + 0.5F * fall);
        }
        for (int i = 0; i < landed.length; i++) {
            if (!landed[i] && age >= shape.impact(i)) {
                landed[i] = true;
                land(level, bodies, i);
            }
        }
    }

    private void land(ServerLevel level, List<LivingEntity> bodies, int i) {
        Vec3 centre = cast.position().add(shape.offsetX(i), 0.0D, shape.offsetZ(i));
        double erase = shape.eraseRadius();
        double shadow = shape.shadowRadius();
        float slice = PrimordialRules.doomSlice(cast.stats().tuning().damage());
        for (LivingEntity body : bodies) {
            Vec3 at = body.getBoundingBox().getCenter();
            double flat = Math.hypot(at.x - centre.x, at.z - centre.z);
            if (at.distanceTo(centre) <= erase) {
                PrimordialDamage.hurt(cast, body, Math.max(body.getMaxHealth() * slice, cast.stats().damage() * 0.65F));
            } else if (flat <= shadow && Math.abs(at.y - centre.y) <= erase + 4.0D) {
                PrimordialDamage.hurt(cast, body, body.getMaxHealth() * SHOCK_SLICE);
                if (!(body instanceof Player)) {
                    Vec3 out = new Vec3(at.x - centre.x, 0.0D, at.z - centre.z).normalize().scale(1.4D);
                    body.setDeltaMovement(body.getDeltaMovement().add(out.x, 0.7D, out.z));
                    body.hurtMarked = true;
                }
            }
        }
        level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 8.0F, 0.45F);
        level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 10.0F, 0.35F);
        level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 6.0F, 0.5F);
        ApexQuake.shake(level, centre, 2.2D, shadow * 5.0D, 70);
    }

    @Override
    public int planAt() {
        return shape.seed() ? shape.lockTick() : 0;
    }

    @Override
    public Supplier<PrimordialEdits> planner(ServerLevel level) {
        BlockPos at = cast.blockPosition();
        int floor = level.getMinY() + 1;
        int cap = cap();
        return () -> shape.plan(at.getX(), at.getY(), at.getZ(), floor, cap);
    }

    @Override
    public int cap() {
        return 800_000;
    }
}
