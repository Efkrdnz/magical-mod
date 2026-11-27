package com.efkrdnz.magical.magic;

import com.efkrdnz.magical.entity.fx.SpellEffectEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;

/**
 * The apex rule, in one place: <em>the apex answers only to the apex</em>.
 *
 * <p>An apex offensive skill is not stopped by an ordinary defence, and an apex defence is not
 * opened by an ordinary attack. Ultimate Protection turns aside anything below the apex and
 * nothing at it; the counter window offers itself for an apex threat only to an apex answer.
 *
 * <p>The apex is a code tier, {@link #APEX_TIER}, and the codex shows code tier + 1. It lives here
 * rather than being written out at each site, because a rule spelled out in three places is a rule
 * that will eventually mean three different things.
 *
 * <p>A caster can stand above its spells: an {@link ApexCaster} adds its {@link
 * ApexCaster#castBoost() boost} to the tier of whatever it casts when either apex question is
 * asked - does it pierce, does it need an apex answer. The spell lends its identity and the caster
 * supplies the power, which is what the Unwaking boss's {@code powerTier()} already did.
 */
public final class Apex {

    /**
     * Lowest code tier that is the apex: shown as Tier 4, so the apex is Tier 4 and above -
     * Judgement, Sovereign Aegis, Gabriel and his commands. Before the tier shift it was code 4,
     * and everything the shift moved down from there stopped piercing wards with it.
     */
    public static final int APEX_TIER = 3;

    private Apex() {}

    /**
     * Whether a spell of {@code tier}, cast with {@code boost}, is at the apex. The Primordial layer
     * is apex by itself; any other negative tier is forbidden or Authority magic and is never boosted
     * into it: the apex is a rung of the positive ladder, and a stolen blood spell is not an apex
     * spell because a boss threw it.
     */
    public static boolean reaches(int tier, int boost) {
        return tier == MagicContent.PRIMORDIAL_LAYER || (tier >= 0 && tier + Math.max(0, boost) >= APEX_TIER);
    }

    public static boolean is(MagicSkillDefinition skill) {
        return is(skill, 0);
    }

    public static boolean is(ResourceLocation skillId) {
        return is(skillId, 0);
    }

    public static boolean is(MagicSkillDefinition skill, int boost) {
        return skill != null && reaches(skill.tier(), boost);
    }

    public static boolean is(ResourceLocation skillId, int boost) {
        return skillId != null && is(MagicContent.get(skillId), boost);
    }

    /** What {@code caster} adds to the tier of a spell it casts; zero for anything that is not an {@link ApexCaster}. */
    public static int boostOf(Entity caster) {
        return caster instanceof ApexCaster apex ? Math.max(0, apex.castBoost()) : 0;
    }

    /**
     * The skill whose damage is being applied right now, or null between applications.
     *
     * <p>Server thread only, written and restored around a single {@code target.hurt} call, which
     * is synchronous - every listener that reads it runs inside that call.
     */
    private static ResourceLocation attributed;

    /**
     * Names the skill responsible for the damage about to be dealt, and returns what was named
     * before so the caller can put it back.
     *
     * <p>This exists because a {@link DamageSource} cannot carry a skill id and the mod's damage
     * path throws the id away: {@code SkillTargets.hurt} builds {@code indirectMagic(owner, owner)},
     * so both the direct entity and the cause are the caster and nothing downstream can tell a
     * tier one bolt from an ultimate. Every ward and every counter that wants to ask "what tier hit
     * me" was therefore asking a question the damage could not answer.
     *
     * <p>Save-and-restore rather than set-and-clear because a spell's damage can set off another
     * spell's damage inside the same call.
     */
    public static ResourceLocation beginAttribution(ResourceLocation skillId) {
        ResourceLocation previous = attributed;
        attributed = skillId;
        return previous;
    }

    /** Puts back whatever {@link #beginAttribution} displaced. Always from a finally block. */
    public static void endAttribution(ResourceLocation previous) {
        attributed = previous;
    }

    /**
     * The skill behind a damage source, when there is one.
     *
     * <p>Three ways to know. The damage funnel names it outright while it is applying it, which
     * covers every skill that hurts through {@code SkillTargets}. Failing that, a spell that
     * arrives as its own entity carries its id - either a {@link SpellEffectEntity} or one of the
     * bespoke threat entities, which name theirs through {@link CounterableSkillThreat}. Both the
     * direct entity and the causing entity are checked, because a projectile is the direct entity
     * while its owner is the cause.
     */
    public static ResourceLocation skillOf(DamageSource source) {
        if (source == null) {
            return null;
        }
        if (attributed != null) {
            return attributed;
        }
        ResourceLocation direct = skillOf(source.getDirectEntity());
        return direct != null ? direct : skillOf(source.getEntity());
    }

    private static ResourceLocation skillOf(Entity entity) {
        if (entity instanceof SpellEffectEntity spell) {
            return spell.skillId();
        }
        if (entity instanceof CounterableSkillThreat threat) {
            return threat.counterSkillId();
        }
        return null;
    }

    /**
     * Whether this damage goes through a raised Ultimate Protection.
     *
     * <p>Before this existed the only thing that pierced was Judgement, identified by its entity
     * class. That made the ward absolute against everything else - a player holding it was immune
     * to every other spell in the game, which is not a defence with counterplay, it is an off
     * switch. Now anything at the apex gets through, which is what makes an apex offence worth
     * owning and an apex defence worth timing.
     *
     * <p>The boost is the causing entity's, and it needs an attributed skill to land on: an
     * Ascendant's melee names no skill, so it stays blockable whatever the boss is.
     */
    public static boolean piercesProtection(DamageSource source) {
        if (source instanceof com.efkrdnz.magical.boss.unwaking.UnwakingDamageSource encounter) return encounter.attack().powerTier() >= APEX_TIER;
        // An Apex floor beast's spells are its signature: they go through wards. Its bite does not.
        if (com.efkrdnz.magical.entity.beast.FloorBeasts.pierces(source)) return true;
        return is(skillOf(source), boostOf(source == null ? null : source.getEntity()));
    }
}
