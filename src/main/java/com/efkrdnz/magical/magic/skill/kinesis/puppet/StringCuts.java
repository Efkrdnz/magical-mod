package com.efkrdnz.magical.magic.skill.kinesis.puppet;

import com.efkrdnz.magical.magic.CounterableSkillThreat;
import com.efkrdnz.magical.magic.kinesis.GuardRule.Answer;
import com.efkrdnz.magical.magic.kinesis.puppet.Strand;
import com.efkrdnz.magical.magic.kinesis.puppet.Wire;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.skill.kinesis.GuardService;
import com.efkrdnz.magical.network.StrandShowPayload;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/** How a string is cut: by a blow at it, by whatever is strung, by fire and blasts, and by magic the hands have no answer to. */
public final class StringCuts {
    /** A swing goes through a string that passes this near to the line of it. */
    private static final double NEAR = 0.4D;
    private static final int STRIKES_EVERY = 40;
    private static final int BURNS_EVERY = 5;
    private static final double SAMPLE = 0.8D;
    private static final double WIDEST = 2.0D;

    private StringCuts() {}

    static void tick(StringService strings, ServerPlayer wielder, int age) {
        for (Line line : List.copyOf(strings.lines)) {
            if (!line.isHooked()) {
                continue;
            }
            Vec3 near = line.near(wielder);
            Vec3 far = line.far();
            if (age % BURNS_EVERY == 0 && burns(strings, wielder, line, near, far)) {
                continue;
            }
            struck(strings, wielder, line, near, far);
            strikes(strings, wielder, line, far);
            flown(strings, wielder, line, near, far);
        }
    }

    private static double share(Vec3 near, Vec3 far, Vec3 at) {
        Vec3 way = far.subtract(near);
        return way.lengthSqr() < 1.0E-6D ? 0.0D : Math.max(0.0D, Math.min(1.0D, at.subtract(near).dot(way) / way.lengthSqr()));
    }

    /** True when it was cut through. */
    private static boolean hurt(StringService strings, ServerPlayer wielder, Line line, double amount, double share) {
        line.health -= amount;
        if (line.health <= 0.0D) {
            strings.cut(wielder, line, share);
            return true;
        }
        StringService.show(wielder, line, StrandShowPayload.Kind.PLUCKED, share);
        Vec3 at = line.near(wielder).lerp(line.far(), share);
        StringService.soundAt(wielder.serverLevel(), at, MagicalSounds.PUPPET_STRAIN.get(), 0.8F, 1.2F);
        return false;
    }

    // ---- blows ----

    private static void struck(StringService strings, ServerPlayer wielder, Line line, Vec3 near, Vec3 far) {
        for (ServerPlayer other : wielder.serverLevel().players()) {
            if (other == wielder || !other.swinging || other.swingTime != 0 || other.isSpectator() || !strings.lines.contains(line)) {
                continue;
            }
            Vec3 eye = other.getEyePosition();
            Vec3 to = eye.add(other.getLookAngle().scale(other.entityInteractionRange()));
            if (Wire.between(near, far, eye, to) <= NEAR) {
                ItemStack arm = other.getItemInHand(other.swingingArm == null ? InteractionHand.MAIN_HAND : other.swingingArm);
                hurt(strings, wielder, line, hasEdge(arm) ? Strand.EDGE : other.getAttributeValue(Attributes.ATTACK_DAMAGE), share(near, far, eye.lerp(to, 0.6D)));
            }
        }
    }

    private static boolean hasEdge(ItemStack arm) {
        return arm.is(ItemTags.SWORDS) || arm.is(ItemTags.AXES) || arm.is(Tags.Items.TOOLS_SHEAR);
    }

    /** What is strung, and can, strikes at what holds it. */
    private static void strikes(StringService strings, ServerPlayer wielder, Line line, Vec3 far) {
        if (!strings.lines.contains(line) || line.age % STRIKES_EVERY != 0 || !(line.body instanceof Mob mob) || !(mob instanceof Enemy) && mob.getTarget() == null || mob.isNoAi()
                || mob.getAttribute(Attributes.ATTACK_DAMAGE) == null) {
            return;
        }
        mob.swing(InteractionHand.MAIN_HAND, true);
        hurt(strings, wielder, line, mob.getAttributeValue(Attributes.ATTACK_DAMAGE), 0.96D);
    }

    // ---- fire ----

    private static boolean burns(StringService strings, ServerPlayer wielder, Line line, Vec3 near, Vec3 far) {
        if (line.body != null && line.body.isOnFire()) {
            strings.cut(wielder, line, 0.97D);
            return true;
        }
        ServerLevel level = wielder.serverLevel();
        int points = (int) Math.ceil(near.distanceTo(far) / SAMPLE);
        for (int i = 0; i <= points; i++) {
            double share = i / (double) Math.max(1, points);
            BlockPos pos = BlockPos.containing(near.lerp(far, share));
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.FIRE) || state.getFluidState().is(FluidTags.LAVA) || state.is(BlockTags.CAMPFIRES) && state.getValue(CampfireBlock.LIT)) {
                strings.cut(wielder, line, share);
                return true;
            }
        }
        return false;
    }

    /** What a blast reaches. */
    public static void blast(ServerLevel level, Vec3 at, double reach) {
        for (StringService strings : StringService.all()) {
            ServerPlayer wielder = strings.wielder(level);
            if (wielder == null) {
                continue;
            }
            for (Line line : List.copyOf(strings.lines)) {
                Vec3 near = line.near(wielder);
                Vec3 far = line.far();
                if (line.isHooked() && Wire.off(near, far, at) <= reach) {
                    strings.cut(wielder, line, share(near, far, at));
                }
            }
        }
    }

    // ---- what flies ----

    /** Magic that would go through a Guard, and anything that burns. */
    private static void flown(StringService strings, ServerPlayer wielder, Line line, Vec3 near, Vec3 far) {
        if (!strings.lines.contains(line)) {
            return;
        }
        for (Entity entity : Bodies.around(wielder.serverLevel(), wielder, new AABB(near, far).inflate(1.0D),
                entity -> entity instanceof Projectile || entity instanceof CounterableSkillThreat)) {
            Vec3 step = GuardService.step(entity);
            if (step == null || entity.getBbWidth() > WIDEST * 2.0D) {
                continue;
            }
            Vec3 at = entity.getBoundingBox().getCenter();
            if (Wire.between(near, far, at.subtract(step), at) > entity.getBbWidth() * 0.5D + 0.1D) {
                continue;
            }
            boolean isBurning = entity.isOnFire() && (!(entity instanceof Projectile shot) || shot.getOwner() != wielder);
            boolean isTooMuch = entity instanceof CounterableSkillThreat threat && GuardService.mayMeet(wielder, threat)
                    && GuardService.answer(wielder, threat.counterPower()) == Answer.NONE;
            if (isBurning || isTooMuch) {
                strings.cut(wielder, line, share(near, far, at));
                return;
            }
        }
    }
}
