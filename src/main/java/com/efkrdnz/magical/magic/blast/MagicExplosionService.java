package com.efkrdnz.magical.magic.blast;

import com.efkrdnz.magical.entity.blast.MagicExplosionEntity;
import com.efkrdnz.magical.magic.MagicAttribute;
import com.efkrdnz.magical.magic.MagicDamageService;
import com.efkrdnz.magical.magic.apex.ApexQuake;
import com.efkrdnz.magical.magic.blast.BlastNature.Affliction;
import com.efkrdnz.magical.magic.blast.BlastSignature.Kind;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.mind.ManifestGuard;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.service.ConjuredTerrainService;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.registry.MagicalEntities;
import java.util.Iterator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Magical explosions: {@link #explode} sets one off, and the entity it spawns calls {@link #tick}
 * every server tick to play its sequence ({@link BlastSignature}). The four axes of a
 * {@link BlastSpec} are read where they belong and nowhere else - power and radius by the bodies,
 * destruction by the crater, the visual size only by the shake and the sound - so a blast can be any
 * mix of them.
 *
 * <p>Damage is a front, not an instant: the bodies inside the radius are gathered once at the bang
 * and each is struck the tick the front reaches it, so a big blast is a wave that can be watched
 * coming and its cost is spread over the run. The ground goes the way a vanilla explosion's does,
 * with the mod's rules on top: a cell a conjuring or a manifested lie holds is never touched, a blast
 * a player owns asks the break event first, a mob's asks {@code mobGriefing}, the tower's guard
 * refuses every write inside it, and every crater shares {@link BlastBudget}.
 */
public final class MagicExplosionService {
    public static final ResourceKey<DamageType> MAGIC_EXPLOSION = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath("magical", "magic_explosion"));
    /** No douse looks further than this for fire to put out. */
    private static final int DOUSE_REACH = 10;
    /** How far past its radius an implosion's charge, an afterwind or a collapse reaches. */
    private static final double PULL_REACH = 1.6D;
    /** Ticks between the bites of a lingering cloud. */
    private static final int BITE_EVERY = 10;
    /** Fires a burning blast leaves on the ground at most. */
    private static final int MOST_FIRES = 40;
    /** The lesser blasts of a Cascade come this many ticks apart. */
    private static final int CASCADE_GAP = 3;

    private MagicExplosionService() {}

    /** Sets off a blast at {@code centre}. {@code owner} is spared with their allies, and is who the damage is credited to. */
    public static MagicExplosionEntity explode(ServerLevel level, Vec3 centre, BlastSpec spec, @Nullable Entity owner) {
        return explode(level, centre, spec, owner, 0);
    }

    static MagicExplosionEntity explode(ServerLevel level, Vec3 centre, BlastSpec spec, @Nullable Entity owner, int generation) {
        MagicExplosionEntity blast = new MagicExplosionEntity(MagicalEntities.MAGIC_EXPLOSION.get(), level);
        blast.setPos(centre);
        blast.setup(spec, owner, level.random.nextInt());
        blast.generation(generation);
        level.addFreshEntity(blast);
        return blast;
    }

    // ---- the sequence ----

    /** One server tick of a blast at {@code age} ticks after its bang (negative while it charges). */
    public static void tick(ServerLevel level, MagicExplosionEntity blast, int age) {
        BlastTimeline t = blast.timeline();
        if (age < 0) {
            charging(level, blast, age);
            return;
        }
        if (age == 0) {
            bang(level, blast);
        }
        front(level, blast, age);
        BlastSignature signature = t.signature();
        if (t.afterwind(age) > 0.0F && age % 2 == 0) {
            draw(level, blast, t.afterwind(age) * 0.06D, true);
        }
        if (signature.kind() == Kind.INFERNO && age == Math.round(t.shockTicks()) && blast.spec().destruction() > 0.0F
                && mayDig(level, blast.owner())) {
            burnTheGround(level, blast);
        }
        if (t.collapses()) {
            collapse(level, blast, age);
        }
        if (t.lingering(age) && (age - Math.round(t.shockTicks())) % BITE_EVERY == 0) {
            bite(level, blast);
        }
        if (signature.cluster() > 0 && blast.generation() == 0 && age > 0 && age % CASCADE_GAP == 0
                && age / CASCADE_GAP <= signature.cluster()) {
            cascade(level, blast, age / CASCADE_GAP);
        }
        BlastCrater.Field crater = blast.crater();
        if (crater != null && !crater.done()) {
            dig(level, blast, crater);
        }
    }

    private static void charging(ServerLevel level, MagicExplosionEntity blast, int age) {
        BlastSpec spec = blast.spec();
        if (age == -blast.timeline().chargeTicks()) {
            float volume = 1.5F + blast.timeline().tempo();
            level.playSound(null, blast.getX(), blast.getY(), blast.getZ(), SoundEvents.PORTAL_TRIGGER, SoundSource.HOSTILE, volume, 1.6F);
        }
        if (!BlastNature.of(spec.attribute()).implodes()) {
            return;
        }
        float charge = blast.timeline().charge(age);
        pull(level, blast, (0.05D + 0.16D * charge), 0.0D);
    }

    /** The bang: sound, shake, the bodies the front will meet, the crater, and what the attribute does at once. */
    private static void bang(ServerLevel level, MagicExplosionEntity blast) {
        BlastSpec spec = blast.spec();
        BlastNature nature = BlastNature.of(spec.attribute());
        BlastTimeline timeline = blast.timeline();
        Vec3 centre = blast.position();
        Entity owner = blast.owner();
        sound(level, centre, spec, timeline);
        ApexQuake.shake(level, centre, 0.25D + 0.2D * timeline.tempo(), spec.visualSize() * 5.0D + 10.0D, Math.round(6 + 5 * timeline.tempo()));
        blast.waiting().addAll(SkillTargets.hostilesWithin(level, owner, centre, spec.radius()));
        if (nature.douses()) {
            douse(level, centre, spec.radius());
        }
        // A collapse takes its ground at the snap, as a sphere; everything else digs now.
        if (!timeline.collapses() && spec.destruction() > 0.0F && mayDig(level, owner)) {
            blast.crater(BlastCrater.field(centre.x, centre.y, centre.z, spec.effectiveDestruction(), blast.seed(), false));
        }
    }

    /** Strikes every gathered body the front has reached by this tick. */
    private static void front(ServerLevel level, MagicExplosionEntity blast, int age) {
        List<LivingEntity> waiting = blast.waiting();
        if (waiting.isEmpty()) {
            return;
        }
        BlastSpec spec = blast.spec();
        BlastTimeline t = blast.timeline();
        float reached = t.frontRadius(age + 1.0F, spec.radius());
        boolean last = t.frontDone(age + 1.0F);
        Vec3 centre = blast.position();
        DamageSource source = source(level, blast, blast.owner());
        float dealt = 0.0F;
        for (Iterator<LivingEntity> it = waiting.iterator(); it.hasNext();) {
            LivingEntity body = it.next();
            if (!body.isAlive() || body.isRemoved() || body.level() != level) {
                it.remove();
                continue;
            }
            double distance = body.getBoundingBox().getCenter().distanceTo(centre);
            if (distance > reached && !last) {
                continue;
            }
            it.remove();
            if (distance < spec.radius()) {
                dealt += strike(level, blast, body, distance, source);
            }
        }
        BlastNature nature = BlastNature.of(spec.attribute());
        if (nature.drains() > 0.0F && dealt > 0.0F && blast.owner() instanceof LivingEntity living && living.isAlive()) {
            living.heal(dealt * nature.drains());
        }
    }

    /** The front meets one body: harm, throw, and what the attribute leaves on it. Returns the health taken. */
    private static float strike(ServerLevel level, MagicExplosionEntity blast, LivingEntity body, double distance, DamageSource source) {
        BlastSpec spec = blast.spec();
        BlastNature nature = BlastNature.of(spec.attribute());
        BlastSignature signature = blast.timeline().signature();
        Vec3 centre = blast.position();
        float seen = ServerExplosion.getSeenPercent(centre, body);
        if (signature.lineOfSight() && seen <= 0.0F) {
            return 0.0F;
        }
        float damage = BlastFalloff.damage(spec.power(), distance, spec.radius(), seen, signature.lineOfSight()) * signature.frontShare();
        boolean undead = body.getType().is(EntityTypeTags.UNDEAD);
        if (undead) {
            damage *= nature.undeadBonus();
        }
        float before = body.getHealth();
        if (damage > 0.0F) {
            MagicDamageService.hurt(body, source, damage);
        }
        float taken = Math.max(0.0F, before - body.getHealth());
        throwBody(body, centre, distance, spec, nature, signature, seen, blast.seed());
        afflict(body, nature, distance, spec.radius());
        if (signature.kind() == Kind.RADIANCE && undead && body.isAlive()) {
            body.igniteForSeconds(5.0F);
        }
        if (signature.souls()) {
            Vec3 at = body.getBoundingBox().getCenter();
            level.sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z, 4, 0.2D, 0.4D, 0.2D, 0.04D);
            level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y + 0.5D, at.z, 2, 0.1D, 0.2D, 0.1D, 0.02D);
        }
        if (signature.kind() == Kind.BLADESTORM) {
            Vec3 at = body.getBoundingBox().getCenter();
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 10, 0.3D, 0.4D, 0.3D, 0.4D);
        }
        if (signature.displace() > 0.0F && body.isAlive()) {
            displace(level, body, centre, signature.displace() * (0.5F + BlastFalloff.reach(distance, spec.radius())), blast.seed());
        }
        return taken;
    }

    private static void throwBody(LivingEntity body, Vec3 centre, double distance, BlastSpec spec, BlastNature nature,
                                  BlastSignature signature, float seen, int seed) {
        float resistance = (float) body.getAttributeValue(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE);
        float speed = BlastFalloff.throwSpeed(nature.knockback(), distance, spec.radius(), signature.lineOfSight() ? 1.0F : seen, resistance);
        float lift = signature.knockUp() * BlastFalloff.reach(distance, spec.radius()) * (1.0F - Mth.clamp(resistance, 0.0F, 1.0F));
        if (speed <= 0.01F && lift <= 0.01F) {
            return;
        }
        Vec3 middle = body.getBoundingBox().getCenter();
        Vec3 out = distance < 0.3D ? new Vec3(0.0D, 1.0D, 0.0D) : middle.subtract(centre).scale(1.0D / distance);
        if (nature.scatters()) {
            // Chaos chooses its own way: a direction hashed from the body and the blast, never straight out.
            float a = BlastCrater.unit(seed, body.getId(), 7, 1) * Mth.TWO_PI;
            float tilt = BlastCrater.unit(seed, body.getId(), 3, 9) * 0.8F + 0.2F;
            out = new Vec3(Math.cos(a) * (1.0D - tilt), tilt, Math.sin(a) * (1.0D - tilt)).normalize();
        }
        Vec3 push = out.scale(speed).add(0.0D, 0.25D * speed + 0.1D + lift, 0.0D);
        KinesisService.impel(body, body.getDeltaMovement().add(push));
    }

    /** Spatial: the body is put somewhere else nearby, on ground it can stand on, or nowhere if there is none. */
    private static void displace(ServerLevel level, LivingEntity body, Vec3 centre, float blocks, int seed) {
        float a = BlastCrater.unit(seed, body.getId(), 31, 17) * Mth.TWO_PI;
        double x = body.getX() + Math.cos(a) * blocks;
        double z = body.getZ() + Math.sin(a) * blocks;
        Vec3 from = body.position();
        if (body.randomTeleport(x, body.getY() + 1.0D, z, true)) {
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, from.x, from.y + 1.0D, from.z, 16, 0.3D, 0.6D, 0.3D, 0.05D);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, body.getX(), body.getY() + 1.0D, body.getZ(), 16, 0.3D, 0.6D, 0.3D, 0.05D);
        }
    }

    private static void afflict(LivingEntity body, BlastNature nature, double distance, float radius) {
        if (!body.isAlive()) {
            return;
        }
        float near = BlastFalloff.reach(distance, radius);
        if (nature.ignites() > 0) {
            body.igniteForSeconds(nature.ignites() * (0.4F + 0.6F * near));
        }
        if (nature.douses()) {
            body.clearFire();
        }
        Holder<MobEffect> effect = switch (nature.affliction()) {
            case SLOW, STAGGER -> MobEffects.MOVEMENT_SLOWDOWN;
            case WEAKEN -> MobEffects.WEAKNESS;
            case WITHER -> MobEffects.WITHER;
            case GLOW -> MobEffects.GLOWING;
            case NAUSEA -> MobEffects.CONFUSION;
            case DARKNESS -> MobEffects.DARKNESS;
            case NONE -> null;
        };
        if (effect != null && nature.afflictTicks() > 0) {
            int amplifier = nature.affliction() == Affliction.STAGGER ? 3 : nature.affliction() == Affliction.WITHER || nature.affliction() == Affliction.SLOW ? 1 : 0;
            int ticks = Math.max(20, Math.round(nature.afflictTicks() * (0.5F + 0.5F * near)));
            body.addEffect(new MobEffectInstance(effect, ticks, amplifier));
        }
    }

    // ---- what comes after the front ----

    /**
     * Draws what is near toward the centre: an implosion's charge, Inferno's afterwind ({@code column}:
     * toward the rising column, mostly level and a little up) or a collapse. Every other tick at most.
     */
    private static void draw(ServerLevel level, MagicExplosionEntity blast, double strength, boolean column) {
        pull(level, blast, strength, column ? 0.35D : 0.0D);
    }

    private static void pull(ServerLevel level, MagicExplosionEntity blast, double strength, double swirl) {
        BlastSpec spec = blast.spec();
        Vec3 centre = blast.position();
        double reach = spec.radius() * PULL_REACH;
        for (LivingEntity body : SkillTargets.hostilesWithin(level, blast.owner(), centre, reach)) {
            Vec3 in = centre.subtract(body.getBoundingBox().getCenter());
            double distance = in.length();
            if (distance < 0.6D) {
                continue;
            }
            Vec3 dir = in.scale(1.0D / distance);
            Vec3 around = new Vec3(-dir.z, 0.0D, dir.x).scale(swirl);
            double force = strength * Math.min(1.0D, distance / 2.0D) * resistance(body);
            KinesisService.impel(body, body.getDeltaMovement().scale(0.7D).add(dir.add(around).scale(force)));
        }
    }

    /** Collapse: the cloud spirals in, drawing bodies and loose items with it, then snaps shut. */
    private static void collapse(ServerLevel level, MagicExplosionEntity blast, int age) {
        BlastTimeline t = blast.timeline();
        if (age == t.collapseStart()) {
            level.playSound(null, blast.getX(), blast.getY(), blast.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE,
                    2.0F + t.tempo(), 0.5F);
            level.playSound(null, blast.getX(), blast.getY(), blast.getZ(), SoundEvents.PORTAL_TRIGGER, SoundSource.HOSTILE,
                    2.0F + t.tempo(), 0.6F);
        }
        float k = t.collapse(age);
        if (k > 0.0F && k < 1.0F && age % 2 == 0) {
            double strength = 0.04D + 0.32D * k * k;
            pull(level, blast, strength, 0.45D);
            pullItems(level, blast, strength);
        }
        if (age == t.snapAge()) {
            snap(level, blast);
        }
    }

    private static void pullItems(ServerLevel level, MagicExplosionEntity blast, double strength) {
        Vec3 centre = blast.position();
        double reach = blast.spec().radius() * PULL_REACH;
        for (ItemEntity item : Bodies.of(level, ItemEntity.class, new AABB(centre, centre).inflate(reach))) {
            Vec3 in = centre.subtract(item.position());
            double distance = in.length();
            if (distance > 0.6D && distance < reach) {
                item.setDeltaMovement(item.getDeltaMovement().scale(0.7D).add(in.scale(strength / distance)));
                item.hurtMarked = true;
            }
        }
    }

    /** The collapse closes: everything it drew in is struck, and a sphere of ground goes with it. */
    private static void snap(ServerLevel level, MagicExplosionEntity blast) {
        BlastSpec spec = blast.spec();
        BlastTimeline t = blast.timeline();
        Vec3 centre = blast.position();
        Entity owner = blast.owner();
        DamageSource source = source(level, blast, owner);
        float share = t.signature().laterShare();
        for (LivingEntity body : SkillTargets.hostilesWithin(level, owner, centre, spec.radius())) {
            double distance = body.getBoundingBox().getCenter().distanceTo(centre);
            float damage = BlastFalloff.damage(spec.power() * share, distance, spec.radius(), 1.0F);
            if (damage > 0.0F) {
                MagicDamageService.hurt(body, source, damage);
            }
            afflict(body, BlastNature.of(spec.attribute()), distance, spec.radius());
        }
        level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 3.0F + t.tempo(), 0.5F);
        level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 2.0F + t.tempo(), 1.4F);
        ApexQuake.shake(level, centre, 0.35D + 0.2D * t.tempo(), spec.visualSize() * 5.0D + 10.0D, 10);
        if (spec.destruction() > 0.0F && mayDig(level, owner)) {
            blast.crater(BlastCrater.field(centre.x, centre.y, centre.z, spec.effectiveDestruction(), blast.seed(), true));
        }
    }

    /** A lingering cloud bites what stands in it: Blood feeds its owner, the Abyss blinds. */
    private static void bite(ServerLevel level, MagicExplosionEntity blast) {
        BlastSpec spec = blast.spec();
        BlastTimeline t = blast.timeline();
        int bites = Math.max(1, t.lingerLength() / BITE_EVERY);
        float each = spec.power() * t.signature().laterShare() / bites;
        double reach = Math.max(spec.radius() * 0.75D, 1.0D);
        Vec3 centre = blast.position();
        Entity owner = blast.owner();
        DamageSource source = source(level, blast, owner);
        BlastNature nature = BlastNature.of(spec.attribute());
        float dealt = 0.0F;
        for (LivingEntity body : SkillTargets.hostilesWithin(level, owner, centre, reach)) {
            double distance = body.getBoundingBox().getCenter().distanceTo(centre);
            float damage = BlastFalloff.damage(each, distance * 0.5D, (float) reach, 1.0F);
            float before = body.getHealth();
            if (damage > 0.0F) {
                MagicDamageService.hurt(body, source, damage);
            }
            dealt += Math.max(0.0F, before - body.getHealth());
            afflict(body, nature, distance, (float) reach);
        }
        if (nature.drains() > 0.0F && dealt > 0.0F && owner instanceof LivingEntity living && living.isAlive()) {
            living.heal(dealt * nature.drains());
        }
    }

    /** Chaos: lesser blasts of other attributes go off at random places inside the radius, one every few ticks. */
    private static void cascade(ServerLevel level, MagicExplosionEntity blast, int which) {
        BlastSpec spec = blast.spec();
        MagicAttribute[] pool = MagicAttribute.values();
        MagicAttribute attribute;
        int tries = 0;
        do {
            attribute = pool[(int) (BlastCrater.unit(blast.seed(), which, tries++, 41) * pool.length) % pool.length];
        } while (attribute == MagicAttribute.CHAOS && tries < 8);
        float a = BlastCrater.unit(blast.seed(), which, 43, 3) * Mth.TWO_PI;
        float out = spec.radius() * 0.7F * (float) Math.sqrt(BlastCrater.unit(blast.seed(), which, 47, 5));
        float up = spec.radius() * 0.3F * BlastCrater.unit(blast.seed(), which, 53, 7);
        Vec3 at = blast.position().add(Math.cos(a) * out, up, Math.sin(a) * out);
        float share = spec.attribute() == MagicAttribute.CHAOS ? BlastSignature.of(MagicAttribute.CHAOS).laterShare() : 0.4F;
        BlastSpec lesser = new BlastSpec(attribute, spec.power() * share * 2.0F / Math.max(1, BlastSignature.of(spec.attribute()).cluster()),
                spec.radius() * 0.45F, spec.destruction() * 0.4F, spec.visualSize() * 0.4F);
        explode(level, at, lesser, blast.owner(), blast.generation() + 1);
    }

    /** Inferno: the ground under the blast is left burning, a few dozen fires scattered over it. */
    private static void burnTheGround(ServerLevel level, MagicExplosionEntity blast) {
        BlastSpec spec = blast.spec();
        Vec3 centre = blast.position();
        int fires = Math.min(MOST_FIRES, Math.round(spec.radius() * 2.0F));
        double reach = spec.radius() * 0.9D;
        for (int i = 0; i < fires; i++) {
            float a = BlastCrater.unit(blast.seed(), i, 61, 9) * Mth.TWO_PI;
            double out = reach * Math.sqrt(BlastCrater.unit(blast.seed(), i, 67, 11));
            int x = Mth.floor(centre.x + Math.cos(a) * out);
            int z = Mth.floor(centre.z + Math.sin(a) * out);
            BlockPos column = new BlockPos(x, 0, z);
            if (!level.isLoaded(column)) {
                continue;
            }
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            if (Math.abs(top - centre.y) > spec.radius()) {
                continue;
            }
            light(level, new BlockPos(x, top, z));
        }
    }

    // ---- the ground ----

    private static void dig(ServerLevel level, MagicExplosionEntity blast, BlastCrater.Field field) {
        int looks = BlastBudget.looksAvailable();
        int takes = BlastBudget.takesAvailable();
        if (looks <= 0 || takes <= 0) {
            return;
        }
        BlastSpec spec = blast.spec();
        BlastNature nature = BlastNature.of(spec.attribute());
        Entity owner = blast.owner();
        ServerPlayer player = owner instanceof ServerPlayer p ? p : null;
        // What a collapse swallows is gone; anything else drops as a vanilla explosion's ground does.
        float dropChance = field.sphere() ? 0.0F : 1.0F / Math.max(1.0F, spec.effectiveDestruction());
        boolean fire = nature.ignites() > 0;
        int[] taken = new int[1];
        BlastCrater.Ground ground = (x, y, z) -> resistance(level, new BlockPos(x, y, z));
        BlastCrater.Sink sink = (x, y, z) -> {
            BlockPos pos = new BlockPos(x, y, z);
            if (!take(level, pos, player, owner, dropChance)) {
                return false;
            }
            taken[0]++;
            if (fire && level.random.nextInt(3) == 0) {
                light(level, pos);
            }
            return true;
        };
        // Small chunks against the clock: what a block costs to break is vanilla's to say, not ours.
        while (!field.done() && BlastBudget.timeLeft()) {
            int before = taken[0];
            int looked = field.advance(Math.min(looks, BlastBudget.looksAvailable()), Math.min(BlastBudget.CHUNK, BlastBudget.takesAvailable()), ground, sink);
            BlastBudget.spend(looked, taken[0] - before);
            if (BlastBudget.looksAvailable() <= 0 || BlastBudget.takesAvailable() <= 0) {
                break;
            }
        }
        blast.broke(taken[0]);
    }

    private static boolean take(ServerLevel level, BlockPos pos, @Nullable ServerPlayer player, @Nullable Entity owner, float dropChance) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || ConjuredTerrainService.isHeld(level, pos) || ManifestGuard.isHeld(level, pos)) {
            return false;
        }
        if (player != null && NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, player)).isCanceled()) {
            return false;
        }
        if (dropChance > 0.0F && level.random.nextFloat() < dropChance && BlastBudget.drop()) {
            BlockEntity entity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
            Block.dropResources(state, level, pos, entity, owner, ItemStack.EMPTY);
        }
        return level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }

    private static float resistance(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos) || level.isOutsideBuildHeight(pos)) {
            return Float.POSITIVE_INFINITY;
        }
        BlockState state = level.getBlockState(pos);
        if (state.isAir() && state.getFluidState().isEmpty()) {
            return -1.0F;
        }
        if (state.getDestroySpeed(level, pos) < 0.0F) {
            return Float.POSITIVE_INFINITY;
        }
        return Math.max(state.getBlock().getExplosionResistance(), state.getFluidState().getExplosionResistance());
    }

    private static boolean mayDig(ServerLevel level, @Nullable Entity owner) {
        if (owner instanceof Mob) {
            return level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
        }
        return true;
    }

    private static void light(ServerLevel level, BlockPos pos) {
        if (level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).isSolidRender()) {
            level.setBlock(pos, BaseFireBlock.getState(level, pos), Block.UPDATE_ALL);
        }
    }

    private static void douse(ServerLevel level, Vec3 centre, float radius) {
        int r = Math.min(DOUSE_REACH, Mth.ceil(radius));
        BlockPos middle = BlockPos.containing(centre);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-r, -r, -r), middle.offset(r, r, r))) {
            if (pos.distSqr(middle) <= r * r && level.isLoaded(pos) && level.getBlockState(pos).getBlock() instanceof BaseFireBlock) {
                level.removeBlock(pos, false);
            }
        }
    }

    // ---- helpers ----

    private static DamageSource source(ServerLevel level, MagicExplosionEntity blast, @Nullable Entity owner) {
        Holder<DamageType> type = level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(MAGIC_EXPLOSION);
        return new DamageSource(type, blast, owner, blast.position());
    }

    private static double resistance(LivingEntity body) {
        return 1.0D - Mth.clamp(body.getAttributeValue(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE), 0.0D, 1.0D);
    }

    private static void sound(ServerLevel level, Vec3 c, BlastSpec spec, BlastTimeline timeline) {
        float tempo = timeline.tempo();
        float volume = 3.0F + 2.0F * tempo;
        float pitch = Mth.clamp(1.15F - 0.22F * tempo, 0.45F, 1.3F) * (0.92F + 0.16F * level.random.nextFloat());
        level.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, volume, pitch);
        SoundEvent layer = switch (spec.attribute()) {
            case ARCANE -> SoundEvents.ILLUSIONER_CAST_SPELL;
            case FIRE -> SoundEvents.BLAZE_SHOOT;
            case WATER -> SoundEvents.GENERIC_SPLASH;
            case SPATIAL -> SoundEvents.ENDERMAN_TELEPORT;
            case SOUL -> SoundEvents.SOUL_ESCAPE.value();
            case DIVINE -> SoundEvents.BEACON_ACTIVATE;
            case DARK -> SoundEvents.WITHER_SHOOT;
            case BLOOD -> SoundEvents.WARDEN_HEARTBEAT;
            case CHAOS -> SoundEvents.GLASS_BREAK;
            case PRIMORDIAL -> SoundEvents.RAVAGER_ROAR;
            case ELDRITCH -> SoundEvents.ELDER_GUARDIAN_CURSE;
            case SWORD -> SoundEvents.ANVIL_LAND;
        };
        level.playSound(null, c.x, c.y, c.z, layer, SoundSource.HOSTILE, volume * 0.6F, pitch * 0.8F);
        if (tempo > 1.6F) {
            level.playSound(null, c.x, c.y, c.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, volume * 0.5F, 0.6F);
        }
    }
}
