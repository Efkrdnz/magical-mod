package com.efkrdnz.magical.magic.skill.kinesis.steel;

import com.efkrdnz.magical.entity.steel.SwordHostEntity;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.steel.HostPose;
import com.efkrdnz.magical.magic.kinesis.steel.Swordhand;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.magic.skill.kinesis.BrawlService;
import com.efkrdnz.magical.magic.skill.kinesis.FinishService;
import com.efkrdnz.magical.magic.skill.kinesis.GuardService;
import com.efkrdnz.magical.magic.sword.SwordImpacts;
import com.efkrdnz.magical.magic.sword.SwordService;
import com.efkrdnz.magical.magic.sword.rack.SwordArms;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * The Host: every sword in neither hand, and every guest, round a body or round their wielder. Round a body they
 * fight; round their wielder each of them, once, meets what comes at that side.
 */
final class SwordHost {
    private static final String SAID = "message.magical.kinesis.swordhand.host";
    private static final double WATCH = 12.0D;
    /** One that stands round its wielder cuts what is this near its line. */
    private static final double CONE = Math.cos(Math.toRadians(60.0D));
    private static final double SHOVES = 0.5D;

    private record Member(int sword, ItemStack arm) {}

    private final ServerPlayer player;
    private final List<Member> members;
    private final SwordHostEntity body;
    private final long until;
    private final List<Long> volleys = new ArrayList<>();
    private int spent;
    private long nextVolley;
    private LivingEntity target;
    /** Their body has died: they go to the next one that is struck. */
    private boolean seeks;

    private SwordHost(ServerPlayer player, List<Member> members, int ticks) {
        this.player = player;
        this.members = members;
        this.until = now() + ticks;
        this.body = SwordHostEntity.of(player, members.stream().map(Member::arm).toList(), SwordhandService.rung(player));
    }

    private long now() {
        return player.level().getGameTime();
    }

    private static MagicSkillResolvedStats stats(ServerPlayer player) {
        return MagicContent.SWORDHAND_HOST.resolve(player.getData(MagicalAttachments.MAGIC_STATE).tuningFor(MagicContent.SWORDHAND_HOST.id()));
    }

    // ---- called ----

    /** Null when they do not come. */
    static SwordHost call(ServerPlayer player) {
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        if (state.isSkillOnCooldown(MagicContent.SWORDHAND_HOST.id())) {
            player.displayClientMessage(Component.translatable("message.magical.skill_cooling"), true);
            return null;
        }
        int present = SwordhandService.present(player);
        if (Integer.bitCount(present) < Swordhand.LEAST) {
            player.displayClientMessage(Component.translatable(SAID + ".few", Swordhand.LEAST), true);
            return null;
        }
        MagicSkillResolvedStats stats = stats(player);
        if (!SwordhandService.pay(player, stats.manaCost())) {
            return null;
        }
        List<Member> members = new ArrayList<>();
        for (int sword = 0; sword < Integer.SIZE; sword++) {
            ItemStack arm = (present & 1 << sword) == 0 ? ItemStack.EMPTY : SwordhandService.armOf(player, sword);
            if (!arm.isEmpty() && SwordhandService.lend(player, sword)) {
                members.add(new Member(sword, arm.copy()));
            }
        }
        state.setSkillCooldown(MagicContent.SWORDHAND_HOST.id(), stats.cooldownTicks());
        state.sync(player);
        SwordHost host = new SwordHost(player, members, stats.durationTicks());
        player.serverLevel().addFreshEntity(host.body);
        host.turnTo(looked(player), false);
        host.sound(MagicalSounds.SWORDHAND_HOST.get(), 1.0F, 1.0F);
        return host;
    }

    /** What its wielder looks at now, of what they may be set on. */
    private static LivingEntity looked(ServerPlayer player) {
        return KinesisService.entityAt(player, Swordhand.HOST_SIGHT, entity -> mayFight(player, entity)) instanceof LivingEntity living ? living : null;
    }

    private static boolean mayFight(ServerPlayer player, Entity entity) {
        return entity instanceof LivingEntity && entity != player && !FinishService.has(entity) && SkillTargets.isHostile(player, entity) && !KinesisService.spared(player, entity);
    }

    /** Told again: on what is looked at now, or home, and from there away. False when they are to go. */
    boolean again() {
        LivingEntity looked = looked(player);
        if (looked == null && target == null && !seeks) {
            return false;
        }
        turnTo(looked, false);
        sound(MagicalSounds.SWORDHAND_HOST.get(), 0.8F, 1.15F);
        return true;
    }

    private void turnTo(LivingEntity to, boolean isSeeking) {
        seeks = isSeeking;
        if (to != target || to == null && !body.isHome()) {
            target = to;
            body.turnTo(to);
        }
    }

    // ---- what its wielder does ----

    /** A swing of theirs has begun that lands so many ticks from now. */
    void follows(int lands) {
        if (now() < nextVolley) {
            return;
        }
        nextVolley = now() + Swordhand.FOLLOWS_EVERY;
        long then = now() + lands + Swordhand.FOLLOWS;
        volleys.add(then);
        body.volley(then);
    }

    /** They have struck that body themselves. */
    void struck(LivingEntity victim) {
        if (seeks && target == null && victim.isAlive() && mayFight(player, victim)) {
            turnTo(victim, false);
        }
    }

    // ---- the tick ----

    /** False when it is over. */
    boolean tick() {
        if (body.isRemoved() || now() >= until && !FinishService.isHosting(player) || !player.isAlive() || player.level() != body.level()) {
            return false;
        }
        for (int i = 0; i < members.size(); i++) {
            int sword = members.get(i).sword();
            if (isLeft(i) && !Guests.isGuest(sword) && !ItemStack.matches(members.get(i).arm(), SwordhandService.armOf(player, sword))) {
                // Another weapon stands in that socket now: what they swing is in nobody's rack.
                return false;
            }
            if (isLeft(i) && !SwordhandService.isLent(player, sword)) {
                if (!Guests.isGuest(sword)) {
                    // The formation has been renumbered, and none of these numbers is what it was.
                    return false;
                }
                spend(i, null);
            }
        }
        if (left() == 0) {
            return false;
        }
        if (FinishService.isHosting(player) || FinishService.has(target)) {
            // All of them are in what they have killed, or it is being killed before them.
            volleys.remove((Long) now());
            return true;
        }
        if (target != null && (!target.isAlive() || target.isRemoved() || target.level() != player.level())) {
            turnTo(null, true);
        } else if (target != null && target.distanceTo(player) > Swordhand.HOST_FAR) {
            turnTo(null, false);
        }
        if (volleys.remove((Long) now())) {
            volley();
        } else if (target != null) {
            turn();
        }
        if (target == null) {
            watch();
        }
        return true;
    }

    private boolean isLeft(int index) {
        return (spent & 1 << index) == 0;
    }

    private int left() {
        return members.size() - Integer.bitCount(spent);
    }

    private void spend(int index, Vec3 way) {
        spent |= 1 << index;
        body.spend(index, way);
    }

    /** One of them in turn. */
    private void turn() {
        int index = HostPose.turn(now() - body.since(), members.size());
        if (index < 0 || !isLeft(index)) {
            return;
        }
        strike(target, List.of(members.get(index).arm()), Swordhand.TURNING);
        Vec3 at = target.getBoundingBox().getCenter();
        SwordImpacts.cut(player.serverLevel(), at, at.subtract(body.pose(index, 0.0F).at()).normalize(), SwordArms.accent(members.get(index).arm()));
        sound(target, MagicalSounds.SWORDHAND_LIGHT.get(), 0.35F, 1.5F);
    }

    /** All of them, from where they stand. */
    private void volley() {
        if (target != null) {
            if (now() - body.since() < HostPose.TRAVEL) {
                return;
            }
            List<ItemStack> arms = new ArrayList<>();
            for (int i = 0; i < members.size(); i++) {
                if (isLeft(i)) {
                    arms.add(members.get(i).arm());
                }
            }
            LivingEntity victim = target;
            Vec3 at = victim.getBoundingBox().getCenter();
            strike(victim, arms, Swordhand.FOLLOWING * arms.size());
            SwordImpacts.shear(player.serverLevel(), at, SwordArms.accent(arms));
            sound(victim, MagicalSounds.SWORDHAND_UNISON.get(), 1.1F, 1.0F);
            return;
        }
        Map<LivingEntity, List<ItemStack>> met = new HashMap<>();
        List<LivingEntity> near = KinesisService.enemies(player, player.getBoundingBox().inflate(HostPose.RANK + body.blade() + 2.0D), each -> true);
        for (int i = 0; i < members.size(); i++) {
            if (!isLeft(i)) {
                continue;
            }
            Vec3 at = body.pose(i, 0.0F).at();
            Vec3 out = HostPose.out(i, members.size(), now());
            LivingEntity nearest = null;
            for (LivingEntity each : near) {
                Vec3 to = BrawlService.flat(each.position().subtract(player.position()));
                if (each.getBoundingBox().distanceToSqr(at) <= Math.pow(body.blade() + 0.8D, 2.0D) && to.dot(out) >= CONE
                        && (nearest == null || each.distanceToSqr(at) < nearest.distanceToSqr(at))) {
                    nearest = each;
                }
            }
            if (nearest != null) {
                met.computeIfAbsent(nearest, key -> new ArrayList<>()).add(members.get(i).arm());
            }
        }
        met.forEach((victim, arms) -> {
            strike(victim, arms, Swordhand.FOLLOWING * arms.size());
            SwordImpacts.shear(player.serverLevel(), victim.getBoundingBox().getCenter(), SwordArms.accent(arms));
        });
        sound(player, MagicalSounds.SWORDHAND_UNISON.get(), met.isEmpty() ? 0.5F : 1.0F, 1.0F);
    }

    private void strike(LivingEntity victim, List<ItemStack> arms, double swords) {
        victim.invulnerableTime = 0;
        AtomicBoolean landed = new AtomicBoolean();
        FinishService.dealing(player, victim, FinishService.Way.HOST, 0, () -> landed.set(SwordArms.strike(player.serverLevel(), player, victim, arms, arms.size(),
                player.damageSources().indirectMagic(body, player), stats(player).damage() * swords, MagicContent.SWORDHAND_HOST.id())));
        if (landed.get() && !FinishService.has(victim)) {
            arms.stream().filter(arm -> DrawnSword.of(arm) != null).forEach(arm -> DrawnTraits.struck(player, victim, arm, stats(player).damage()));
        }
        SwordhandService.struck(player);
    }

    // ---- meeting ----

    /** The one on that side of their wielder; -1 for none. */
    private int facing(Vec3 from) {
        Vec3 way = BrawlService.flat(from.subtract(player.position()));
        int best = -1;
        double most = -2.0D;
        for (int i = 0; i < members.size(); i++) {
            double facing = isLeft(i) ? HostPose.out(i, members.size(), now()).dot(way) : -2.0D;
            if (facing > most) {
                most = facing;
                best = i;
            }
        }
        return best;
    }

    private void watch() {
        ServerLevel level = player.serverLevel();
        for (Entity entity : Bodies.around(level, player, player.getBoundingBox().inflate(WATCH), each -> each instanceof Projectile)) {
            if (left() > 0 && entity instanceof Projectile shot && GuardService.closing(player, shot) && GuardService.mayCatch(player, shot)) {
                Member met = meets(shot.position().subtract(shot.getDeltaMovement().scale(4.0D)));
                SwordCuts.halves(level, met.arm(), shot, GuardService.step(shot));
            }
        }
    }

    /** A blow at their wielder, by that body. True when one of them has met it. */
    boolean interposes(LivingEntity attacker) {
        if (target != null || left() == 0 || FinishService.isHosting(player)) {
            return false;
        }
        Member met = meets(attacker.position());
        Vec3 away = BrawlService.flat(attacker.position().subtract(player.position()));
        SwordCuts.impel(attacker, away.scale(SHOVES).add(0.0D, 0.15D, 0.0D));
        Vec3 at = player.getEyePosition().add(away.scale(1.3D)).subtract(0.0D, 0.35D, 0.0D);
        SwordImpacts.parry(player.serverLevel(), at, away.scale(-1.0D), SwordArms.accent(met.arm()));
        sound(attacker, MagicalSounds.SWORDHAND_PART.get(), 1.0F, 0.85F);
        return true;
    }

    private Member meets(Vec3 from) {
        int index = facing(from);
        Member member = members.get(index);
        spend(index, from.subtract(player.position()));
        SwordhandService.sendAway(player, member.sword());
        return member;
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        sound(player, sound, volume, pitch);
    }

    private void sound(Entity at, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, at.getX(), at.getY() + 1.0D, at.getZ(), sound, SoundSource.PLAYERS, volume, pitch * (0.96F + 0.08F * player.getRandom().nextFloat()));
    }

    /** Every one of them back, but those that are away. */
    void end() {
        for (int i = 0; i < members.size(); i++) {
            if (isLeft(i)) {
                SwordhandService.takeBack(player, members.get(i).sword());
            }
        }
        body.discard();
    }
}
