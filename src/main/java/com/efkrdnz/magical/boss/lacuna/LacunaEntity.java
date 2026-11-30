package com.efkrdnz.magical.boss.lacuna;

import com.efkrdnz.magical.entity.golem.GolemEntity;
import com.efkrdnz.magical.magic.MagicAttribute;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicMobCastingService;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.blast.BlastSpec;
import com.efkrdnz.magical.magic.blast.MagicExplosionService;
import com.efkrdnz.magical.magic.golem.GolemSpells;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.visual.name.SkillNames;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Lacuna: a mage whose face is a hole in the world. It drifts until it sees a player, locks onto
 * them, and lifts its arms to cast: a cloud gathers round them and clears to show an arena of
 * another world's sky ({@link LacunaGlobeEntity}), sealed round them and it. Inside it fights from
 * {@link LacunaPattern} - folds of space where a player stands, arrows through the wall, pillars
 * dropped through the sky, a breath that drags everything to it and a breath that throws everything
 * away, a golem pulled through a rift, and in its last third a player's own spell thrown back - and
 * between those it casts from its own book of Spatial, Arcane and Soul magic, and blinks away from
 * whoever presses it. When it falls the arena cracks and breaks and the ground comes back. Never
 * saved: a fight that is interrupted is simply over.
 */
public final class LacunaEntity extends Monster {
    private static final EntityDataAccessor<Boolean> CASTING = SynchedEntityData.defineId(LacunaEntity.class, EntityDataSerializers.BOOLEAN);

    public static final float MAX_HEALTH = 1000.0F;
    public static final double SCALE = 1.4D;
    /** How far it sees a player to lock onto, and how long it raises its arms before the arena comes. */
    public static final double LOCK_RANGE = 40.0D;
    public static final int LOCK_CAST = 50;
    /** How long it drifts with nobody to lock onto before it leaves. */
    public static final int WANDER_LIMIT = 1200;
    public static final float FOLD_RADIUS = 4.0F;
    public static final float FOLD_POWER = 16.0F;
    public static final int FOLD_WARNING = 30;
    public static final int VOLLEY_WARNING = 20;
    public static final int VOLLEY_ARROWS = 8;
    public static final int MOST_GOLEMS = 2;
    public static final int MOST_MONOLITHS = 4;
    /** A breath in drags everything toward it this long, then strikes what it drew. */
    public static final int INHALE_TICKS = 60;
    public static final double INHALE_PULL = 0.14D;
    public static final float BREATH_RADIUS = 6.0F;
    public static final float BREATH_POWER = 22.0F;
    /** Ticks between two spells from its book, and how near a body must press it before it blinks away. */
    public static final int SPELL_GAP = 45;
    public static final double PRESSED = 3.0D;
    public static final int BLINK_COOLDOWN = 160;

    private static final BlockState[] MONOLITHS = {
            Blocks.OBSIDIAN.defaultBlockState(), Blocks.DEEPSLATE_BRICKS.defaultBlockState(),
            Blocks.AMETHYST_BLOCK.defaultBlockState(), Blocks.END_STONE_BRICKS.defaultBlockState(),
            Blocks.CRYING_OBSIDIAN.defaultBlockState(), Blocks.PURPUR_BLOCK.defaultBlockState()};
    private static final List<MagicAttribute> BOOK = List.of(MagicAttribute.SPATIAL, MagicAttribute.ARCANE, MagicAttribute.SOUL);

    private LacunaGlobeEntity globe;
    private ServerBossEvent bar;
    private UUID locked;
    private int lockAge = -1;
    private int wandering;
    private int moveTimer = 60;
    private int moveIndex;
    private LacunaPattern.Phase phase = LacunaPattern.Phase.FIRST;
    private int inhale = -1;
    private int spellTimer = SPELL_GAP;
    private int blinkCooldown;
    private final List<Pending> pending = new ArrayList<>();
    private final List<UUID> golems = new ArrayList<>();
    private final List<UUID> monoliths = new ArrayList<>();
    private PlayerMagicState magic;
    private int globeRadius = GlobeShape.DEFAULT;
    private UUID summoner;

    private record Pending(LacunaPattern.Move move, Vec3 at, UUID target, int[] left, float radius) {}

    public LacunaEntity(EntityType<? extends LacunaEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        xpReward = 800;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.ARMOR, 12.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 6.0D)
                .add(Attributes.FOLLOW_RANGE, 64.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.2D)
                .add(Attributes.SCALE, SCALE);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CASTING, false);
    }

    /** Whether its arms are raised: locking on, or casting from its book. */
    public boolean casting() {
        return entityData.get(CASTING);
    }

    /** The radius of the arena it will raise; a game test asks for a small one. */
    public void setGlobeRadius(int radius) {
        globeRadius = radius;
    }

    /** The player who called it, whom it looks for first. */
    public void setSummoner(UUID player) {
        summoner = player;
    }

    public LacunaGlobeEntity globe() {
        return globe;
    }

    @Override
    protected void registerGoals() {}

    @Override
    public void tick() {
        noPhysics = true;
        super.tick();
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return;
        }
        if (globe == null) {
            seek(level);
            return;
        }
        if (globe.isRemoved()) {
            discard();
            return;
        }
        tickBar();
        drift(level);
        if (!globe.formed()) {
            return;
        }
        if (blinkCooldown > 0) {
            blinkCooldown--;
        }
        tickInhale(level);
        tickPending(level);
        if (--spellTimer <= 0) {
            castFromBook(level);
        }
        if (casting() && spellTimer < SPELL_GAP - 14) {
            entityData.set(CASTING, false);
        }
        if (--moveTimer <= 0) {
            phase = LacunaPattern.Phase.of(getHealth() / getMaxHealth());
            perform(level, LacunaPattern.at(phase, moveIndex++));
            moveTimer = phase.gap();
        }
    }

    // ---- before the arena: drifting, locking on, the cloud ----

    private void seek(ServerLevel level) {
        ServerPlayer target = locked == null ? null : level.getPlayerByUUID(locked) instanceof ServerPlayer p ? p : null;
        if (target == null || !target.isAlive() || target.isSpectator() || target.distanceTo(this) > LOCK_RANGE * 1.5D) {
            locked = null;
            lockAge = -1;
            entityData.set(CASTING, false);
            target = choose(level);
            if (target == null) {
                hover(position().add(Math.sin(tickCount * 0.02D) * 0.02D, Math.sin(tickCount * 0.05D) * 0.01D, 0.0D));
                if (++wandering > WANDER_LIMIT) {
                    level.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1.0D, getZ(), 40, 0.4D, 1.0D, 0.4D, 0.1D);
                    discard();
                }
                return;
            }
            locked = target.getUUID();
            lockAge = 0;
            target.displayClientMessage(Component.translatable("message.magical.lacuna.seen"), true);
            level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.WARDEN_NEARBY_CLOSEST, SoundSource.HOSTILE, 2.0F, 0.6F);
        }
        wandering = 0;
        setTarget(target);
        lookAt(EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
        entityData.set(CASTING, true);
        lockAge++;
        // The cloud gathers round the one it has seen before the arena takes them.
        double r = 6.0D - lockAge * 0.08D;
        for (int i = 0; i < 6; i++) {
            double a = (lockAge * 0.3D) + i * Math.PI / 3.0D;
            level.sendParticles(ParticleTypes.CLOUD, target.getX() + Math.cos(a) * r, target.getY() + 0.2D + (i % 3) * 0.8D,
                    target.getZ() + Math.sin(a) * r, 2, 0.3D, 0.3D, 0.3D, 0.01D);
        }
        level.sendParticles(ParticleTypes.ENCHANT, getX(), getY() + getBbHeight() * 0.9D, getZ(), 8, 0.6D, 0.4D, 0.6D, 0.6D);
        if (lockAge >= LOCK_CAST) {
            cast(level, target);
        }
    }

    /** The player it locks onto: the one who called it if it can, else the nearest in sight. */
    private ServerPlayer choose(ServerLevel level) {
        if (summoner != null && level.getPlayerByUUID(summoner) instanceof ServerPlayer called
                && called.isAlive() && !called.isSpectator() && called.distanceTo(this) <= LOCK_RANGE) {
            return called;
        }
        ServerPlayer best = null;
        double nearest = LOCK_RANGE * LOCK_RANGE;
        for (ServerPlayer player : level.players()) {
            double d = player.distanceToSqr(this);
            if (player.isAlive() && !player.isSpectator() && d < nearest && hasLineOfSight(player)) {
                nearest = d;
                best = player;
            }
        }
        return best;
    }

    /** The spell that becomes the arena: the sphere raised round the one it locked onto, and it steps in. */
    private void cast(ServerLevel level, ServerPlayer target) {
        BlockPos ground = target.blockPosition().below();
        for (int down = 0; down < 24 && level.getBlockState(ground).isAir(); down++) {
            ground = ground.below();
        }
        globe = LacunaGlobeEntity.raise(level, ground, globeRadius);
        globe.bind(this);
        double away = Math.min(14.0D, globe.radius() * 0.45D);
        Vec3 off = position().subtract(target.position()).multiply(1.0D, 0.0D, 1.0D);
        off = off.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, away) : off.normalize().scale(away);
        Vec3 into = new Vec3(globe.getX() + off.x, globe.floorTop() + 1.0D, globe.getZ() + off.z);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1.0D, getZ(), 40, 0.5D, 1.2D, 0.5D, 0.1D);
        setPos(into.x, into.y, into.z);
        entityData.set(CASTING, false);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 3.0F, 0.6F);
    }

    // ---- the fight ----

    private List<ServerPlayer> players(ServerLevel level) {
        List<ServerPlayer> out = new ArrayList<>();
        for (UUID id : globe.held()) {
            if (level.getEntity(id) instanceof ServerPlayer player && player.isAlive() && !player.isSpectator()) {
                out.add(player);
            }
        }
        return out;
    }

    private ServerPlayer pick(ServerLevel level) {
        if (getTarget() instanceof ServerPlayer current && current.isAlive() && globe.holds(current.getUUID()) && getRandom().nextFloat() < 0.6F) {
            return current;
        }
        List<ServerPlayer> players = players(level);
        return players.isEmpty() ? null : players.get(getRandom().nextInt(players.size()));
    }

    /** Hangs a little over the floor, keeping some way from its target, and turns to face it. */
    private void drift(ServerLevel level) {
        LivingEntity target = getTarget();
        Vec3 goal;
        double floor = globe.floorTop() + 0.6D + Math.sin(tickCount * 0.06D) * 0.25D;
        if (inhale >= 0) {
            goal = new Vec3(getX(), floor + 2.0D, getZ());
        } else if (target != null && target.isAlive()) {
            Vec3 mine = position().subtract(target.position()).multiply(1.0D, 0.0D, 1.0D);
            mine = mine.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : mine.normalize();
            // Circles its target at a mage's distance, turning slowly round it.
            double turn = 0.01D;
            Vec3 side = new Vec3(-mine.z, 0.0D, mine.x).scale(turn);
            Vec3 at = target.position().add(mine.add(side).normalize().scale(11.0D));
            Vec3 rel = at.subtract(globe.position()).multiply(1.0D, 0.0D, 1.0D);
            double keep = globe.shape().floorWidth() * 0.5D - 4.0D;
            if (rel.length() > keep) {
                rel = rel.normalize().scale(keep);
            }
            goal = new Vec3(globe.getX() + rel.x, floor, globe.getZ() + rel.z);
            if (target.distanceTo(this) < PRESSED && blinkCooldown <= 0) {
                blink(level);
                return;
            }
        } else {
            goal = new Vec3(getX(), floor, getZ());
        }
        hover(position().add(goal.subtract(position()).scale(0.05D)));
        if (target != null) {
            lookAt(EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
            yBodyRot = getYRot();
        }
    }

    private void hover(Vec3 next) {
        setPos(next.x, next.y, next.z);
        setDeltaMovement(Vec3.ZERO);
    }

    /** Steps through space to the far side of the arena from whoever pressed it. */
    private void blink(ServerLevel level) {
        blinkCooldown = BLINK_COOLDOWN;
        LivingEntity target = getTarget();
        Vec3 from = position();
        Vec3 away = target == null ? new Vec3(1.0D, 0.0D, 0.0D) : position().subtract(target.position()).multiply(1.0D, 0.0D, 1.0D);
        away = away.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : away.normalize();
        Vec3 rel = from.subtract(globe.position()).multiply(1.0D, 0.0D, 1.0D).add(away.scale(14.0D));
        double keep = globe.shape().floorWidth() * 0.5D - 4.0D;
        if (rel.length() > keep) {
            rel = rel.normalize().scale(keep);
        }
        hover(new Vec3(globe.getX() + rel.x, globe.floorTop() + 0.6D, globe.getZ() + rel.z));
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, from.x, from.y + 1.4D, from.z, 40, 0.4D, 1.0D, 0.4D, 0.1D);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1.4D, getZ(), 40, 0.4D, 1.0D, 0.4D, 0.1D);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 2.0F, 0.5F);
    }

    /** Does a move at once, as the fight would: for captures and tests. */
    public void force(LacunaPattern.Move move) {
        if (level() instanceof ServerLevel level && globe != null && globe.formed()) {
            perform(level, move);
            moveTimer = Math.max(moveTimer, phase.gap());
        }
    }

    private void perform(ServerLevel level, LacunaPattern.Move move) {
        ServerPlayer target = pick(level);
        if (target == null) {
            return;
        }
        setTarget(target);
        switch (move) {
            case FOLD -> {
                fold(target, FOLD_RADIUS, FOLD_WARNING);
                if (phase != LacunaPattern.Phase.FIRST) {
                    // Later, the floor folds where they would run to as well.
                    Vec3 ahead = target.getDeltaMovement().multiply(1.0D, 0.0D, 1.0D).scale(30.0D);
                    pending.add(new Pending(LacunaPattern.Move.FOLD, new Vec3(target.getX() + ahead.x, globe.floorTop(), target.getZ() + ahead.z),
                            target.getUUID(), new int[] {FOLD_WARNING + 10}, FOLD_RADIUS));
                }
            }
            case VOLLEY -> {
                for (int i = 0; i < 3; i++) {
                    pending.add(new Pending(move, wallPoint(0.15D + 0.15D * i), target.getUUID(), new int[] {VOLLEY_WARNING + 4 * i}, 0.0F));
                }
            }
            case MONOLITH -> monolith(level, target);
            case BREATHE_IN -> breatheIn(level);
            case BREATHE_OUT -> breatheOut(level);
            case RIFT -> rift(level, target);
            case ECHO -> echo(level);
        }
    }

    private void fold(LivingEntity target, float radius, int warning) {
        pending.add(new Pending(LacunaPattern.Move.FOLD, new Vec3(target.getX(), globe.floorTop(), target.getZ()), target.getUUID(),
                new int[] {warning}, radius));
    }

    /** A point just inside the shell at a random bearing, this share of the radius above the middle. */
    private Vec3 wallPoint(double height) {
        double bearing = getRandom().nextDouble() * Math.PI * 2.0D;
        double r = globe.radius() - 2.5D;
        double y = globe.radius() * height;
        double across = Math.sqrt(Math.max(1.0D, r * r - y * y));
        return globe.position().add(Math.cos(bearing) * across, y, Math.sin(bearing) * across);
    }

    private void tickPending(ServerLevel level) {
        Iterator<Pending> it = pending.iterator();
        while (it.hasNext()) {
            Pending p = it.next();
            int left = --p.left()[0];
            switch (p.move()) {
                case FOLD -> {
                    if (left % 5 == 0) {
                        ring(level, p.at(), p.radius());
                    }
                    if (left <= 0) {
                        MagicExplosionService.explode(level, p.at().add(0.0D, 0.3D, 0.0D),
                                new BlastSpec(MagicAttribute.SPATIAL, FOLD_POWER, p.radius(), 0.0F, p.radius() * 1.1F), this);
                        it.remove();
                    }
                }
                case VOLLEY -> {
                    if (left > 0 && left % 2 == 0) {
                        level.sendParticles(ParticleTypes.REVERSE_PORTAL, p.at().x, p.at().y, p.at().z, 8, 0.6D, 0.6D, 0.6D, 0.05D);
                    }
                    if (left <= 0 && -left % 3 == 0) {
                        arrow(level, p);
                    }
                    if (-left >= 3 * (VOLLEY_ARROWS - 1)) {
                        it.remove();
                    }
                }
                default -> it.remove();
            }
        }
    }

    private void ring(ServerLevel level, Vec3 at, float radius) {
        int points = 32;
        for (int i = 0; i < points; i++) {
            double a = i * Math.PI * 2.0D / points + tickCount * 0.05D;
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x + Math.cos(a) * radius, at.y + 0.1D, at.z + Math.sin(a) * radius,
                    1, 0.0D, 0.05D, 0.0D, 0.0D);
        }
        level.sendParticles(ParticleTypes.WITCH, at.x, at.y + 0.1D, at.z, 6, radius * 0.4D, 0.05D, radius * 0.4D, 0.0D);
    }

    private void arrow(ServerLevel level, Pending p) {
        if (!(level.getEntity(p.target()) instanceof LivingEntity target) || !target.isAlive()) {
            return;
        }
        Vec3 from = p.at();
        Vec3 to = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        Arrow arrow = new Arrow(level, from.x, from.y, from.z, new ItemStack(Items.ARROW), null);
        arrow.setOwner(this);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        arrow.setBaseDamage(4.0D);
        Vec3 d = to.subtract(from);
        arrow.shoot(d.x, d.y + d.horizontalDistance() * 0.05D, d.z, 2.6F, 4.0F);
        level.addFreshEntity(arrow);
        globe.intrude(arrow);
        level.playSound(null, from.x, from.y, from.z, SoundEvents.CROSSBOW_SHOOT, SoundSource.HOSTILE, 2.0F, 0.7F);
    }

    private void monolith(ServerLevel level, LivingEntity target) {
        monoliths.removeIf(id -> !(level.getEntity(id) instanceof LacunaMonolithEntity m) || !m.isAlive());
        if (monoliths.size() >= MOST_MONOLITHS) {
            fold(target, FOLD_RADIUS, FOLD_WARNING);
            return;
        }
        Vec3 lead = target.getDeltaMovement().multiply(12.0D, 0.0D, 12.0D);
        Vec3 at = new Vec3(target.getX() + lead.x, globe.floorTop() + 22.0D, target.getZ() + lead.z);
        if (!globe.holds(new Vec3(at.x, globe.floorTop() + 1.0D, at.z))) {
            at = new Vec3(target.getX(), at.y, target.getZ());
        }
        BlockState block = MONOLITHS[getRandom().nextInt(MONOLITHS.length)];
        LacunaMonolithEntity monolith = LacunaMonolithEntity.drop(level, at, block, this);
        monoliths.add(monolith.getUUID());
        globe.intrude(monolith);
        ring(level, new Vec3(at.x, globe.floorTop(), at.z), LacunaMonolithEntity.WIDE * 0.8F);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y, at.z, 60, 1.5D, 1.5D, 1.5D, 0.1D);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 3.0F, 0.3F);
    }

    private void breatheIn(ServerLevel level) {
        if (inhale >= 0) {
            fold(getTarget(), FOLD_RADIUS, FOLD_WARNING);
            return;
        }
        inhale = 0;
        entityData.set(CASTING, true);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 5.0F, 0.4F);
        announce(level, Component.translatable("message.magical.lacuna.breathe_in"));
    }

    /** Drags everything in the arena toward it, harder as the breath goes on, then strikes what it drew in. */
    private void tickInhale(ServerLevel level) {
        if (inhale < 0) {
            return;
        }
        inhale++;
        double pull = INHALE_PULL * Mth.clamp(inhale / (double) (INHALE_TICKS / 2), 0.3D, 1.0D);
        Vec3 heart = position().add(0.0D, getBbHeight() * 0.5D, 0.0D);
        for (UUID id : globe.held()) {
            if (id.equals(getUUID()) || !(level.getEntity(id) instanceof LivingEntity body) || body.getTags().contains(LacunaGlobeEntity.WHOLE_TAG)) {
                continue;
            }
            Vec3 toward = heart.subtract(body.position()).multiply(1.0D, 0.0D, 1.0D);
            if (toward.length() > 2.0D) {
                KinesisService.impel(body, toward.normalize().scale(pull).add(0.0D, body.onGround() ? 0.02D : 0.0D, 0.0D));
            }
        }
        if (inhale % 3 == 0) {
            for (int i = 0; i < 8; i++) {
                double a = getRandom().nextDouble() * Math.PI * 2.0D;
                double r = 6.0D + getRandom().nextDouble() * 14.0D;
                level.sendParticles(ParticleTypes.CLOUD, getX() + Math.cos(a) * r, globe.floorTop() + 0.5D + getRandom().nextDouble() * 3.0D,
                        getZ() + Math.sin(a) * r, 0, -Math.cos(a), 0.0D, -Math.sin(a), 0.5D);
            }
        }
        if (inhale >= INHALE_TICKS) {
            inhale = -1;
            entityData.set(CASTING, false);
            MagicExplosionService.explode(level, heart, new BlastSpec(MagicAttribute.SPATIAL, BREATH_POWER, BREATH_RADIUS, 0.0F, BREATH_RADIUS), this);
        }
    }

    /** Throws everything near it away, and the floor folds under a few of them where they land. */
    private void breatheOut(ServerLevel level) {
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 5.0F, 0.5F);
        announce(level, Component.translatable("message.magical.lacuna.breathe_out"));
        MagicExplosionService.explode(level, position().add(0.0D, 1.0D, 0.0D),
                new BlastSpec(MagicAttribute.WIND, 8.0F, 10.0F, 0.0F, 6.0F), this);
        for (ServerPlayer player : players(level)) {
            fold(player, FOLD_RADIUS * 0.75F, FOLD_WARNING + 10);
        }
    }

    private void rift(ServerLevel level, LivingEntity target) {
        golems.removeIf(id -> !(level.getEntity(id) instanceof LivingEntity body) || !body.isAlive());
        if (golems.size() >= MOST_GOLEMS) {
            fold(target, FOLD_RADIUS, FOLD_WARNING);
            return;
        }
        Vec3 at = wallPoint(0.0D);
        Vec3 foot = new Vec3(at.x, globe.floorTop(), at.z);
        MagicAttribute[] all = MagicAttribute.values();
        int rank = phase == LacunaPattern.Phase.THIRD ? 3 : 2;
        GolemEntity golem = GolemEntity.make(level, all[getRandom().nextInt(all.length)], rank, foot, 0.0F);
        golem.addTag(LacunaGlobeEntity.WHOLE_TAG);
        golem.setTarget(target);
        level.addFreshEntity(golem);
        golems.add(golem.getUUID());
        globe.intrude(golem);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, foot.x, foot.y + 1.5D, foot.z, 120, 0.8D, 1.5D, 0.8D, 0.2D);
        level.playSound(null, foot.x, foot.y, foot.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 3.0F, 0.9F);
        announce(level, Component.translatable("message.magical.lacuna.rift"));
    }

    /** Throws a player's own last spell back at them. */
    private void echo(ServerLevel level) {
        for (ServerPlayer player : players(level)) {
            ResourceLocation id = LacunaEcho.lastCast(player.getUUID());
            if (id == null) {
                continue;
            }
            LacunaEcho.forget(player.getUUID());
            MagicSkillDefinition skill = MagicContent.get(id);
            boolean cast = false;
            if (skill != null) {
                PlayerMagicState state = magic();
                state.unlock(id);
                state.refillMana();
                cast = MagicMobCastingService.cast(this, state, skill, player, 0);
            }
            if (!cast) {
                // A spell it cannot throw back is folded into the ground under its caster instead.
                fold(player, FOLD_RADIUS * 1.5F, FOLD_WARNING);
            }
            entityData.set(CASTING, true);
            spellTimer = SPELL_GAP;
            announce(level, Component.translatable("message.magical.lacuna.echo",
                    skill == null ? Component.literal(id.toString()) : SkillNames.chat(skill)));
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.HOSTILE, 3.0F, 0.5F);
            return;
        }
        fold(getTarget(), FOLD_RADIUS, FOLD_WARNING);
    }

    /** A spell from its own book at its target. */
    private void castFromBook(ServerLevel level) {
        spellTimer = SPELL_GAP + getRandom().nextInt(20);
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || inhale >= 0 || !hasLineOfSight(target)) {
            return;
        }
        PlayerMagicState state = magic();
        if (state.mana() < state.maxMana() / 2) {
            state.refillMana();
        }
        MagicSkillDefinition skill = MagicMobCastingService.chooseSkill(this, state, target, 0);
        if (skill != null && MagicMobCastingService.cast(this, state, skill, target, 0)) {
            entityData.set(CASTING, true);
        }
    }

    /** The magic it casts from: its book unlocked, a deep pool; rebuilt, never saved. */
    private PlayerMagicState magic() {
        if (magic == null) {
            magic = new PlayerMagicState();
            magic.setClassPoolBonuses(600, 0);
            for (ResourceLocation id : GolemSpells.book(BOOK, 5, getUUID().getLeastSignificantBits())) {
                magic.unlock(id);
            }
            magic.refillMana();
        }
        return magic;
    }

    private void announce(ServerLevel level, Component line) {
        for (ServerPlayer player : players(level)) {
            player.displayClientMessage(line, true);
        }
    }

    // ---- the bar, the hurt and the end ----

    private void tickBar() {
        if (bar == null) {
            bar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_6);
            bar.setPlayBossMusic(true);
        }
        bar.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0.0F, 1.0F));
        if (tickCount % 10 == 0 && level() instanceof ServerLevel level) {
            List<ServerPlayer> inside = players(level);
            for (ServerPlayer player : List.copyOf(bar.getPlayers())) {
                if (!inside.contains(player)) {
                    bar.removePlayer(player);
                }
            }
            inside.forEach(bar::addPlayer);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (globe == null || !globe.formed() || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_DROWNING)
                || source.is(DamageTypeTags.IS_FIRE) || source.getEntity() == this) {
            return false;
        }
        Entity cause = source.getEntity();
        if (cause != null && cause.getTags().contains(LacunaGlobeEntity.WHOLE_TAG)) {
            // What it pulled through a rift does not turn on it.
            return false;
        }
        return super.hurtServer(level, source, amount);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (globe != null && level() instanceof ServerLevel level) {
            LacunaRewards.grant(level, this, players(level));
            globe.shatter();
        }
        if (bar != null) {
            bar.removeAllPlayers();
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (bar != null) {
            bar.removeAllPlayers();
        }
        super.remove(reason);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {}

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    /** Whether it is still drifting, before it has locked onto anyone and raised its arena. */
    public boolean seeking() {
        return globe == null;
    }
}
