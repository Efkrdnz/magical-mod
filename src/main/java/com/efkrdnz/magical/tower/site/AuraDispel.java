package com.efkrdnz.magical.tower.site;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.MagicBarrageFieldEntity;
import com.efkrdnz.magical.entity.SoulBondEntity;
import com.efkrdnz.magical.entity.soul.SoulGolemEntity;
import com.efkrdnz.magical.entity.apex.CatastropheEntity;
import com.efkrdnz.magical.entity.apex.CelestialMeridianEntity;
import com.efkrdnz.magical.entity.apex.CycloneEntity;
import com.efkrdnz.magical.entity.apex.EventHorizonEntity;
import com.efkrdnz.magical.entity.apex.FinalJudgementEntity;
import com.efkrdnz.magical.entity.apex.LastHourEntity;
import com.efkrdnz.magical.entity.apex.TenThousandYearsEntity;
import com.efkrdnz.magical.entity.domain.DomainEntity;
import com.efkrdnz.magical.entity.fx.PolymorphShellEntity;
import com.efkrdnz.magical.entity.fx.SpellEffectEntity;
import com.efkrdnz.magical.entity.sword.SwordArrayEntity;
import com.efkrdnz.magical.magic.Apex;
import com.efkrdnz.magical.magic.CounterableSkillThreat;
import com.efkrdnz.magical.magic.SoulAuthorityService;
import com.efkrdnz.magical.magic.apex.Cyclone;
import com.efkrdnz.magical.magic.mind.LiveScene;
import com.efkrdnz.magical.magic.mind.MindDamageTypes;
import com.efkrdnz.magical.magic.mind.MindService;
import com.efkrdnz.magical.magic.primordial.PrimordialService;
import com.efkrdnz.magical.magic.service.InterceptableSpell;
import com.efkrdnz.magical.magic.sword.SwordService;
import com.efkrdnz.magical.registry.MagicalAttachments;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Magic that touches the overworld tower's aura is undone on the spot. Every body of magic this mod
 * puts in the world - a projectile, a field, a construct, a summoned companion, a domain, a
 * catastrophe's controller - is dispelled the tick any part of it is within the shell. Rays that land
 * without a body are cut where they meet the shell ({@link TowerGuard#clip}), and anything that still
 * gets a magic hit through to a body inside - an area that overlaps the shell, a ray this file was
 * never told about - is refused at the damage itself.
 *
 * <p>A body of magic is any entity of the {@code magical} namespace except the few that are not
 * spells at all ({@link #SPARED}), plus anything a spell interface names. Only the server decides;
 * a dispelled body is removed and the client loses it with the removal.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class AuraDispel {
    /**
     * Entities of this mod that the aura leaves alone: the aura and the other set pieces, bosses and
     * practice targets (their spells are dispelled, not them), a dreamer's sleeping body, a wrenched
     * weapon, which is somebody's real item on its way home, a thrown shell, which is one too, and
     * the floor beasts.
     */
    static final Set<String> SPARED = Set.of(
            "tower_aura", "unstable_core", "rift_shard", "confluence",
            "training_dummy", "magic_opponent", "unwaking_god",
            "sleeper", "wrenched_item", "thrown_shell",
            // A floor beast is an animal, not a spell: its bolts and trails are dispelled, it is not.
            "thunderhorn_wolf", "ironclad_bear", "ashmane_lion", "rimeplume_owl");

    /** How often the Mind's scenes are looked over for one that reaches into the aura. */
    private static final int SCENE_SWEEP = 10;

    private static final Map<EntityType<?>, Boolean> MAGIC_TYPES = new ConcurrentHashMap<>();

    private AuraDispel() {}

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Pre event) {
        Entity body = event.getEntity();
        if (!(body.level() instanceof ServerLevel level) || !TowerGuard.hasAura(level) || body instanceof Player
                || !isMagic(body) || !touches(body)) {
            return;
        }
        dispel(level, body);
        event.setCanceled(true);
    }

    /** Whether an entity is a body of magic the aura undoes. */
    static boolean isMagic(Entity body) {
        if (body instanceof InterceptableSpell || body instanceof CounterableSkillThreat) {
            return true;
        }
        return MAGIC_TYPES.computeIfAbsent(body.getType(), AuraDispel::magicType);
    }

    private static boolean magicType(EntityType<?> type) {
        ResourceLocation id = EntityType.getKey(type);
        return MagicalMod.MODID.equals(id.getNamespace()) && !SPARED.contains(id.getPath());
    }

    /**
     * A domain or a catastrophe touches the shell with the whole of what it reaches - a domain its
     * sphere, a catastrophe the zone it acts on - so a storm or a verdict whose edge would fall on the
     * tower is undone, not only one standing in it; anything else touches with its box.
     */
    private static boolean touches(Entity body) {
        double reach = reach(body);
        if (reach > 0.0D) {
            AuraVolume aura = TowerGuard.auraAt(body.level(), body.position());
            return aura != null && aura.contains(body.getX(), body.getY(), body.getZ(), reach);
        }
        return TowerGuard.touchesAura(body);
    }

    private static double reach(Entity body) {
        return switch (body) {
            case DomainEntity domain -> domain.radius();
            case FinalJudgementEntity judgement -> judgement.radius();
            case EventHorizonEntity horizon -> horizon.radius();
            case CelestialMeridianEntity meridian -> meridian.radius();
            case TenThousandYearsEntity ages -> ages.radius();
            case LastHourEntity hour -> hour.radius();
            case CycloneEntity storm -> Cyclone.PULL_R * storm.zone();
            default -> 0.0D;
        };
    }

    /** Undoes one body of magic, through its own ending where it has one, with a puff where it stood. */
    static void dispel(ServerLevel level, Entity body) {
        Vec3 at = body.position().add(0.0D, body.getBbHeight() * 0.5D, 0.0D);
        level.sendParticles(ParticleTypes.WHITE_SMOKE, at.x, at.y, at.z, 10, 0.25D, 0.25D, 0.25D, 0.02D);
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 6, 0.3D, 0.3D, 0.3D, 0.04D);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 0.9F, 0.6F);
        switch (body) {
            case SwordArrayEntity array when array.owner() instanceof ServerPlayer player -> {
                if (SwordService.sheathe(player, player.getData(MagicalAttachments.MAGIC_STATE))) {
                    player.getData(MagicalAttachments.MAGIC_STATE).sync(player);
                } else {
                    array.discard();
                }
            }
            case DomainEntity domain -> domain.dissolve();
            case MagicBarrageFieldEntity field -> field.close(false);
            case SoulBondEntity bond -> {
                if (bond.ownerUuid() != null && level.getServer().getPlayerList().getPlayer(bond.ownerUuid()) instanceof ServerPlayer owner) {
                    SoulAuthorityService.breakBond(owner);
                }
                bond.discard();
            }
            case SoulGolemEntity golem -> golem.crumble();
            case PolymorphShellEntity shell -> shell.die(level.damageSources().magic());
            case CatastropheEntity catastrophe -> catastrophe.discard();
            case SpellEffectEntity spell -> PrimordialService.quell(spell);
            default -> body.discard();
        }
    }

    /**
     * An illusion is no body, so it is looked for: every half second, a Mind scene in the overworld any
     * of whose elements reaches into the aura is ended, which gives back everything it made real.
     */
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel level = event.getServer().overworld();
        if (level.getGameTime() % SCENE_SWEEP != 0L || !TowerGuard.hasAura(level) || !MindService.anyLive()) {
            return;
        }
        for (LiveScene scene : MindService.scenesIn(Level.OVERWORLD)) {
            if (reachesTheAura(level, scene)) {
                Vec3 at = Vec3.atCenterOf(scene.anchor());
                level.sendParticles(ParticleTypes.WHITE_SMOKE, at.x, at.y, at.z, 16, 0.6D, 0.6D, 0.6D, 0.02D);
                MindService.end(scene);
            }
        }
    }

    private static boolean reachesTheAura(ServerLevel level, LiveScene scene) {
        for (LiveScene.Element element : scene.elements()) {
            AABB box = element.box();
            if (box == null) {
                continue;
            }
            Vec3 centre = box.getCenter();
            AuraVolume aura = TowerGuard.auraAt(level, centre);
            double half = Math.max(box.getXsize(), Math.max(box.getYsize(), box.getZsize())) * 0.5D;
            if (aura != null && aura.contains(centre.x, centre.y, centre.z, half)) {
                return true;
            }
        }
        return false;
    }

    /**
     * No magic hit lands on a body touching the aura: the last word for whatever reached in without a
     * body of its own. Highest priority, so no ward, barrier or ledger is moved by a hit that never was.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide() || !isMagicHit(event.getSource()) || !TowerGuard.touchesAura(target)) {
            return;
        }
        event.setCanceled(true);
    }

    private static boolean isMagicHit(DamageSource source) {
        if (source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC) || source.is(MindDamageTypes.PHANTOM_HARM)
                || source.is(com.efkrdnz.magical.magic.skill.kinesis.soul.SoulWound.TYPE)) {
            return true;
        }
        if (Apex.skillOf(source) != null) {
            return true;
        }
        Entity direct = source.getDirectEntity();
        return direct != null && !(direct instanceof Player) && isMagic(direct);
    }
}
