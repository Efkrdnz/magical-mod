package com.efkrdnz.magical.magic.golem;

import com.efkrdnz.magical.magic.MagicAttribute;
import com.efkrdnz.magical.magic.primordial.StormElement;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicFusionService;
import com.efkrdnz.magical.magic.MagicMobCastingService;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.cast.MobCastProfile;
import com.efkrdnz.magical.magic.cast.SkillCastRegistry;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

/**
 * The skills a golem knows: real skills of the mod, cast through {@link MagicMobCastingService} the
 * way the Ascendants cast theirs, so a Water golem throws Water's own spells and not a golem's idea of
 * them. A golem's book is chosen once, from its attributes, its rank and a seed (its UUID), and saved
 * with it.
 *
 * <p>Two kinds of page:
 * <ul>
 *   <li><b>Its attribute's own</b> ({@link #pool}): every skill of the attribute a mob may cast at
 *       all - a handler with a mob profile, not a sub-skill, an Authority, a fusion, a command-only
 *       skill, the Primordial layer or a Tier 5 catastrophe - no higher than the rank allows
 *       ({@link #highestTier}). The forbidden layers (Blood, Dark, Sword, Eldritch) count only from
 *       rank 3, the first golem big enough to have learned them.
 *   <li><b>Its combinations</b> ({@link #combos}), for a titan only: every fusion recipe in {@link
 *       MagicFusionService} whose two inputs are of two of its attributes yields its output, so a
 *       Fire and Dark titan casts Black Flames, a Fire and Water one Scalding Geyser, Divine and Water
 *       Dawnwell. A fusion with sub-skills brings them too (Black Flames' cast, imbue and brand),
 *       because the fusion is a family and the family is what was earned. The mod's fusion table is
 *       the one place that says which two magics make which third, so this keeps no second one.
 * </ul>
 */
public final class GolemSpells {
    /** The forbidden layers open to a golem of this rank and above. */
    public static final int LAYERS_FROM = 3;
    /** Skills of its own attributes a golem of a rank learns. */
    private static final int[] PER_ATTRIBUTE = {0, 1, 1, 2, 2, 3, 3, 4};

    private GolemSpells() {}

    /** The highest code tier a golem of this rank may cast: Tier 1 to rank 2, Tier 2 to rank 4, Tier 3 above. */
    public static int highestTier(int rank) {
        return rank <= 2 ? 0 : rank <= 4 ? 1 : 2;
    }

    /** How many of each attribute's own skills a golem of this rank learns. */
    public static int perAttribute(int rank) {
        return PER_ATTRIBUTE[Math.max(0, Math.min(PER_ATTRIBUTE.length - 1, rank))];
    }

    /** Every skill of this attribute a golem of this rank may learn, in registration order. */
    public static List<MagicSkillDefinition> pool(MagicAttribute attribute, int rank) {
        List<MagicSkillDefinition> out = new ArrayList<>();
        for (ResourceLocation id : MagicContent.orderedSkillIds()) {
            MagicSkillDefinition skill = MagicContent.get(id);
            if (skill == null || skill.attribute() != attribute || !castable(skill)) {
                continue;
            }
            if (MagicContent.isSubSkill(id) || MagicContent.CREATED_SKILLS.contains(id)) {
                continue;
            }
            boolean layer = skill.tier() < 0;
            if (layer ? rank < LAYERS_FROM : skill.tier() > highestTier(rank)) {
                continue;
            }
            out.add(skill);
        }
        return out;
    }

    /** A fusion a set of attributes reaches: its recipe and every skill it teaches. */
    public record Combo(String key, MagicAttribute first, MagicAttribute second, List<ResourceLocation> skills) {}

    /** The fusions whose two inputs are both of these attributes (two of them, or one and itself). */
    public static List<Combo> combos(Collection<MagicAttribute> attributes) {
        Set<MagicAttribute> have = attributes.isEmpty() ? EnumSet.noneOf(MagicAttribute.class) : EnumSet.copyOf(attributes);
        List<Combo> out = new ArrayList<>();
        for (MagicFusionService.FusionRecipe recipe : MagicFusionService.recipes()) {
            MagicSkillDefinition first = MagicContent.get(recipe.firstInputId());
            MagicSkillDefinition second = MagicContent.get(recipe.secondInputId());
            MagicSkillDefinition output = MagicContent.get(recipe.outputSkill());
            if (first == null || second == null || output == null || first.attribute() == second.attribute()) {
                continue;
            }
            if (!have.contains(first.attribute()) || !have.contains(second.attribute())) {
                continue;
            }
            List<ResourceLocation> skills = new ArrayList<>();
            if (castable(output)) {
                skills.add(output.id());
            }
            for (MagicSkillDefinition sub : SUB_SKILLS_OF.getOrDefault(output.id(), List.of())) {
                if (castable(sub)) {
                    skills.add(sub.id());
                }
            }
            if (!skills.isEmpty()) {
                out.add(new Combo(recipe.key(), first.attribute(), second.attribute(), List.copyOf(skills)));
            }
        }
        return out;
    }

    /** The fusions whose output is a family of skills. */
    private static final Map<ResourceLocation, List<MagicSkillDefinition>> SUB_SKILLS_OF =
            Map.of(MagicContent.BLACK_FLAMES.id(), MagicContent.blackFlamesSubSkills());

    /**
     * A golem's whole book: {@link #perAttribute} of each attribute's {@link #pool}, drawn by the
     * seed, then - for a titan - every {@link #combos combination} its attributes reach.
     */
    public static List<ResourceLocation> book(List<MagicAttribute> attributes, int rank, long seed) {
        Random random = new Random(seed);
        Set<ResourceLocation> out = new LinkedHashSet<>();
        int each = perAttribute(rank);
        for (MagicAttribute attribute : attributes) {
            List<MagicSkillDefinition> pool = new ArrayList<>(pool(attribute, rank));
            for (int i = 0; i < each && !pool.isEmpty(); i++) {
                out.add(pool.remove(random.nextInt(pool.size())).id());
            }
        }
        if (GolemRank.isTitan(rank)) {
            for (Combo combo : combos(attributes)) {
                out.addAll(combo.skills());
            }
        }
        return List.copyOf(out);
    }

    /**
     * Whether these attributes throw Black Flames: Fire and Dark, the two its fusion is made of.
     * Black Flames is a held skill no mob can cast through its handler, so a titan throws its cast -
     * the real projectile - with its own hand ({@code GolemEntity}).
     */
    public static boolean throwsBlackFlames(Collection<MagicAttribute> attributes) {
        return attributes.contains(MagicAttribute.FIRE) && attributes.contains(MagicAttribute.DARK);
    }

    /**
     * Primordial and Wind raise the Cyclone, the Wind storm: the ground torn up and the air that
     * carries it.
     */
    public static boolean raisesCyclone(Collection<MagicAttribute> attributes) {
        return attributes.contains(MagicAttribute.PRIMORDIAL) && attributes.contains(MagicAttribute.WIND);
    }

    /** How deep the third attribute makes the storm (1.5x, where a fed storm runs 1x to 2x). */
    public static final int STORM_STACKS = 2;

    /**
     * What a titan's storm is made of: its third attribute's element, or plain dust with only the
     * two that raise it. Chaos is {@code null}: a chaos storm will not keep one element, and its
     * titan changes it as it rages ({@link #chaosStorm}).
     */
    public static StormElement stormOf(java.util.List<MagicAttribute> attributes) {
        for (MagicAttribute attribute : attributes) {
            if (attribute != MagicAttribute.PRIMORDIAL && attribute != MagicAttribute.WIND) {
                return stormElement(attribute);
            }
        }
        return StormElement.DUST;
    }

    /** One attribute's storm, as the storm reads a spell of that attribute fed to it. */
    public static StormElement stormElement(MagicAttribute attribute) {
        return switch (attribute) {
            case ARCANE -> StormElement.ARCANE;
            case FIRE -> StormElement.EMBER;
            case WATER -> StormElement.TIDE;
            case SPATIAL -> StormElement.MAELSTROM;
            case SOUL, DIVINE -> StormElement.RADIANT;
            case DARK -> StormElement.BLIGHT;
            case BLOOD -> StormElement.CRIMSON;
            case CHAOS -> null;
            case PRIMORDIAL -> StormElement.STONE;
            case ELDRITCH -> StormElement.DEEP;
            case SWORD -> StormElement.STEEL;
            // A wind storm fed wind is only more of itself.
            case WIND -> StormElement.DUST;
        };
    }

    /** The element a chaos storm turns to on its {@code turn}th change: every one but dust, in a hashed order. */
    public static StormElement chaosStorm(long seed, int turn) {
        StormElement[] all = StormElement.values();
        long h = seed * 0x9E3779B97F4A7C15L + turn * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 31;
        int pick = 1 + (int) Math.floorMod(h, (long) (all.length - 1));
        return all[pick];
    }

    /** Whether any mob may cast it at all, at the deepest difficulty. */
    static boolean castable(MagicSkillDefinition skill) {
        ResourceLocation id = skill.id();
        if (skill.tier() == 4 || skill.tier() <= MagicContent.PRIMORDIAL_LAYER || MagicContent.isAuthoritySkill(id)
                || MagicContent.isCommandOnly(id) || MagicContent.isKinesis(id) || MagicMobCastingService.isNeverCastableByMobs(id)) {
            return false;
        }
        if (!SkillCastRegistry.has(id)) {
            return false;
        }
        MobCastProfile profile = SkillCastRegistry.get(id).mob();
        return profile != null && profile.usable();
    }
}
