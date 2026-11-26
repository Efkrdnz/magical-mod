package com.efkrdnz.magical.magic.skill.kinesis.steel;

import com.efkrdnz.magical.boss.unwaking.UnwakingCapabilities;
import com.efkrdnz.magical.magic.CounterableSkillThreat;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicDamageService;
import com.efkrdnz.magical.magic.MagicCounterService;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.kinesis.Brawl;
import com.efkrdnz.magical.magic.kinesis.GuardRule.Answer;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.KinesisLadder;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.SlamPoint;
import com.efkrdnz.magical.magic.kinesis.Strike;
import com.efkrdnz.magical.magic.kinesis.steel.Cut;
import com.efkrdnz.magical.magic.kinesis.steel.Swordhand;
import com.efkrdnz.magical.magic.kinesis.steel.WeaponKind;
import com.efkrdnz.magical.magic.primordial.PrimordialService;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.skill.kinesis.BrawlService;
import com.efkrdnz.magical.magic.skill.kinesis.FinishService;
import com.efkrdnz.magical.magic.skill.kinesis.GuardService;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.magic.sword.SwordImpacts;
import com.efkrdnz.magical.magic.sword.rack.SwordArms;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What a swing of Swordhand does where it lands: to bodies, and to what is flying through it. */
public final class SwordCuts {
    /** Ticks a shield that was chopped is down. */
    private static final int SHIELD_DOWN = 100;
    private static final int REST = 40;
    private static final int REST_BOTH = 100;
    private static final double WIDEST = 2.0D;

    /** One swing of one weapon by this wielder, now. */
    record Swing(ServerPlayer player, int side, Cut cut, WeaponKind kind, ItemStack arm, MagicSkillResolvedStats stats, int rung) {
        double reach() {
            return Swordhand.reach(SwordWeapons.blade(arm, rung, stats.size()), cut, kind);
        }

        double worth() {
            return stats.damage() * Swordhand.worth(rung, cut, kind);
        }

        boolean meets(AABB box) {
            Vec3 look = player.getLookAngle();
            Vec3 up = player.getUpVector(1.0F);
            return Swordhand.meets(box, player.getEyePosition(), look.cross(up), up, look, cut, kind, reach());
        }
    }

    private SwordCuts() {}

    /** True when it struck a body. */
    static boolean land(Swing swing, double fallen) {
        return swing.cut() == Cut.SLAM ? slam(swing, fallen) : cut(swing);
    }

    private static boolean cut(Swing swing) {
        ServerPlayer player = swing.player();
        Vec3 look = player.getLookAngle();
        double knock = (0.2D + swing.stats().knockback()) * KinesisLadder.force(swing.rung()) * DrawnTraits.throwsBy(swing.arm());
        List<LivingEntity> hit = KinesisService.enemies(player, player.getBoundingBox().inflate(swing.reach() + 2.0D),
                body -> swing.meets(body.getBoundingBox()) && player.hasLineOfSight(body));
        LivingEntity faraway = DrawnTraits.faraway(player, swing.arm());
        if (faraway != null && !hit.contains(faraway)) {
            hit = new ArrayList<>(hit);
            hit.add(faraway);
            player.serverLevel().sendParticles(ParticleTypes.PORTAL, faraway.getX(), faraway.getY(0.5D), faraway.getZ(), 24, 0.3D, 0.5D, 0.3D, 0.4D);
        }
        for (LivingEntity body : hit) {
            if (swing.kind() == WeaponKind.AXE && body instanceof Player other && other.isBlocking()) {
                dropShield(other);
            }
            boolean landed = wound(swing, body, swing.worth());
            Vec3 at = body.getBoundingBox().getCenter();
            SwordImpacts.cut(player.serverLevel(), at, look, SwordArms.accent(swing.arm()));
            impel(body, swing.cut() == Cut.RISING ? new Vec3(look.x * 0.12D, 0.72D + 0.06D * swing.rung(), look.z * 0.12D)
                    : BrawlService.flat(body.position().subtract(player.position())).scale(knock * (swing.cut() == Cut.SWEEP ? 1.8D : 1.0D)).add(0.0D, 0.12D, 0.0D));
            if (landed && !FinishService.has(body)) {
                DrawnTraits.struck(player, body, swing.arm(), swing.worth());
            }
        }
        if (swing.cut() == Cut.RISING) {
            hit.stream().filter(body -> body.isAlive() && !FinishService.has(body)).min(Comparator.comparingDouble(player::distanceToSqr)).ifPresent(body -> BrawlService.lift(player, body));
        }
        return !hit.isEmpty();
    }

    private static void dropShield(Player player) {
        ItemStack shield = player.getUseItem();
        player.getCooldowns().addCooldown(shield, SHIELD_DOWN);
        player.stopUsingItem();
        player.level().broadcastEntityEvent(player, (byte) 30);
    }

    static boolean wound(Swing swing, LivingEntity body, double worth) {
        ServerPlayer player = swing.player();
        body.invulnerableTime = 0;
        AtomicBoolean landed = new AtomicBoolean();
        Runnable deal = () -> landed.set(SwordArms.strike(player.serverLevel(), player, body, SwordArms.one(swing.arm()), 1,
                player.damageSources().indirectMagic(player, player), worth, MagicContent.SWORDHAND_CUT.id()));
        if (swing.kind().hasEdge() && swing.cut().isSwing()) {
            // A thrust leaves what it kills on the point.
            FinishService.dealing(player, body, swing.cut().isStraight() ? FinishService.Way.POINT : FinishService.Way.EDGE, swing.side(), deal);
        } else {
            deal.run();
        }
        SwordhandService.wounds(player, body);
        return landed.get();
    }

    /** What bursts off a blow: no weapon's own. */
    static void burst(ServerPlayer player, LivingEntity body, double amount) {
        body.invulnerableTime = 0;
        MagicDamageService.hurt(body, player.damageSources().indirectMagic(player, player), (float) amount, MagicContent.SWORDHAND_DRAW.id());
    }

    static void impel(LivingEntity body, Vec3 shove) {
        if (body.isAlive() && !FinishService.has(body) && !UnwakingCapabilities.controlled(body)) {
            KinesisService.impel(body, shove);
        }
    }

    private static boolean slam(Swing swing, double fallen) {
        ServerPlayer player = swing.player();
        ServerLevel level = player.serverLevel();
        Vec3 at = SlamPoint.of(level, player, player.getEyePosition(), player.getLookAngle(), swing.reach());
        double radius = Swordhand.shock(swing.rung(), swing.stats().size());
        double knock = (0.3D + swing.stats().knockback()) * KinesisLadder.force(swing.rung());
        double harder = Brawl.crash(fallen);
        List<LivingEntity> hit = KinesisService.enemies(player, new AABB(at, at).inflate(radius, radius * 0.6D + 1.0D, radius),
                body -> BrawlService.flatDistance(body, at) <= radius && BrawlService.open(player, at, body));
        for (LivingEntity body : hit) {
            double left = Brawl.falloff(BrawlService.flatDistance(body, at), radius);
            wound(swing, body, swing.worth() * left * harder);
            impel(body, BrawlService.flat(body.position().subtract(at)).scale(knock).add(0.0D, 0.3D + 0.2D * left, 0.0D));
        }
        BrawlService.breaks(level, at, radius, swing.rung(), Strike.SLAM);
        return !hit.isEmpty();
    }

    // ---- out of the air ----

    /** What flies through the swing, while the blade is moving across it. */
    static void clear(Swing swing) {
        ServerPlayer player = swing.player();
        for (Entity entity : Bodies.around(player.serverLevel(), player, player.getBoundingBox().inflate(swing.reach() + 1.0D),
                entity -> entity instanceof Projectile || entity instanceof CounterableSkillThreat)) {
            Vec3 step = GuardService.step(entity);
            AABB box = entity.getBoundingBox();
            // What is quick is through the swing between two ticks: where it is about to be counts as well.
            if (step == null || box.getXsize() > WIDEST * 2.0D || !swing.meets(box) && !swing.meets(box.move(step))) {
                continue;
            }
            if (entity instanceof CounterableSkillThreat threat) {
                part(swing, threat, step);
            } else if (entity instanceof Projectile projectile && GuardService.mayCatch(player, projectile)) {
                halves(player.serverLevel(), swing.arm(), projectile, step);
            }
        }
    }

    /** A shot is two halves of one; a trident only falls. */
    public static void halves(ServerLevel level, ItemStack arm, Projectile shot, Vec3 step) {
        ItemStack of = shot instanceof AbstractArrow arrow ? arrow.getPickupItemStackOrigin()
                : shot instanceof ThrowableItemProjectile thrown ? thrown.getItem() : ItemStack.EMPTY;
        Vec3 at = shot.getBoundingBox().getCenter();
        if (shot instanceof ThrownTrident) {
            // That is somebody's, and the only one they have: struck down, and theirs to fetch.
            shot.setDeltaMovement(step.scale(-0.1D).add(0.0D, -0.1D, 0.0D));
            shot.hurtMarked = true;
            rings(level, arm, at, step);
            return;
        }
        Vec3 aside = step.cross(new Vec3(0.0D, 1.0D, 0.0D));
        aside = aside.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : aside.normalize();
        ItemParticleOption crumb = new ItemParticleOption(ParticleTypes.ITEM, of.isEmpty() ? new ItemStack(Items.FLINT) : of.copyWithCount(1));
        for (int i = -1; i <= 1; i += 2) {
            for (int n = 0; n < 4; n++) {
                Vec3 off = at.add(step.scale(0.12D * n));
                level.sendParticles(crumb, off.x, off.y, off.z, 0, aside.x * i, 0.4D, aside.z * i, 0.14D);
            }
        }
        shot.discard();
        rings(level, arm, at, step);
    }

    private static void part(Swing swing, CounterableSkillThreat threat, Vec3 step) {
        ServerPlayer player = swing.player();
        if (!GuardService.mayMeet(player, threat) || MagicCounterService.hasActivePrompt(player, threat)) {
            return;
        }
        Answer answer = GuardService.answer(player, threat.counterPower());
        // The hand that swings is the one that is spent, so it is not asked whether it is free.
        int wanted = answer.hands() > 1 ? HandPair.BOTH : swing.side();
        if (answer == Answer.NONE || (ReadyHands.able(player, swing.side()) & wanted) != wanted
                || !SwordhandService.pay(player, swing.stats().manaCost())) {
            return;
        }
        Vec3 at = threat.counterEntity().getBoundingBox().getCenter();
        PrimordialService.quell(threat.counterEntity());
        ReadyHands.spend(player, wanted, answer == Answer.BRACE ? REST_BOTH : REST, false);
        rings(player.serverLevel(), swing.arm(), at, step);
    }

    private static void rings(ServerLevel level, ItemStack arm, Vec3 at, Vec3 step) {
        SwordImpacts.parry(level, at, step.normalize(), SwordArms.accent(arm));
        level.playSound(null, at.x, at.y, at.z, MagicalSounds.SWORDHAND_PART.get(), SoundSource.PLAYERS, 1.2F, 0.9F + 0.2F * level.random.nextFloat());
    }
}
