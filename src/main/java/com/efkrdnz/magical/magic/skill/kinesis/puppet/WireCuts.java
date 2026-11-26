package com.efkrdnz.magical.magic.skill.kinesis.puppet;

import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicDamageService;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.apex.ApexTerrainMode;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.puppet.Wire;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.skill.kinesis.FinishService;
import com.efkrdnz.magical.magic.skill.kinesis.GuardService;
import com.efkrdnz.magical.magic.skill.kinesis.steel.SwordCuts;
import com.efkrdnz.magical.network.StrandShowPayload;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What a string does that is tight, which is whatever a wire does: it goes through what goes through it. */
final class WireCuts {
    /** A body moves so far in a tick at the most, to be looked at. */
    private static final double ROUND = 4.0D;
    private static final double THICK = 0.3D;
    private static final double SAMPLE = 0.5D;
    private static final int PLANTS = 3;

    /** Where every body near to one was a tick ago, and when each may be cut again. */
    private final Map<LivingEntity, Vec3> were = new HashMap<>();
    private final Map<LivingEntity, Integer> again = new HashMap<>();
    private int age;

    void tick(StringService strings, ServerPlayer wielder) {
        age++;
        again.values().removeIf(until -> until <= age);
        Map<LivingEntity, Vec3> now = new HashMap<>();
        int plants = PLANTS;
        for (Line line : List.copyOf(strings.lines)) {
            if (!line.isTaut(wielder)) {
                line.lastNear = null;
                line.lastFar = null;
                continue;
            }
            Vec3 near = line.near(wielder);
            Vec3 far = line.far();
            Vec3 fromNear = line.lastNear == null ? near : line.lastNear;
            Vec3 fromFar = line.lastFar == null ? far : line.lastFar;
            line.lastNear = near;
            line.lastFar = far;
            bodies(strings, wielder, line, new Vec3[] {fromNear, fromFar, near, far}, now);
            shots(wielder, line, near, far);
            plants -= plants > 0 ? plants(wielder, near, far, plants) : 0;
        }
        were.clear();
        were.putAll(now);
    }

    // ---- bodies ----

    private void bodies(StringService strings, ServerPlayer wielder, Line line, Vec3[] run, Map<LivingEntity, Vec3> now) {
        AABB round = new AABB(run[0], run[1]).minmax(new AABB(run[2], run[3])).inflate(ROUND);
        for (LivingEntity body : KinesisService.enemies(wielder, round, body -> !line.isIn(body) && !FinishService.has(body))) {
            now.put(body, body.position());
            Vec3 was = were.get(body);
            if (was == null || again.containsKey(body)) {
                continue;
            }
            Wire.Crossing crossing = Wire.cross(run[0], run[1], run[2], run[3], body.getBoundingBox(), body.position().subtract(was));
            if (crossing != null) {
                again.put(body, age + Wire.AGAIN);
                cut(strings, wielder, line, body, crossing);
            }
        }
    }

    private static void cut(StringService strings, ServerPlayer wielder, Line line, LivingEntity body, Wire.Crossing crossing) {
        float amount = (float) (StringService.stats(wielder).damage() * Wire.damage(crossing.speed()) / Wire.LEAST);
        float before = body.getHealth();
        FinishService.severing(wielder, body, crossing, () -> {
            body.invulnerableTime = 0;
            MagicDamageService.hurt(body, wielder.damageSources().indirectMagic(wielder, wielder), amount, MagicContent.PUPPET_STRING.id());
        });
        Vec3 near = line.near(wielder);
        StringService.show(wielder, line, StrandShowPayload.Kind.CUTS, share(near, line.far(), crossing.point()));
        StringService.soundAt(wielder.serverLevel(), crossing.point(), MagicalSounds.PUPPET_WIRE.get(), 1.0F, 0.9F + 0.2F * wielder.getRandom().nextFloat());
        if (body.getHealth() < before || !body.isAlive()) {
            strings.learn(wielder);
        }
    }

    private static double share(Vec3 near, Vec3 far, Vec3 at) {
        return Math.min(1.0D, near.distanceTo(at) / Math.max(0.1D, near.distanceTo(far)));
    }

    // ---- shots ----

    /** One that meets a wire is two halves of one. */
    private static void shots(ServerPlayer wielder, Line line, Vec3 near, Vec3 far) {
        ServerLevel level = wielder.serverLevel();
        for (Projectile shot : Bodies.of(level, Projectile.class, new AABB(near, far).inflate(ROUND), shot -> shot.isAlive() && !line.isIn(shot))) {
            Vec3 step = GuardService.mayCatch(wielder, shot) ? GuardService.step(shot) : null;
            if (step == null) {
                continue;
            }
            Vec3 at = shot.getBoundingBox().getCenter();
            if (Wire.between(near, far, at, at.add(step)) <= THICK + shot.getBbWidth() * 0.5D) {
                SwordCuts.halves(level, ItemStack.EMPTY, shot, step);
                StringService.show(wielder, line, StrandShowPayload.Kind.CUTS, share(near, far, at));
            }
        }
    }

    // ---- plants ----

    /** How many it broke. */
    private static int plants(ServerPlayer wielder, Vec3 near, Vec3 far, int most) {
        if (ApexService.terrainModeFor(wielder) != ApexTerrainMode.LASTING) {
            return 0;
        }
        ServerLevel level = wielder.serverLevel();
        int points = (int) Math.ceil(near.distanceTo(far) / SAMPLE);
        int broken = 0;
        for (int i = 0; i <= points && broken < most; i++) {
            BlockPos pos = BlockPos.containing(near.lerp(far, i / (double) Math.max(1, points)));
            if (isFrail(level.getBlockState(pos)) && KinesisService.mayTake(wielder, pos, KinesisService.rung(wielder))) {
                level.destroyBlock(pos, true, wielder);
                broken++;
            }
        }
        return broken;
    }

    private static boolean isFrail(BlockState state) {
        return state.getBlock() instanceof BushBlock || state.getBlock() instanceof VineBlock || state.is(Blocks.COBWEB);
    }
}
