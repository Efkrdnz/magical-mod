package com.efkrdnz.magical.boss.lacuna;

import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicMobCastingService;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.MagicAttribute;
import com.efkrdnz.magical.magic.blast.BlastSpec;
import com.efkrdnz.magical.magic.blast.MagicExplosionService;
import com.efkrdnz.magical.magic.visual.name.SkillNames;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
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
 * The Lacuna: a hole in the world that takes you into a globe a few dozen blocks across and enormous
 * inside. It raises its {@link LacunaGlobeEntity} where it is called and fights in it at half its size
 * - four times a shrunk player's height - drifting over the floor and coming down to it after each
 * breath. Its moves come from {@link LacunaPattern}: folds of space where a player stands, real
 * arrows through the wall that are ballista bolts at this size, real blocks that land as monoliths,
 * whole-sized creatures let in as kaiju, the {@link Breath} that shrinks or grows everyone, and in its
 * last third a player's own spell cast back at its true size. When it falls the globe cracks and
 * everyone grows back ({@link Ending}). Never saved: a fight that is interrupted is simply over.
 */
public final class LacunaEntity extends Monster {

    /** The Lacuna's own size in its globe. */
    public static final double SIZE = 0.5;
    public static final float MAX_HEALTH = 900.0F;
    /** A fold's reach in real blocks: eight blocks across to a shrunk eye, sixteen while it breathes in. */
    public static final float FOLD_RADIUS = 1.0F;
    public static final float FOLD_POWER = 9.0F;
    public static final int FOLD_WARNING = 36;
    /** The reach of a spell it could not cast back, which it folds instead. */
    public static final float UNSCALED_FOLD_RADIUS = 2.4F;
    public static final int VOLLEY_WARNING = 20;
    public static final int VOLLEY_ARROWS = 4;
    public static final int MOST_KAIJU = 2;
    public static final int MOST_MONOLITHS = 6;
    /** Ticks it stays down on the floor after a breath, where a blade can reach it. */
    public static final int DESCENT = 90;

    private static final BlockState[] MONOLITHS = {
            Blocks.OBSIDIAN.defaultBlockState(), Blocks.DEEPSLATE_BRICKS.defaultBlockState(),
            Blocks.AMETHYST_BLOCK.defaultBlockState(), Blocks.END_STONE_BRICKS.defaultBlockState(),
            Blocks.CRYING_OBSIDIAN.defaultBlockState(), Blocks.PURPUR_PILLAR.defaultBlockState()};

    private LacunaGlobeEntity globe;
    private ServerBossEvent bar;
    private int moveTimer = 60;
    private int moveIndex;
    private LacunaPattern.Phase phase = LacunaPattern.Phase.FIRST;
    private int breathAge = -1;
    private double breathTarget;
    private int descent;
    private double orbit;
    private final List<Pending> pending = new ArrayList<>();
    private final List<UUID> kaiju = new ArrayList<>();
    private final List<UUID> monoliths = new ArrayList<>();
    private PlayerMagicState magic;
    private int globeRadius = GlobeShape.DEFAULT;

    private record Pending(LacunaPattern.Move move, Vec3 at, UUID target, int[] left, float radius) {}

    public LacunaEntity(EntityType<? extends LacunaEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        xpReward = 500;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.ARMOR, 10.0D)
                .add(Attributes.FOLLOW_RANGE, 64.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.2D);
    }

    /** The radius of the globe it will raise, before it is called; a game test asks for a small one. */
    public void setGlobeRadius(int radius) {
        globeRadius = radius;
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
            call(level);
        }
        if (globe == null || globe.isRemoved()) {
            discard();
            return;
        }
        if (Math.abs(DiminutionService.factor(this) - SIZE) > 1.0E-4D) {
            DiminutionService.apply(this, SIZE);
        }
        tickBar();
        drift();
        if (!globe.formed()) {
            return;
        }
        tickBreath(level);
        tickPending(level);
        if (--moveTimer <= 0) {
            phase = LacunaPattern.Phase.of(getHealth() / getMaxHealth());
            perform(level, LacunaPattern.at(phase, moveIndex++));
            moveTimer = phase.gap();
        }
    }

    /** Raises its globe round where it was called, or takes up one standing there without a keeper. */
    private void call(ServerLevel level) {
        BlockPos ground = blockPosition();
        for (int down = 0; down < 16 && level.getBlockState(ground).isAir(); down++) {
            ground = ground.below();
        }
        globe = LacunaGlobeEntity.raise(level, ground, globeRadius, Diminution.GLOBE);
        globe.bind(this);
        setPos(globe.getX(), globe.getY(), globe.getZ());
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 3.0F, 0.6F);
    }

    // ---- the fight's shape ----

    private double floorTop() {
        return globe.getY() + globe.shape().floorOffset() + 0.5D;
    }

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
        List<ServerPlayer> players = players(level);
        return players.isEmpty() ? null : players.get(getRandom().nextInt(players.size()));
    }

    /** Hangs over the floor turning slowly round the middle, and comes down to it after a breath. */
    private void drift() {
        double r = globe.radius();
        Vec3 goal;
        if (descent > 0 && getTarget() != null && getTarget().isAlive()) {
            descent--;
            Vec3 at = getTarget().position();
            Vec3 off = at.subtract(globe.position()).multiply(1.0D, 0.0D, 1.0D);
            double reach = r * 0.45D;
            if (off.length() > reach) {
                off = off.normalize().scale(reach);
            }
            goal = new Vec3(globe.getX() + off.x, floorTop() + 0.05D, globe.getZ() + off.z);
        } else {
            orbit += 0.004D;
            double bob = Math.sin(tickCount * 0.05D) * 0.4D;
            goal = new Vec3(globe.getX() + Math.cos(orbit) * r * 0.3D, floorTop() + r * 0.25D + bob, globe.getZ() + Math.sin(orbit) * r * 0.3D);
        }
        Vec3 now = position();
        Vec3 next = now.add(goal.subtract(now).scale(0.035D));
        setPos(next.x, next.y, next.z);
        setDeltaMovement(Vec3.ZERO);
        if (getTarget() != null) {
            lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, getTarget().getEyePosition());
        }
    }

    private void perform(ServerLevel level, LacunaPattern.Move move) {
        ServerPlayer target = pick(level);
        if (target == null) {
            return;
        }
        setTarget(target);
        switch (move) {
            case FOLD -> fold(target);
            case VOLLEY -> pending.add(new Pending(move, wallPoint(0.3D), target.getUUID(), new int[] {VOLLEY_WARNING}, 0.0F));
            case MONOLITH -> monolith(level, target);
            case BREATHE_IN -> breathe(level, Breath.IN);
            case BREATHE_OUT -> breathe(level, Breath.OUT);
            case KAIJU -> kaiju(level, target);
            case UNSCALE -> unscale(level);
        }
    }

    /** Does a move at once, as the fight would: for captures and tests. */
    public void force(LacunaPattern.Move move) {
        if (level() instanceof ServerLevel level && globe != null && globe.formed()) {
            perform(level, move);
            moveTimer = Math.max(moveTimer, phase.gap());
        }
    }

    private void fold(LivingEntity target) {
        pending.add(new Pending(LacunaPattern.Move.FOLD, new Vec3(target.getX(), floorTop(), target.getZ()), target.getUUID(),
                new int[] {FOLD_WARNING}, FOLD_RADIUS));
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
                    if (left % 6 == 0) {
                        ring(level, p.at(), p.radius());
                    }
                    if (left <= 0) {
                        MagicExplosionService.explode(level, p.at().add(0.0D, 0.2D, 0.0D),
                                new BlastSpec(MagicAttribute.SPATIAL, FOLD_POWER, p.radius(), 0.0F, p.radius() * 1.2F), this);
                        it.remove();
                    }
                }
                case VOLLEY -> {
                    if (left % 3 == 0) {
                        level.sendParticles(ParticleTypes.REVERSE_PORTAL, p.at().x, p.at().y, p.at().z, 2, 0.15D, 0.15D, 0.15D, 0.01D);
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
        int points = 12;
        for (int i = 0; i < points; i++) {
            double a = i * Math.PI * 2.0D / points + tickCount * 0.05D;
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x + Math.cos(a) * radius, at.y + 0.05D, at.z + Math.sin(a) * radius,
                    1, 0.0D, 0.02D, 0.0D, 0.0D);
        }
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
        Vec3 d = to.subtract(from);
        // Aimed a little high, for the drop over the distance.
        arrow.shoot(d.x, d.y + d.horizontalDistance() * 0.06D, d.z, 1.8F, 1.5F);
        level.addFreshEntity(arrow);
        globe.intrude(arrow);
        level.playSound(null, from.x, from.y, from.z, SoundEvents.CROSSBOW_SHOOT, SoundSource.HOSTILE, 2.0F, 0.5F);
    }

    private void monolith(ServerLevel level, LivingEntity target) {
        monoliths.removeIf(id -> !(level.getEntity(id) instanceof LacunaMonolithEntity m) || !m.isAlive());
        if (monoliths.size() >= MOST_MONOLITHS) {
            fold(target);
            return;
        }
        Vec3 lead = target.getDeltaMovement().multiply(10.0D, 0.0D, 10.0D);
        Vec3 at = new Vec3(target.getX() + lead.x, floorTop() + globe.radius() * 0.75D, target.getZ() + lead.z);
        if (!globe.holds(new Vec3(at.x, floorTop() + 0.5D, at.z))) {
            at = new Vec3(target.getX(), at.y, target.getZ());
        }
        BlockState block = MONOLITHS[getRandom().nextInt(MONOLITHS.length)];
        LacunaMonolithEntity monolith = LacunaMonolithEntity.drop(level, at, block, this);
        monoliths.add(monolith.getUUID());
        globe.intrude(monolith);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y, at.z, 12, 0.4D, 0.4D, 0.4D, 0.05D);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 2.0F, 0.4F);
    }

    private void kaiju(ServerLevel level, LivingEntity target) {
        kaiju.removeIf(id -> !(level.getEntity(id) instanceof LivingEntity body) || !body.isAlive());
        if (kaiju.size() >= MOST_KAIJU) {
            fold(target);
            return;
        }
        Husk husk = EntityType.HUSK.create(level, EntitySpawnReason.MOB_SUMMONED);
        if (husk == null) {
            return;
        }
        Vec3 at = wallPoint(0.0D);
        husk.addTag(LacunaGlobeEntity.WHOLE_TAG);
        husk.setPos(at.x, floorTop(), at.z);
        husk.setPersistenceRequired();
        husk.setTarget(target);
        level.addFreshEntity(husk);
        kaiju.add(husk.getUUID());
        globe.intrude(husk);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, floorTop() + 1.0D, at.z, 16, 0.4D, 0.8D, 0.4D, 0.05D);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 3.0F, 0.5F);
        announce(level, Component.translatable("message.magical.lacuna.kaiju"));
    }

    private void breathe(ServerLevel level, double target) {
        if (breathAge >= 0) {
            fold(getTarget());
            return;
        }
        breathAge = 0;
        breathTarget = target;
        boolean in = target < Breath.REST;
        level.playSound(null, getX(), getY(), getZ(), in ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE,
                SoundSource.HOSTILE, 4.0F, in ? 0.5F : 0.6F);
        announce(level, Component.translatable(in ? "message.magical.lacuna.breathe_in" : "message.magical.lacuna.breathe_out"));
    }

    private void tickBreath(ServerLevel level) {
        if (breathAge < 0 || globe.ending()) {
            return;
        }
        globe.setFactor(Breath.factorAt(Breath.REST, breathTarget, ++breathAge));
        if (Breath.done(breathAge)) {
            breathAge = -1;
            globe.setFactor(Breath.REST);
            descent = DESCENT;
        }
    }

    /** Casts a player's own last spell back at them at its true size: eight times what they threw. */
    private void unscale(ServerLevel level) {
        for (ServerPlayer player : players(level)) {
            ResourceLocation id = LacunaSpells.lastCast(player.getUUID());
            if (id == null) {
                continue;
            }
            LacunaSpells.forget(player.getUUID());
            MagicSkillDefinition skill = MagicContent.get(id);
            PlayerMagicState state = magic();
            boolean cast = false;
            if (skill != null) {
                state.unlock(id);
                state.refillMana();
                cast = MagicMobCastingService.cast(this, state, skill, player, 0);
            }
            if (!cast) {
                // A spell it cannot throw back is folded into the ground under its caster, at its true reach.
                pending.add(new Pending(LacunaPattern.Move.FOLD, new Vec3(player.getX(), floorTop(), player.getZ()), player.getUUID(),
                        new int[] {FOLD_WARNING}, UNSCALED_FOLD_RADIUS));
            }
            announce(level, Component.translatable("message.magical.lacuna.unscale",
                    skill == null ? Component.literal(id.toString()) : SkillNames.chat(skill)));
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.HOSTILE, 3.0F, 0.5F);
            return;
        }
        fold(getTarget());
    }

    private PlayerMagicState magic() {
        if (magic == null) {
            magic = new PlayerMagicState();
            magic.setClassPoolBonuses(400, 0);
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
        return super.hurtServer(level, source, amount);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (globe != null) {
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
    protected void doPush(net.minecraft.world.entity.Entity entity) {}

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

}
