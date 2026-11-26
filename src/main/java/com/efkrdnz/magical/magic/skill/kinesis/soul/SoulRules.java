package com.efkrdnz.magical.magic.skill.kinesis.soul;

import com.efkrdnz.magical.boss.unwaking.UnwakingCapabilities;
import com.efkrdnz.magical.entity.MagicOpponentEntity;
import com.efkrdnz.magical.entity.TrainingDummyEntity;

import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.service.CasterOwned;
import com.efkrdnz.magical.magic.status.MagicStatus;
import com.efkrdnz.magical.magic.status.MagicStatusService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/** Who has a soul that can be taken, and what a body without one is. */
public final class SoulRules {
    /** On a mob whose mind this took away, so one loaded from a save without the status is given it back. */
    private static final String EMPTIED = "magical:soulless";
    private static final double FALL = 0.08D;
    private static final double DRAG = 0.6D;

    private SoulRules() {}

    /** Something lives in it that can be got at, or did: not a boss, and not a thing somebody made. */
    public static boolean isSouled(LivingEntity body) {
        return !body.isInvulnerable() && !(body instanceof ArmorStand) && !(body instanceof TrainingDummyEntity) && !(body instanceof CasterOwned)
                && !(body instanceof MagicOpponentEntity) && !(body instanceof EnderDragon) && !body.getType().is(Tags.EntityTypes.BOSSES)
                && !UnwakingCapabilities.controlled(body) && Bodies.isBody(body);
    }

    /** And it is in there now. */
    public static boolean hasSoul(LivingEntity body) {
        if (!body.isAlive() || !isSouled(body)) {
            return false;
        }
        if (body instanceof Player player && (player.isCreative() || player.isSpectator() || Spirits.isOut(player))) {
            return false;
        }
        return !MagicStatusService.has(body, MagicStatus.SOULLESS);
    }

    /** And this wielder may. */
    public static boolean mayTake(ServerPlayer wielder, LivingEntity body) {
        return hasSoul(body) && !KinesisService.spared(wielder, body) && !(body instanceof Player player && !wielder.canHarmPlayer(player));
    }

    // ---- a body without one (MagicStatus.SOULLESS) ----

    public static void empty(LivingEntity body) {
        if (body instanceof Mob mob) {
            if (!mob.isNoAi()) {
                mob.setNoAi(true);
                mob.getPersistentData().putBoolean(EMPTIED, true);
            }
            mob.setTarget(null);
            mob.getNavigation().stop();
        } else if (body instanceof ServerPlayer player) {
            player.stopUsingItem();
            player.setSprinting(false);
        }
    }

    public static void fill(LivingEntity body) {
        if (body instanceof Mob mob && mob.getPersistentData().getBoolean(EMPTIED)) {
            mob.getPersistentData().remove(EMPTIED);
            mob.setNoAi(false);
        }
    }

    /** Joined the world: one whose soul was out when it was saved has it again. */
    static void joined(LivingEntity body) {
        if (body instanceof Mob mob && mob.getPersistentData().contains(EMPTIED) && !MagicStatusService.has(mob, MagicStatus.SOULLESS)) {
            fill(mob);
        }
    }

    /** A mob without a mind is not moved by vanilla at all: it still falls, and still slides to a stop. */
    public static void slump(LivingEntity body) {
        if (!(body instanceof Mob mob) || !mob.isNoAi() || mob.isPassenger()) {
            return;
        }
        Vec3 was = mob.getDeltaMovement();
        Vec3 now = mob.isNoGravity() ? was.scale(DRAG) : new Vec3(was.x * DRAG, (was.y - FALL) * 0.98D, was.z * DRAG);
        mob.setDeltaMovement(now);
        mob.move(MoverType.SELF, now);
        if (mob.onGround() && now.y < 0.0D) {
            mob.setDeltaMovement(now.x, 0.0D, now.z);
        }
    }
}
