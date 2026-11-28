package com.efkrdnz.magical.magic.physics;

import com.efkrdnz.magical.entity.SpaceSubspaceEntity;
import com.efkrdnz.magical.entity.fx.SpellEffectEntity;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.entity.sound.SoundNoteEntity;
import com.efkrdnz.magical.magic.CounterableSkillThreat;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.SkillPerks;
import com.efkrdnz.magical.magic.SpaceRuleCategory;
import com.efkrdnz.magical.magic.SpaceRuleOperation;
import com.efkrdnz.magical.magic.SpaceTargetGroup;
import com.efkrdnz.magical.magic.primordial.PrimordialService;
import com.efkrdnz.magical.magic.service.InterceptableSpell;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Where the Space laws meet magic in the world: which natures a skill or a spell body has, which laws
 * reach it where it stands, and what {@link MagicPhysics} says they do to it. Every caller asks
 * {@link SpaceDomains#any} first, so a level with no subspace pays one map lookup.
 *
 * <p>Whose law reaches whose magic is the law's target ({@link MagicPhysics#touchesSpell}): written for
 * Everything-except-user, a vacuum leaves its writer's fire burning and puts out everybody else's;
 * written for Everything or Projectiles, it puts out the writer's too.
 */
public final class SpaceMagic {
    /** How long a stopped spell hangs in the air before it gives up. */
    public static final int HOLD_LIMIT = 40;
    /** What is left of a sound a vacuum will not carry: a whisper, so the game never seems broken. */
    private static final float MUTED = 0.04F;
    /** How far ahead of a refused caster's eyes the puff of a spell that never left the hand shows. */
    private static final double OWN_PUFF_REACH = 2.2D;

    private SpaceMagic() {}

    // ------------------------------------------------------------------ natures

    public static int natures(ResourceLocation skillId, String perk) {
        MagicSkillDefinition skill = skillId == null ? null : MagicContent.get(skillId);
        return skill == null ? 0 : SpellNatures.of(skill.id().getPath(), skill.school(), perk == null ? "" : perk);
    }

    /** The natures of something flying or standing in the world, or 0 if it is no spell. */
    public static int naturesOf(Entity body) {
        if (body instanceof com.efkrdnz.magical.entity.beast.BeastSpell spell) {
            return spell.beastNatures();
        }
        if (body instanceof PrimordialEntity cast) {
            return natures(cast.skillId(), cast.perk());
        }
        if (body instanceof SpellEffectEntity fx) {
            ResourceLocation id = fx.level().isClientSide() ? MagicContent.skillIdByIndex(fx.skillIndex()) : fx.skillId();
            return natures(id, "");
        }
        if (body instanceof SoundNoteEntity) {
            return SpellNature.SOUND.bit();
        }
        if (body instanceof CounterableSkillThreat threat) {
            return natures(threat.counterSkillId(), "");
        }
        if (body instanceof Fireball) {
            return SpellNature.mask(SpellNature.COMBUSTION, SpellNature.HEAT);
        }
        if (body instanceof Projectile || body instanceof InterceptableSpell) {
            return SpellNature.KINETIC.bit();
        }
        return 0;
    }

    /** Who threw it. On the client only what is synced: a note's player is unknown there. */
    public static Entity ownerOf(Entity body) {
        if (body instanceof SpellEffectEntity fx) {
            return fx.owner();
        }
        if (body instanceof SoundNoteEntity note) {
            return note.ownerUuid() != null && body.level() instanceof ServerLevel level
                    ? level.getServer().getPlayerList().getPlayer(note.ownerUuid()) : null;
        }
        if (body instanceof CounterableSkillThreat threat) {
            return threat.counterOwner();
        }
        if (body instanceof InterceptableSpell spell) {
            return spell.spellOwner();
        }
        if (body instanceof Projectile projectile) {
            return projectile.getOwner();
        }
        return null;
    }

    private static Vec3 centre(Entity body) {
        return body.position().add(0.0D, body.getBbHeight() * 0.5D, 0.0D);
    }

    // ------------------------------------------------------------------ verdicts

    /** The laws reaching a spell at {@code at} thrown by {@code owner}. */
    private static List<SpaceRuleOperation> lawsOnSpell(Level level, Vec3 at, Entity owner) {
        List<SpaceRuleOperation> laws = new ArrayList<>(2);
        for (SpaceSubspaceEntity domain : SpaceDomains.in(level)) {
            if (!domain.containsPoint(at)) {
                continue;
            }
            boolean own = domain.ownedBy(owner);
            for (SpaceRuleCategory category : SpaceRuleCategory.values()) {
                SpaceRuleOperation law = domain.law(category);
                if (law != null && MagicPhysics.touchesSpell(domain.lawTarget(category), own)) {
                    laws.add(law);
                }
            }
        }
        return laws;
    }

    /** The laws reaching a spell of {@code owner}'s that lands on {@code target}. */
    private static List<SpaceRuleOperation> lawsOnHit(LivingEntity target, Entity owner) {
        List<SpaceRuleOperation> laws = new ArrayList<>(2);
        Vec3 at = centre(target);
        boolean player = target instanceof Player;
        for (SpaceSubspaceEntity domain : SpaceDomains.in(target.level())) {
            if (!domain.containsPoint(at)) {
                continue;
            }
            boolean own = domain.ownedBy(owner);
            for (SpaceRuleCategory category : SpaceRuleCategory.values()) {
                SpaceRuleOperation law = domain.law(category);
                if (law != null && MagicPhysics.touchesHit(domain.lawTarget(category), own, player)) {
                    laws.add(law);
                }
            }
        }
        return laws;
    }

    /** What the laws where a spell body stands do to it. */
    public static MagicPhysics.Verdict onSpell(Entity body) {
        if (!SpaceDomains.any(body.level())) {
            return MagicPhysics.Verdict.UNTOUCHED;
        }
        int natures = naturesOf(body);
        if (natures == 0) {
            return MagicPhysics.Verdict.UNTOUCHED;
        }
        return MagicPhysics.judge(natures, lawsOnSpell(body.level(), centre(body), ownerOf(body)));
    }

    /**
     * How much of a spell's effect on {@code target} survives the laws round the target: 1 untouched,
     * 0 nothing. For skills whose effect is not damage through the funnel - a sun's heat, a storm's
     * pull, a song's blessing.
     */
    public static double onBody(LivingEntity target, Entity spellOwner, int natures) {
        if (natures == 0 || !SpaceDomains.any(target.level())) {
            return 1.0D;
        }
        return MagicPhysics.judge(natures, lawsOnHit(target, spellOwner)).damage();
    }

    /**
     * The share of a magic hit that lands, read in {@code MagicDamageService.hurt}. The spell is the
     * one named by the hit, or, for a Primordial cast, the cast itself (its perk can change what it
     * is). A sealed boundary stops every non-mythic hit that crosses it in either direction.
     */
    public static float damageFactor(LivingEntity target, DamageSource source, ResourceLocation skillId) {
        if (!SpaceDomains.any(target.level())) {
            return 1.0F;
        }
        Entity direct = source.getDirectEntity();
        int natures = direct instanceof PrimordialEntity cast ? naturesOf(cast)
                : skillId != null ? natures(skillId, "") : direct != null ? naturesOf(direct) : 0;
        if (natures == 0 && source.is(com.efkrdnz.magical.entity.beast.BeastDamageTypes.BEAST_LIGHTNING)) {
            natures = com.efkrdnz.magical.entity.beast.BeastDamageTypes.LIGHTNING_NATURES;
        }
        if (natures == 0 && source.is(com.efkrdnz.magical.entity.beast.BeastDamageTypes.BEAST_FIRE)) {
            natures = com.efkrdnz.magical.entity.beast.BeastDamageTypes.FIRE_NATURES;
        }
        if (natures == 0 && source.is(com.efkrdnz.magical.entity.beast.BeastDamageTypes.BEAST_FROST)) {
            natures = com.efkrdnz.magical.entity.beast.BeastDamageTypes.FROST_NATURES;
        }
        if (natures == 0 || SpellNature.MYTHIC.in(natures)) {
            return 1.0F;
        }
        Entity owner = source.getEntity();
        if (crossesSeal(target, source, owner)) {
            return 0.0F;
        }
        return (float) MagicPhysics.judge(natures, lawsOnHit(target, owner)).damage();
    }

    private static boolean crossesSeal(LivingEntity target, DamageSource source, Entity owner) {
        Vec3 from = source.getDirectEntity() != null ? centre(source.getDirectEntity())
                : owner != null ? centre(owner) : source.getSourcePosition();
        if (from == null) {
            return false;
        }
        Vec3 at = centre(target);
        boolean player = target instanceof Player;
        for (SpaceSubspaceEntity domain : SpaceDomains.in(target.level())) {
            if (domain.law(SpaceRuleCategory.BOUNDARY) == SpaceRuleOperation.SEAL_BOUNDARY
                    && MagicPhysics.touchesHit(domain.lawTarget(SpaceRuleCategory.BOUNDARY), domain.ownedBy(owner), player)
                    && domain.containsPoint(from) != domain.containsPoint(at)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Refuses a cast the laws round the caster would put out the moment it left the hand, before a
     * point of mana is spent: fire in a vacuum, a horn with no air to carry it. Says so, and shows it.
     */
    public static boolean refusesCast(ServerPlayer caster, PlayerMagicState state, MagicSkillDefinition skill) {
        if (!SpaceDomains.any(caster.level())) {
            return false;
        }
        String perk = SkillPerks.variant(state.perkFor(skill.id()));
        int natures = SpellNatures.of(skill.id().getPath(), skill.school(), perk == null ? "" : perk);
        MagicPhysics.Verdict verdict = MagicPhysics.judge(natures, lawsOnSpell(caster.level(), caster.getEyePosition(), caster));
        if (!verdict.fizzle()) {
            return false;
        }
        // Out at arm's length and under the line of sight: a puff at the hand is a wall of smoke on the lens.
        Vec3 hand = caster.getEyePosition().add(caster.getLookAngle().scale(OWN_PUFF_REACH)).add(0.0D, -0.45D, 0.0D);
        caster.serverLevel().sendParticles(ParticleTypes.WHITE_SMOKE, hand.x, hand.y, hand.z, 5, 0.12D, 0.08D, 0.12D, 0.01D);
        hiss(caster.serverLevel(), hand, natures);
        caster.displayClientMessage(Component.translatable(refusalKey(natures)), true);
        return true;
    }

    /** Which law put it out, as the player would say it. */
    static String refusalKey(int natures) {
        if (SpellNature.COMBUSTION.in(natures)) {
            return "message.magical.space.fizzle.smothered";
        }
        if (SpellNature.SOUND.in(natures)) {
            return "message.magical.space.fizzle.silent";
        }
        return "message.magical.space.fizzle.still";
    }

    /** A spell body put out where it stands: a puff, a hiss, gone. */
    public static void fizzle(ServerLevel level, Entity body) {
        puff(level, centre(body), naturesOf(body));
        PrimordialService.quell(body);
    }

    private static void puff(ServerLevel level, Vec3 at, int natures) {
        level.sendParticles(ParticleTypes.WHITE_SMOKE, at.x, at.y, at.z, 8, 0.2D, 0.2D, 0.2D, 0.02D);
        level.sendParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, 4, 0.15D, 0.15D, 0.15D, 0.01D);
        hiss(level, at, natures);
    }

    private static void hiss(ServerLevel level, Vec3 at, int natures) {
        boolean fire = SpellNature.COMBUSTION.in(natures) || SpellNature.HEAT.in(natures);
        level.playSound(null, at.x, at.y, at.z, fire ? SoundEvents.FIRE_EXTINGUISH : SoundEvents.CANDLE_EXTINGUISH,
                SoundSource.PLAYERS, 0.8F, fire ? 1.4F : 0.8F);
    }

    // ------------------------------------------------------------------ bodies

    /**
     * Whether a body's own fire is put out where it stands: a law that smothers combustion, written
     * for a group the body is in. The writer of an Everything-except-user vacuum can still burn in it.
     */
    public static boolean smothered(Entity body) {
        if (!SpaceDomains.any(body.level())) {
            return false;
        }
        Vec3 at = centre(body);
        boolean living = body instanceof LivingEntity;
        boolean player = body instanceof Player;
        for (SpaceSubspaceEntity domain : SpaceDomains.in(body.level())) {
            if (!domain.containsPoint(at)) {
                continue;
            }
            for (SpaceRuleCategory category : SpaceRuleCategory.values()) {
                SpaceRuleOperation law = domain.law(category);
                if (law != null && MagicPhysics.smothers(law)
                        && MagicPhysics.touchesBody(domain.lawTarget(category), domain.ownedBy(body), living, player)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * How loud a sound from {@code at} still is to {@code listener}: muffled when the listener stands in
     * thinned or emptied air that reaches them, or when the sound starts in air emptied for everyone
     * but its writer and the listener is outside it. Client-side, for {@code PlaySoundEvent}.
     */
    public static float carried(Player listener, Vec3 at) {
        Level level = listener.level();
        if (!SpaceDomains.any(level)) {
            return 1.0F;
        }
        Vec3 ear = listener.getEyePosition();
        float volume = 1.0F;
        for (SpaceSubspaceEntity domain : SpaceDomains.in(level)) {
            SpaceRuleOperation air = domain.law(SpaceRuleCategory.AIR_RESISTANCE);
            if (air == null) {
                continue;
            }
            SpaceTargetGroup group = domain.lawTarget(SpaceRuleCategory.AIR_RESISTANCE);
            boolean hears = domain.containsPoint(ear)
                    && MagicPhysics.touchesBody(group, domain.ownedBy(listener), true, true);
            boolean source = domain.containsPoint(at) && !domain.containsPoint(ear)
                    && (group == SpaceTargetGroup.EVERYTHING || group == SpaceTargetGroup.EVERYTHING_EXCEPT_USER);
            if (!hears && !source) {
                continue;
            }
            double f = MagicPhysics.factor(air, SpellNature.SOUND);
            volume *= f == MagicPhysics.SNUFF ? MUTED : (float) Math.min(1.0D, f);
        }
        return volume;
    }
}
