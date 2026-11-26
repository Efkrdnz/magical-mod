package com.efkrdnz.magical.magic.skill.kinesis.steel;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.boss.unwaking.UnwakingCapabilities;
import com.efkrdnz.magical.boss.unwaking.UnwakingDamageSource;
import com.efkrdnz.magical.entity.MagicOpponentEntity;
import com.efkrdnz.magical.magic.Apex;
import com.efkrdnz.magical.magic.ClassXpService;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.steel.Cut;
import com.efkrdnz.magical.magic.kinesis.steel.GuestPose;
import com.efkrdnz.magical.magic.kinesis.steel.Swordhand;
import com.efkrdnz.magical.magic.skill.kinesis.BrawlService;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.magic.sword.SwordImpacts;
import com.efkrdnz.magical.magic.sword.rack.SwordArms;
import com.efkrdnz.magical.magic.sword.rack.SwordRackRules;
import com.efkrdnz.magical.network.SwordhandCaughtPayload;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * A blow with a blade, stopped between the two palms of Swordhand. What is taken is only the use of the weapon: it
 * stays in the hand it was in, hidden and worth nothing, so there is nothing of it to lose or to have twice.
 */
public final class BladeCatch {
    /** With more of vanilla's hurt time left than this, the blow may be swallowed for nothing. */
    private static final int GRACE = 10;
    private static final ResourceLocation EMPTIED = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "blade_caught");

    private static final Map<UUID, Caught> LIVE = new HashMap<>();
    private static final Map<UUID, Lost> LOST = new HashMap<>();

    /** Somebody whose weapon is not theirs to use for now. */
    private record Lost(LivingEntity body, ItemStack weapon, long until) {
        void ends() {
            AttributeInstance attack = body.getAttribute(Attributes.ATTACK_DAMAGE);
            if (attack != null) {
                attack.removeModifier(EMPTIED);
            }
        }
    }

    private static final class Caught implements KinesisService.Job {
        final ServerPlayer player;
        final LivingEntity attacker;
        final ItemStack blade;
        final boolean isLoser;
        final Vec3 stood;
        final Vec3 from;
        int age;

        Caught(ServerPlayer player, LivingEntity attacker, ItemStack blade) {
            this.player = player;
            this.attacker = attacker;
            this.blade = blade;
            this.isLoser = !blade.isEmpty();
            this.stood = player.position();
            this.from = attacker.position();
        }

        @Override
        public ServerLevel level() {
            return player.serverLevel();
        }

        boolean isHolding() {
            return age < GuestPose.HELD;
        }

        @Override
        public boolean tick() {
            age++;
            if (!player.isAlive() || player.hasDisconnected() || !ReadyHands.swordhanding(player)) {
                return true;
            }
            boolean isThere = attacker.isAlive() && !attacker.isRemoved() && attacker.level() == player.level();
            if (age == Cut.CATCH.lands()) {
                clapped(player, blade);
            }
            if (age < GuestPose.HELD) {
                still(player, stood);
                if (isThere) {
                    still(attacker, from);
                }
                return false;
            }
            if (age == GuestPose.HELD && isThere) {
                Vec3 away = BrawlService.flat(attacker.position().subtract(player.position()));
                SwordCuts.impel(attacker, away.scale(Swordhand.THROWN_BACK).add(0.0D, 0.42D, 0.0D));
                level().playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(), MagicalSounds.KINESIS_THROW.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            }
            if (age >= GuestPose.TAKEN) {
                if (!blade.isEmpty()) {
                    Guests.add(player, blade, (attacker instanceof Player ? Swordhand.LOST_PLAYER : Swordhand.LOST) - GuestPose.TAKEN);
                    level().playSound(null, player.getX(), player.getY(), player.getZ(), MagicalSounds.SWORDHAND_DRAW.get(), SoundSource.PLAYERS, 0.5F, 1.4F);
                }
                return true;
            }
            return false;
        }

        @Override
        public void end() {
            LIVE.remove(player.getUUID(), this);
            Lost lost = isLoser && age < GuestPose.TAKEN ? LOST.remove(attacker.getUUID()) : null;
            if (lost != null) {
                // Let go of before it was theirs: it is its owner's again.
                lost.ends();
                if (attacker instanceof Player other) {
                    other.getCooldowns().removeCooldown(other.getCooldowns().getCooldownGroup(lost.weapon));
                }
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(attacker, new SwordhandCaughtPayload(player.getId(), attacker.getId(), ItemStack.EMPTY, SwordhandCaughtPayload.GIVEN_BACK));
            }
        }
    }

    private BladeCatch() {}

    private static void still(LivingEntity body, Vec3 at) {
        if (body instanceof ServerPlayer player) {
            KinesisService.tether(player, new Vec3(at.x, player.getY(), at.z));
        } else if (!UnwakingCapabilities.controlled(body)) {
            body.setDeltaMovement(0.0D, Math.min(0.0D, body.getDeltaMovement().y), 0.0D);
            if (body instanceof Mob mob) {
                mob.getNavigation().stop();
            }
        }
    }

    /** A blow dealt by the body of somebody, and not by magic. */
    static boolean isBlow(DamageSource source, float amount) {
        return amount > 0.0F && source.getDirectEntity() instanceof LivingEntity direct && direct == source.getEntity()
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !source.is(DamageTypeTags.IS_PROJECTILE) && !source.is(DamageTypeTags.IS_EXPLOSION)
                && !source.is(DamageTypeTags.WITCH_RESISTANT_TO) && !(source instanceof UnwakingDamageSource) && Apex.skillOf(source) == null;
    }

    /** Called from the incoming-damage event: true when the blow has been taken. */
    public static boolean takes(ServerPlayer victim, DamageSource source, float amount) {
        if (!isBlow(source, amount) || !ReadyHands.swordhanding(victim)) {
            return false;
        }
        LivingEntity attacker = (LivingEntity) source.getEntity();
        Caught live = LIVE.get(victim.getUUID());
        if (live != null && live.attacker == attacker && live.isHolding()) {
            return true;
        }
        if (attacker == victim || victim.invulnerableTime > GRACE || KinesisService.spared(victim, attacker)) {
            return false;
        }
        return catches(victim, attacker) || SwordhandService.interposes(victim, attacker);
    }

    private static boolean catches(ServerPlayer victim, LivingEntity attacker) {
        PlayerMagicState state = victim.getData(MagicalAttachments.MAGIC_STATE);
        if (!KinesisService.bonds(state).has(MagicContent.SWORDHAND_CATCH.id().getPath()) || state.isSkillOnCooldown(MagicContent.SWORDHAND_CATCH.id())
                || LIVE.containsKey(victim.getUUID()) || (ReadyHands.ready(victim) & HandPair.BOTH) != HandPair.BOTH
                || !Swordhand.isBefore(victim.position(), victim.getLookAngle(), attacker.position())
                || UnwakingCapabilities.controlled(attacker) || isBeyond(victim, attacker)) {
            return false;
        }
        MagicSkillResolvedStats stats = MagicContent.SWORDHAND_CATCH.resolve(state.tuningFor(MagicContent.SWORDHAND_CATCH.id()));
        // No word about too little mana: every blow would say it.
        if (state.mana() < stats.manaCost() || !SwordhandService.pay(victim, stats.manaCost())) {
            return false;
        }
        state.setSkillCooldown(MagicContent.SWORDHAND_CATCH.id(), Swordhand.catchEvery(SwordhandService.rung(victim), stats.cooldownTicks()));
        state.sync(victim);
        begin(victim, attacker);
        ClassXpService.onSpellCast(victim);
        return true;
    }

    /** One that fights above the hands. */
    private static boolean isBeyond(ServerPlayer victim, LivingEntity attacker) {
        return attacker instanceof MagicOpponentEntity opponent && opponent.difficulty() - 1 + opponent.castBoost() > SwordhandService.rung(victim);
    }

    private static void begin(ServerPlayer victim, LivingEntity attacker) {
        ItemStack held = attacker.getMainHandItem();
        boolean isArmed = SwordRackRules.isWeapon(held) && !SwordWeapons.kind(held).isDrawn() && !LOST.containsKey(attacker.getUUID());
        ItemStack blade = isArmed ? held.copyWithCount(1) : ItemStack.EMPTY;
        int ticks = isArmed ? empties(attacker, held) : 0;
        Caught caught = new Caught(victim, attacker, blade);
        LIVE.put(victim.getUUID(), caught);
        KinesisService.start(caught);
        SwordhandService.claps(victim);
        SwordhandCaughtPayload told = new SwordhandCaughtPayload(victim.getId(), attacker.getId(), blade, ticks);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(victim, told);
    }

    private static void clapped(ServerPlayer player, ItemStack blade) {
        Vec3 look = player.getLookAngle();
        Vec3 at = player.getEyePosition().add(look.scale(1.5D));
        SwordImpacts.parry(player.serverLevel(), at, look.scale(-1.0D), SwordArms.accent(blade));
        player.level().playSound(null, at.x, at.y, at.z, MagicalSounds.SWORDHAND_CATCH.get(), SoundSource.PLAYERS, 1.2F, blade.isEmpty() ? 0.75F : 1.0F);
    }

    /** Its weapon is nothing to it for so many ticks. */
    private static int empties(LivingEntity attacker, ItemStack held) {
        boolean isPlayer = attacker instanceof Player;
        int ticks = isPlayer ? Swordhand.LOST_PLAYER : Swordhand.LOST;
        LOST.put(attacker.getUUID(), new Lost(attacker, held.copy(), attacker.level().getGameTime() + ticks));
        if (attacker instanceof Player other) {
            other.getCooldowns().addCooldown(held, ticks);
            return ticks;
        }
        AttributeInstance attack = attacker.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null) {
            double less = attack.getBaseValue() - SwordArms.attack(held, attack.getBaseValue());
            attack.addOrUpdateTransientModifier(new AttributeModifier(EMPTIED, less, AttributeModifier.Operation.ADD_VALUE));
        }
        return ticks;
    }

    /** Whether this player may strike with what is in their hand. */
    public static boolean mayStrike(Player player) {
        Lost lost = LOST.get(player.getUUID());
        return lost == null || !ItemStack.isSameItem(lost.weapon, player.getMainHandItem());
    }

    static void tick() {
        for (Map.Entry<UUID, Lost> entry : List.copyOf(LOST.entrySet())) {
            Lost lost = entry.getValue();
            // One that has another thing in its hand has lost nothing it could strike with.
            boolean isChanged = lost.body instanceof Mob && !ItemStack.isSameItem(lost.weapon, lost.body.getMainHandItem());
            if (lost.body.isRemoved() || isChanged || lost.body.level().getGameTime() >= lost.until) {
                lost.ends();
                LOST.remove(entry.getKey());
            }
        }
    }

    static void clear() {
        LIVE.clear();
        LOST.values().forEach(Lost::ends);
        LOST.clear();
    }
}
