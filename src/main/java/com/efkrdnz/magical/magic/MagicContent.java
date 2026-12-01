package com.efkrdnz.magical.magic;

import com.efkrdnz.magical.MagicalMod;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;

public final class MagicContent {
    /** Z, X, C, V. Sized here because the keybind array and the cooldown array both follow it. */
    public static final int LOADOUT_SIZE = 4;

    /**
     * Not a design limit: the codex list and the switcher rail both scroll, so a player may keep as
     * many loadouts as they like. This is only a guard against a client spamming New until the
     * player's save and every state sync balloon.
     */
    public static final int MAX_LOADOUTS = 100;

    /**
     * Ticks after a successful cast during which the loadout may not be switched.
     *
     * <p>Casting locks the switch, not the other way round: the chain worth stopping is fire
     * everything, switch, fire everything. Switching when you have not cast stays free.
     */
    public static final int LOADOUT_SWAP_LOCK_TICKS = 20;

    private static final Map<ResourceLocation, MagicSkillDefinition> SKILLS = new LinkedHashMap<>();
    private static final List<ResourceLocation> ORDERED_IDS = new ArrayList<>();

    public static final MagicSkillDefinition GABRIEL = registerGraded("gabriel", MagicSchool.LIGHT, MagicSkillType.BURST, 4, 4, 5, 640.0F, 0.0F, 3.4F, 116, 4200, 80, 0.0F, 0, 0xFFD700, MagicAttribute.DIVINE);
    public static final MagicSkillDefinition GABRIEL_ULTIMATE_PROTECTION = registerGraded("gabriel_ultimate_protection", MagicSchool.LIGHT, MagicSkillType.BARRIER, 4, 4, 5, 0.0F, 0.0F, 1.15F, 58, 320, 20, 0.0F, 0, 0xFFF8D6, MagicAttribute.DIVINE);
    public static final MagicSkillDefinition GABRIEL_JUDGEMENT = registerGraded("gabriel_judgement", MagicSchool.LIGHT, MagicSkillType.BURST, 4, 4, 5, 640.0F, 0.0F, 3.4F, 220, 6000, 300, 0.0F, 0, 0xFFD700, MagicAttribute.DIVINE);
    public static final MagicSkillDefinition GABRIEL_PERFECT_SEAL = registerGraded("gabriel_perfect_seal", MagicSchool.LIGHT, MagicSkillType.BARRIER, 4, 4, 5, 0.0F, 0.0F, 3.0F, 98, 1500, 20, 0.0F, 0, 0xFFE27A, MagicAttribute.DIVINE);
    public static final MagicSkillDefinition GABRIEL_HOLY_FIELD = registerGraded("gabriel_holy_field", MagicSchool.LIGHT, MagicSkillType.BURST, 4, 4, 5, 34.0F, 0.0F, 3.6F, 132, 2800, 170, 0.45F, 0, 0xFFF1A8, MagicAttribute.DIVINE);
    public static final MagicSkillDefinition SPACE_WALKER = registerGraded("space_walker", MagicSchool.SPATIAL, MagicSkillType.BURST, 3, 4, 5, 0.0F, 0.0F, 1.0F, 8, 30, 8, 0.0F, 0, 0x88DFFF, MagicAttribute.SPATIAL);
    public static final MagicSkillDefinition BLACK_FLAMES = register("black_flames", MagicSchool.DARK, MagicSkillType.BURST, -2, 3, 16.0F, 1.18F, 1.35F, 46, 92, 80, 0.28F, 0, 0x1A071F, MagicAttribute.DARK);
    public static final MagicSkillDefinition BLACK_FLAMES_CAST = register("black_flames_cast", MagicSchool.DARK, MagicSkillType.PROJECTILE, -2, 3, 16.0F, 1.48F, 1.45F, 48, 108, 118, 0.25F, 0, 0x1A071F, MagicAttribute.DARK);
    public static final MagicSkillDefinition BLACK_FLAMES_IMBUE = register("black_flames_imbue", MagicSchool.DARK, MagicSkillType.BURST, -2, 3, 7.5F, 1.0F, 1.0F, 34, 220, 220, 0.35F, 0, 0x2A061E, MagicAttribute.DARK);
    public static final MagicSkillDefinition BLACK_FLAMES_BRAND = register("black_flames_brand", MagicSchool.DARK, MagicSkillType.BURST, -2, 3, 13.0F, 1.0F, 1.35F, 42, 260, 220, 0.15F, 0, 0x5A083A, MagicAttribute.DARK);

    public static final MagicSkillDefinition ABYSSAL_DISCHARGE = register("abyssal_discharge", MagicSchool.DARK, MagicSkillType.BURST, -2, 0, 18.5F, 0.0F, 4.7F, 58, 260, 38, 0.55F, 0, 0x341052, MagicAttribute.DARK);

    // BLOOD, layer -1. Every one of these costs zero mana on purpose: they are billed in blood by
    // their own handler through BloodService, from the base prices in BloodPrices, and a mana cost
    // here would charge the player twice. The points scale the blood price through the same factor
    // they scale mana by. Each relabels the stats it shows through its handler's tuning view.
    // Size is the reach of the drawing canvas in blocks rather than a radius. Duration is the life
    // of the formed field, which the speed stat shortens.
    public static final MagicSkillDefinition BLOOD_MANIPULATION = register("blood_manipulation", MagicSchool.BLOOD, MagicSkillType.BURST, -1, 0, 9.0F, 1.0F, 6.0F, 0, 120, 60, 0.15F, 0, 0xB01732);
    // Size is Reach (24 blocks at one), duration is Return (how long the trace left at the origin
    // waits), speed is Haste and only lowers the cooldown, which resolve already does.
    public static final MagicSkillDefinition VEIN_WALK = register("vein_walk", MagicSchool.BLOOD, MagicSkillType.BURST, -1, 0, 0.0F, 1.0F, 1.0F, 0, 160, 100, 0.0F, 0, 0xD62839);
    // Damage is Bite per pulse, size is Reach (20 blocks at one), duration is Linger.
    public static final MagicSkillDefinition OPEN_VEIN = register("open_vein", MagicSchool.BLOOD, MagicSkillType.BURST, -1, 0, 6.0F, 0.0F, 1.0F, 0, 180, 140, 0.0F, 0, 0xA8142E);
    // Speed is Flow (the flight), size is Mass (length, hit radius and the pool it leaves).
    public static final MagicSkillDefinition CRIMSON_SPEAR = register("crimson_spear", MagicSchool.BLOOD, MagicSkillType.PROJECTILE, -1, 0, 15.0F, 1.7F, 1.0F, 0, 140, 60, 0.45F, 0, 0xE8425E);
    // Speed is Draw (8 blocks at one), size is Shell (barrier per blood), duration is Set.
    public static final MagicSkillDefinition COAGULATE = register("coagulate", MagicSchool.BLOOD, MagicSkillType.BURST, -1, 0, 0.0F, 1.0F, 1.0F, 0, 700, 400, 0.0F, 0, 0x8A0B1E);
    // Speed is Flow (how often a heart is poured), size is Reach (4 blocks at one), duration is
    // Linger (how long the pool waits).
    public static final MagicSkillDefinition BLOOD_RITE = register("blood_rite", MagicSchool.BLOOD, MagicSkillType.BURST, -1, 0, 0.0F, 1.0F, 1.0F, 0, 320, 300, 0.0F, 0, 0xC4122B);
    // The ritual, and the only blood skill that is not a spell: it opens a screen. Size buys boon
    // points, duration buys how long the pact runs, and the hundred blood it costs is flat - not a
    // BloodPrices entry, because a Thrift-tuned ritual costing sixty would break the one rule the
    // whole thing is built on. Zero damage, zero mana, ninety seconds of cooldown charged on
    // sealing rather than on opening, so closing the screen again costs nothing.
    public static final MagicSkillDefinition BLOOD_SACRIFICE = register("blood_sacrifice", MagicSchool.BLOOD, MagicSkillType.BURST, -1, 0, 0.0F, 1.0F, 1.0F, 0, 1800, 1200, 0.0F, 0, 0x6E0B18);

    // ELDRITCH, layer -4: six calls to something under the world, paid in mana and in being noticed.
    // Stats per docs/superpowers/specs/2026-09-14-eldritch-kit-design.md.
    public static final MagicSkillDefinition GRASP_OF_THE_DEEP = register("grasp_of_the_deep", MagicSchool.ELDRITCH, MagicSkillType.BURST, -4, 0, 4.0F, 1.0F, 1.0F, 22, 200, 80, 0.0F, 0, 0x2FBF9E);
    public static final MagicSkillDefinition UNBLINKING_EYE = register("unblinking_eye", MagicSchool.ELDRITCH, MagicSkillType.BURST, -4, 0, 2.0F, 1.0F, 1.0F, 18, 300, 400, 0.0F, 0, 0x5FEFD0);
    public static final MagicSkillDefinition HUNGERING_MAW = register("hungering_maw", MagicSchool.ELDRITCH, MagicSkillType.BURST, -4, 0, 14.0F, 1.0F, 1.0F, 26, 240, 60, 0.8F, 0, 0x1A7A66);
    public static final MagicSkillDefinition TENDRIL_LASH = register("tendril_lash", MagicSchool.ELDRITCH, MagicSkillType.BURST, -4, 0, 9.0F, 1.4F, 1.0F, 14, 90, 40, 0.6F, 0, 0x3FD9B4);
    public static final MagicSkillDefinition SKIN_OF_THE_DEEP = register("skin_of_the_deep", MagicSchool.ELDRITCH, MagicSkillType.BURST, -4, 0, 5.0F, 1.0F, 1.0F, 30, 600, 400, 0.0F, 0, 0x06322A);
    public static final MagicSkillDefinition CALL_OF_THE_DEEP = register("call_of_the_deep", MagicSchool.ELDRITCH, MagicSkillType.BURST, -4, 0, 6.0F, 1.0F, 1.0F, 12, 500, 200, 0.0F, 0, 0x8FF5E0);
    // PRIMORDIAL, layer -5: creation's first events, available only through commands.
    public static final int PRIMORDIAL_LAYER = -5;

    // SWORD, layer -3, and that layer was empty until now. Six verbs, and not one of them is a
    // new mechanism: every one is a move of the formation's frame or a pure projection of the
    // stance it is standing in, which is why the kit ships six actives with no per-sword state
    // anywhere in it.
    // All six go into CLASS_REWARD_SKILLS and into no other classifier set - SUB_SKILLS would
    // take them out of the codex and out of reach of the unlock command, and AUTHORITY_SKILLS
    // would stop unlockall granting them, which is how the design's captures are taken.
    // Stats per docs/superpowers/specs/2026-09-22-sword-stance-design.md.
    // The toggle. Zero damage and zero size: a press summons the wielder's whole complement into
    // the stance they are standing in, and a second press takes it away again for nothing.
    public static final MagicSkillDefinition CALL_THE_BLADE = register("call_the_blade", MagicSchool.SWORD, MagicSkillType.BURST, -3, 0, 0.0F, 1.0F, 0.0F, 6, 10, 0, 0.0F, 0, 0xB9C4CE);
    // A hold that opens the six stances and takes one. Cheap rather than free, because changing
    // your mind mid-fight is a real move - but the hold itself opens and closes for nothing.
    public static final MagicSkillDefinition SWORD_STANCE = register("sword_stance", MagicSchool.SWORD, MagicSkillType.BURST, -3, 0, 0.0F, 1.0F, 1.0F, 4, 20, 0, 0.0F, 0, 0xD4DDE4);
    // Speed is the ride, size is the leash a frozen frame may be walked away from, duration is
    // how long a ride may last before the blade under your feet puts you down.
    public static final MagicSkillDefinition THE_KEEL = register("the_keel", MagicSchool.SWORD, MagicSkillType.BURST, -3, 0, 0.0F, 0.55F, 24.0F, 10, 30, 400, 0.0F, 0, 0xA6B6C4);
    // Damage is the floor a blade carries before its Edge is counted; size is the bind range
    // and duration the flight budget. There is no blade cap - the projection is the cap.
    public static final MagicSkillDefinition LOOSE = register("loose", MagicSchool.SWORD, MagicSkillType.BURST, -3, 0, 2.0F, 1.8F, 28.0F, 14, 60, 24, 0.25F, 0, 0x8FB4CC);
    // Size is how far off a point may be committed; duration is the whole press-to-hit window,
    // most of which is a ring on the ground telling whoever stands in it to move.
    public static final MagicSkillDefinition BELOW = register("below", MagicSchool.SWORD, MagicSkillType.BURST, -3, 0, 2.0F, 1.0F, 20.0F, 20, 100, 24, 0.4F, 0, 0x7FA6BE);
    // Zero mana in the definition on purpose: the fusion is billed on release, at six a station,
    // by the handler. Duration is how long the gathered blade may be carried before it collapses.
    public static final MagicSkillDefinition ONE_BLADE = register("one_blade", MagicSchool.SWORD, MagicSkillType.BURST, -3, 0, 6.0F, 1.0F, 3.0F, 0, 200, 120, 1.2F, 0, 0x6FA0C0);

    // DARK, layer -2, joining black_flames and abyssal_discharge above. Zero mana again, for the
    // opposite reason to Blood's: these cost nothing at the moment of casting. DarkService writes
    // the price down as Corruption instead, and nothing but Purification ever writes it off.
    public static final MagicSkillDefinition EFFIGY = register("effigy", MagicSchool.DARK, MagicSkillType.BURST, -2, 0, 0.0F, 0.0F, 1.4F, 0, 420, 400, 0.0F, 0, 0x4A2D63, MagicAttribute.DARK);
    public static final MagicSkillDefinition UMBRAL_TENANCY = register("umbral_tenancy", MagicSchool.DARK, MagicSkillType.BURST, -2, 0, 0.0F, 0.0F, 1.0F, 0, 360, 120, 0.0F, 0, 0x2E1B40, MagicAttribute.DARK);
    public static final MagicSkillDefinition LONG_DEBT = register("long_debt", MagicSchool.DARK, MagicSkillType.BURST, -2, 0, 0.0F, 0.0F, 1.2F, 0, 900, 300, 0.0F, 0, 0x7A52A3, MagicAttribute.DARK);
    public static final MagicSkillDefinition SEVER_THE_THREAD = register("sever_the_thread", MagicSchool.DARK, MagicSkillType.PROJECTILE, -2, 0, 2.0F, 1.9F, 0.7F, 0, 200, 60, 0.0F, 0, 0x9B6FD4, MagicAttribute.DARK);

    public static final MagicSkillDefinition VAULT_OF_AVARICE = register("vault_of_avarice", MagicSchool.VOID, MagicSkillType.BURST, -2, 0, 0.0F, 0.0F, 1.0F, 0, 0, 20, 0.0F, 0, 0xD7F75B, MagicAttribute.DARK);
    public static final MagicSkillDefinition CREATE_SUBSPACE = register("create_subspace", MagicSchool.ARCANE, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 22, 40, 20, 0.0F, 0, 0x88DFFF, MagicAttribute.ARCANE);
    public static final MagicSkillDefinition MANIPULATE_SPACE = register("manipulate_space", MagicSchool.ARCANE, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 8, 8, 20, 0.0F, 0, 0xA9ECFF, MagicAttribute.ARCANE);
    public static final MagicSkillDefinition POCKET_DIMENSION = register("pocket_dimension", MagicSchool.SPATIAL, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 36, 180, 20, 0.0F, 0, 0x5DA8FF, MagicAttribute.SPATIAL);
    public static final MagicSkillDefinition SPATIAL_ARSENAL = register("spatial_arsenal", MagicSchool.SPATIAL, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 18, 80, 20, 0.0F, 0, 0x6ABEFF, MagicAttribute.SPATIAL);
    public static final MagicSkillDefinition SINGULARITY = register("singularity", MagicSchool.SPATIAL, MagicSkillType.BURST, -6, 0, 32.0F, 0.82F, 2.0F, 84, 900, 160, 1.2F, 0, 0x050714, MagicAttribute.SPATIAL);
    public static final MagicSkillDefinition DIMENSIONAL_GUILLOTINE = register("dimensional_guillotine", MagicSchool.SPATIAL, MagicSkillType.BURST, -6, 0, 42.0F, 1.0F, 2.3F, 72, 520, 42, 1.4F, 0, 0x82E8FF, MagicAttribute.SPATIAL);
    // The Authority of Mana. ARCANE rather than a school of its own: an authority skill sits at
    // tier -6, the counter ladder never reaches below -5 (see MagicCounterService), so a dedicated
    // attribute would be an edge that can never fire - and a new school with no SchoolMaterial row
    // falls back to arcane blue anyway, which is what this is being called on purpose.
    // The four incantations. Base mana and cooldown are zero on purpose: the Reciter bills the
    // verses it reads and turns the beat into the cooldown, so the definition carries no price of
    // its own. Same ARCANE reasoning.
    public static final MagicSkillDefinition INCANTATION_1 = register("incantation_1", MagicSchool.ARCANE, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 0, 0, 20, 0.0F, 0, 0xF0F4FF, MagicAttribute.ARCANE);
    public static final MagicSkillDefinition INCANTATION_2 = register("incantation_2", MagicSchool.ARCANE, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 0, 0, 20, 0.0F, 0, 0xF0F4FF, MagicAttribute.ARCANE);
    public static final MagicSkillDefinition INCANTATION_3 = register("incantation_3", MagicSchool.ARCANE, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 0, 0, 20, 0.0F, 0, 0xF0F4FF, MagicAttribute.ARCANE);
    public static final MagicSkillDefinition INCANTATION_4 = register("incantation_4", MagicSchool.ARCANE, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 0, 0, 20, 0.0F, 0, 0xF0F4FF, MagicAttribute.ARCANE);
    /** The Grimoire: a press opens the book the four incantations are written in. No price; the screen is the skill. */
    public static final MagicSkillDefinition GRIMOIRE = register("grimoire", MagicSchool.ARCANE, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 0, 0, 20, 0.0F, 0, 0xF0F4FF, MagicAttribute.ARCANE);
    // The Authority of Chaos. Its own school and its own attribute, unlike Mana above: CHAOS has a
    // SchoolMaterial row already, so these four inherit the magenta facet-band cast circle instead
    // of falling back to arcane blue. Three of them carry no damage at all - every number this
    // Authority does is in the Pile, which is to say in the ground the wielder prepared.
    public static final MagicSkillDefinition BURDEN = register("burden", MagicSchool.CHAOS, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 2, 4, 20, 0.0F, 0, 0xFF4FD8, MagicAttribute.CHAOS);
    public static final MagicSkillDefinition FRACTURE = register("fracture", MagicSchool.CHAOS, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 0, 100, 20, 0.0F, 0, 0xFF9BEC, MagicAttribute.CHAOS);
    public static final MagicSkillDefinition LAST_GRAIN = register("last_grain", MagicSchool.CHAOS, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 4, 10, 20, 0.0F, 0, 0xC81FA6, MagicAttribute.CHAOS);
    public static final MagicSkillDefinition CRITICALITY = register("criticality", MagicSchool.CHAOS, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 72, 1200, 20, 0.0F, 0, 0xE05ACB, MagicAttribute.CHAOS);

    // The Authority of Causality. Four presses and a board, and the presses are deliberately
    // small: the Anchor opens a door, the Decree pulls a trigger somebody else built, Recompense
    // hands back what was banked and Suspend switches the machine off. Everything that actually
    // happens comes out of the Weave, which is to say out of an afternoon of thinking.
    public static final MagicSkillDefinition CAUSAL_BOARD = register("causal_board", MagicSchool.ARCANE, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 0, 0, 20, 0.0F, 0, 0xE8A33D, MagicAttribute.ARCANE);
    public static final MagicSkillDefinition CAUSAL_ANCHOR = register("causal_anchor", MagicSchool.ARCANE, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 8, 60, 20, 0.0F, 0, 0xFFC85C, MagicAttribute.ARCANE);
    public static final MagicSkillDefinition DAYDREAM = register("daydream", MagicSchool.ARCANE, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 0, 0, 20, 0.0F, 0, 0xBDA4FF, MagicAttribute.ARCANE);
    public static final MagicSkillDefinition UNVEIL = register("unveil", MagicSchool.ARCANE, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 10, 200, 20, 0.0F, 0, 0xD9C8FF, MagicAttribute.ARCANE);
    public static final MagicSkillDefinition INSIST = register("insist", MagicSchool.ARCANE, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 3, 0, 20, 0.0F, 0, 0xC9B4FF, MagicAttribute.ARCANE);
    public static final MagicSkillDefinition LULL = register("lull", MagicSchool.ARCANE, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 60, 1200, 20, 0.0F, 0, 0xA990FF, MagicAttribute.ARCANE);
    public static final MagicSkillDefinition DECREE = register("decree", MagicSchool.ARCANE, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 4, 20, 20, 0.0F, 0, 0xE8C05A, MagicAttribute.ARCANE);
    public static final MagicSkillDefinition RECOMPENSE = register("recompense", MagicSchool.ARCANE, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 20, 300, 20, 0.0F, 0, 0xE8615C, MagicAttribute.ARCANE);
    public static final MagicSkillDefinition SUSPEND = register("suspend", MagicSchool.ARCANE, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 0, 40, 20, 0.0F, 0, 0x7FC8E8, MagicAttribute.ARCANE);

    // The Authority of Sound. A score and two ways of playing it: the Song is a loop that answers a
    // crouch or a swing made in time with it, the Riff a figure played for as long as the key is held.
    // The numbers here are the gates and nothing more - the Score is free, the Song pays to start and
    // then by the bar, and every note of the Riff is billed as it sounds.
    public static final MagicSkillDefinition SCORE = register("score", MagicSchool.ARCANE, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 0, 0, 20, 0.0F, 0, 0x6FE0C0, MagicAttribute.ARCANE);
    public static final MagicSkillDefinition SONG = register("song", MagicSchool.ARCANE, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 12, 40, 20, 0.0F, 0, 0x4FC8FF, MagicAttribute.ARCANE);
    public static final MagicSkillDefinition RIFF = register("riff", MagicSchool.ARCANE, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 0, 0, 20, 0.0F, 0, 0xFFD23F, MagicAttribute.ARCANE);
    public static final MagicSkillDefinition SOUL_VOW = register("soul_vow", MagicSchool.SOUL, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 18, 80, 20, 0.0F, 0, 0xD8F0FF, MagicAttribute.SOUL);
    /** The Authority of Soul: the soul under the crosshair on a scale, and the scale comes down as hard as it weighs (magic/soul/WeighService). */
    /** The Authority of Soul: every soul within 48 drawn through walls in the colour of its weight (magic/soul/SoulSightService). */
    public static final MagicSkillDefinition SOUL_SIGHT = register("soul_sight", MagicSchool.SOUL, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 10, 20, 20, 0.0F, 0, 0x9FE8F0, MagicAttribute.SOUL);
    /**
     * Weigh + Wildfire, made by a Magic Originator and kept only while the Authority of Soul is held
     * ({@code AuthorityContent.FUSED}): the aimed soul burns, by its weight (magic/soul/SoulfireService).
     */
    public static final MagicSkillDefinition SOULFIRE = register("soulfire", MagicSchool.SOUL, MagicSkillType.BURST, -6, 0, 3.0F, 0.0F, 1.0F, 40, 200, 100, 0.0F, 0, 0x4FE3FF, MagicAttribute.SOUL);
    /** Soul Sight + Hollow Maw, kept with the Authority of Soul: every enemy soul in reach struck by its weight (magic/soul/RequiemService). */
    public static final MagicSkillDefinition REQUIEM = register("requiem", MagicSchool.SOUL, MagicSkillType.BURST, -6, 0, 8.0F, 0.0F, 1.0F, 80, 600, 30, 0.0F, 0, 0x6E7FD8, MagicAttribute.SOUL);
    /** Weigh + Lantern Brand, kept with the Authority of Soul: a lantern that reveals and slows the heavy (magic/soul/LanternService). */
    public static final MagicSkillDefinition SOUL_LANTERN = register("soul_lantern", MagicSchool.SOUL, MagicSkillType.BURST, -6, 0, 6.0F, 0.0F, 1.0F, 35, 400, 400, 0.0F, 0, 0x7FE8D8, MagicAttribute.SOUL);
    /** Soul Vow + Rip Current, kept with the Authority of Soul: two enemies bound, each feeling what the other takes (magic/soul/TideboundService). */
    public static final MagicSkillDefinition TIDEBOUND = register("tidebound", MagicSchool.SOUL, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 30, 300, 200, 0.0F, 0, 0x3FA8E0, MagicAttribute.SOUL);
    public static final MagicSkillDefinition WEIGH = register("weigh", MagicSchool.SOUL, MagicSkillType.BURST, -6, 0, 14.0F, 0.0F, 1.0F, 30, 160, 20, 0.0F, 0, 0xBFD8FF, MagicAttribute.SOUL);
    public static final MagicSkillDefinition SOUL_VALLEY = register("soul_valley", MagicSchool.SOUL, MagicSkillType.BURST, -6, 0, 0.0F, 0.0F, 1.0F, 74, 1600, 20, 0.0F, 0, 0xD8F0FF, MagicAttribute.SOUL);

    // --- Fusion outputs (Spell Creator / Magic Originator combination spells) ---
    // Created skills: not random-rewardable, not usable as fusion inputs. They fall through the
    // caster's id-ladder to the generic PROJECTILE/BURST path, colored and scaled by these stats.

    // =====================================================================================
    // NEW ROSTER: base skills, class rewards and fusion outputs. Since the tier shift the whole roster
    // sits on code tiers 0..2 (shown as Tier 1..3) except Judgement and Sovereign Aegis on code 3 and
    // Gabriel on code 4; those two rows are otherwise kept free for catastrophes. The grade is each
    // skill's tier before the shift and pins its look (MagicSkillDefinition): code 4 became 2, 3
    // became 1, and 2, 1 and 0 became 0. requiredLevel is read nowhere.
    // registerGraded(path, school, type, tier, grade, requiredLevel, dmg, speed, size, mana, cooldown, duration, knockback, barrierRestore, color[, attribute])
    // =====================================================================================
    // --- ARCANE ---
    public static final MagicSkillDefinition ARCANE_SNAP = registerGraded("arcane_snap", MagicSchool.ARCANE, MagicSkillType.BURST, 0, 0, 0, 4.0F, 0.0F, 1.0F, 8, 40, 20, 0.0F, 0, 0x9FB4FF);
    public static final MagicSkillDefinition LODESTONE = registerGraded("lodestone", MagicSchool.ARCANE, MagicSkillType.BURST, 0, 0, 0, 0.0F, 1.0F, 1.0F, 12, 180, 100, 0.0F, 0, 0x6E7CE6);
    public static final MagicSkillDefinition RETROGRADE = registerGraded("retrograde", MagicSchool.ARCANE, MagicSkillType.BURST, 0, 1, 1, 3.0F, 0.0F, 1.0F, 22, 200, 60, 0.0F, 0, 0x9C8CFF);
    public static final MagicSkillDefinition ARCANE_EXILE = registerGraded("arcane_exile", MagicSchool.ARCANE, MagicSkillType.BURST, 0, 2, 3, 12.0F, 1.0F, 1.0F, 30, 90, 60, 0.3F, 0, 0xA9B3FF);
    public static final MagicSkillDefinition PUPPET_SIGIL = registerGraded("puppet_sigil", MagicSchool.ARCANE, MagicSkillType.BURST, 1, 3, 5, 12.0F, 1.35F, 1.0F, 48, 220, 60, 0.3F, 0, 0x9C8CFF);
    public static final MagicSkillDefinition ECHOES_OF_PASSAGE = registerGraded("echoes_of_passage", MagicSchool.ARCANE, MagicSkillType.BURST, 2, 4, 5, 20.0F, 0.0F, 1.4F, 96, 1300, 140, 0.7F, 0, 0xC9A6FF);
    public static final MagicSkillDefinition CIRCLE_ARSENAL = registerGraded("circle_arsenal", MagicSchool.ARCANE, MagicSkillType.BURST, 2, 4, 5, 8.0F, 1.35F, 1.0F, 28, 900, 20, 0.15F, 0, 0x8E7BFF, MagicAttribute.ARCANE);
    // --- FIRE ---
    public static final MagicSkillDefinition SMOKESTACK = registerGraded("smokestack", MagicSchool.FIRE, MagicSkillType.BURST, 0, 0, 0, 1.0F, 0.0F, 3.0F, 12, 140, 100, 0.0F, 0, 0x4A2E24);
    public static final MagicSkillDefinition SLAG_ROLLER = registerGraded("slag_roller", MagicSchool.FIRE, MagicSkillType.PROJECTILE, 0, 0, 0, 5.0F, 0.55F, 1.2F, 14, 70, 80, 0.6F, 0, 0xD8471A);
    public static final MagicSkillDefinition WILDFIRE = registerGraded("wildfire", MagicSchool.FIRE, MagicSkillType.BURST, 0, 1, 1, 2.5F, 0.2F, 4.0F, 24, 100, 120, 0.0F, 0, 0xFF6A1F);
    public static final MagicSkillDefinition MAGMA_VENT = registerGraded("magma_vent", MagicSchool.FIRE, MagicSkillType.BURST, 0, 2, 3, 12.0F, 1.15F, 1.6F, 34, 140, 80, 0.4F, 0, 0xFF5A1C);
    public static final MagicSkillDefinition ASH_EFFIGY = registerGraded("ash_effigy", MagicSchool.FIRE, MagicSkillType.PROJECTILE, 1, 3, 5, 19.0F, 1.1F, 2.2F, 48, 240, 100, 0.6F, 0, 0x9A8A80);
    public static final MagicSkillDefinition CRUCIBLE = registerGraded("crucible", MagicSchool.FIRE, MagicSkillType.BURST, 2, 4, 5, 30.0F, 0.0F, 6.0F, 96, 1200, 200, 1.2F, 0, 0xFF3C10);
    public static final MagicSkillDefinition FLARE_RING = registerGraded("flare_ring", MagicSchool.FIRE, MagicSkillType.BURST, 0, 1, 1, 7.8F, 0.0F, 2.0F, 24, 36, 12, 0.5F, 0, 0xFFB15A);
    // --- WATER ---
    public static final MagicSkillDefinition RIP_CURRENT = registerGraded("rip_current", MagicSchool.WATER, MagicSkillType.BURST, 0, 0, 0, 1.5F, 0.28F, 1.8F, 14, 24, 60, 0.0F, 0, 0x3FB8E8);
    public static final MagicSkillDefinition RIME_SNAP = registerGraded("rime_snap", MagicSchool.WATER, MagicSkillType.BURST, 0, 0, 0, 5.0F, 0.0F, 2.4F, 14, 30, 25, 0.0F, 0, 0xCFF4FF);
    public static final MagicSkillDefinition DROWNING_BELL = registerGraded("drowning_bell", MagicSchool.WATER, MagicSkillType.BURST, 0, 1, 1, 3.0F, 5.0F, 1.1F, 24, 140, 80, 0.0F, 0, 0x5FB8D8);
    public static final MagicSkillDefinition ICE_RAMPART = registerGraded("ice_rampart", MagicSchool.WATER, MagicSkillType.BARRIER, 0, 2, 3, 7.0F, 0.0F, 5.0F, 34, 70, 160, 0.9F, 0, 0x7FD0F0);
    public static final MagicSkillDefinition DELUGE_JET = registerGraded("deluge_jet", MagicSchool.WATER, MagicSkillType.PROJECTILE, 1, 3, 5, 2.6F, 0.38F, 0.9F, 44, 80, 24, 0.4F, 0, 0x2A8FD8);
    public static final MagicSkillDefinition LEVIATHAN_COIL = registerGraded("leviathan_coil", MagicSchool.WATER, MagicSkillType.BURST, 2, 4, 5, 22.0F, 0.0F, 10.0F, 96, 900, 200, 0.9F, 0, 0x155F7A);
    // --- LIGHT ---
    public static final MagicSkillDefinition GLINT = registerGraded("glint", MagicSchool.LIGHT, MagicSkillType.PROJECTILE, 0, 0, 0, 4.5F, 0.9F, 1.0F, 12, 26, 14, 0.0F, 0, 0xFFF7C2, MagicAttribute.DIVINE);
    public static final MagicSkillDefinition LANTERN_BRAND = registerGraded("lantern_brand", MagicSchool.LIGHT, MagicSkillType.BURST, 0, 0, 0, 1.8F, 1.0F, 1.0F, 12, 50, 80, 0.35F, 0, 0xFFCF6E, MagicAttribute.DIVINE);
    public static final MagicSkillDefinition REVELATION = registerGraded("revelation", MagicSchool.LIGHT, MagicSkillType.BURST, 0, 1, 1, 5.0F, 15.0F, 24.0F, 18, 160, 100, 0.0F, 0, 0xFFE2A0, MagicAttribute.DIVINE);
    public static final MagicSkillDefinition CLEANSING_RAY = registerGraded("cleansing_ray", MagicSchool.LIGHT, MagicSkillType.BURST, 0, 2, 3, 7.0F, 0.0F, 2.0F, 28, 80, 100, 0.2F, 0, 0xFFF1B8, MagicAttribute.DIVINE);
    public static final MagicSkillDefinition PRISM_CASCADE = registerGraded("prism_cascade", MagicSchool.LIGHT, MagicSkillType.BURST, 1, 3, 5, 22.0F, 0.0F, 1.1F, 48, 120, 30, 0.4F, 0, 0xFFD873, MagicAttribute.DIVINE);
    /**
     * Display Tier 2 - code tier 1, grade 3. The counterweight to the whole underside: the only
     * thing that takes Corruption back off a player, and under the forbidden-depth rule a code
     * tier-1 counter also answers everything down to layer -3.
     */
    public static final MagicSkillDefinition PURIFICATION = registerGraded("purification", MagicSchool.LIGHT, MagicSkillType.BURST, 1, 3, 5, 0.0F, 0.0F, 3.0F, 90, 2400, 30, 0.0F, 0, 0xFFF6D8);
    public static final MagicSkillDefinition HEAVENS_GAZE = registerGraded("heavens_gaze", MagicSchool.LIGHT, MagicSkillType.BURST, 2, 4, 5, 6.0F, 0.35F, 2.6F, 96, 1200, 120, 0.3F, 0, 0xFFE04A, MagicAttribute.DIVINE);
    public static final MagicSkillDefinition DIVINE_DIVIDER = registerGraded("divine_divider", MagicSchool.LIGHT, MagicSkillType.BURST, 1, 3, 4, 36.0F, 1.35F, 3.1F, 78, 1200, 52, 1.0F, 0, 0xF8FCFF);
    public static final MagicSkillDefinition SOVEREIGN_AEGIS = registerGraded("sovereign_aegis", MagicSchool.LIGHT, MagicSkillType.BARRIER, 3, 4, 5, 0.0F, 0.0F, 1.0F, 32, 220, 60, 0.0F, 0, 0xFFF4B2, MagicAttribute.DIVINE);
    public static final MagicSkillDefinition AEGIS_ULTIMATE_PROTECTION = registerGraded("aegis_ultimate_protection", MagicSchool.LIGHT, MagicSkillType.BARRIER, 3, 4, 5, 0.0F, 0.0F, 1.0F, 44, 260, 20, 0.0F, 0, 0xFFF8D6, MagicAttribute.DIVINE);
    public static final MagicSkillDefinition AEGIS_SANCTUARY = registerGraded("aegis_sanctuary", MagicSchool.LIGHT, MagicSkillType.BARRIER, 3, 4, 5, 0.0F, 0.0F, 3.0F, 58, 460, 180, 0.0F, 0, 0xAEEBFF, MagicAttribute.DIVINE);
    public static final MagicSkillDefinition AEGIS_PERFECT_SEAL = registerGraded("aegis_perfect_seal", MagicSchool.LIGHT, MagicSkillType.BARRIER, 3, 4, 5, 0.0F, 0.0F, 2.8F, 86, 1200, 20, 0.0F, 0, 0xFFE27A, MagicAttribute.DIVINE);
    public static final MagicSkillDefinition JUDGEMENT = registerGraded("judgement", MagicSchool.LIGHT, MagicSkillType.BURST, 3, 4, 5, 500.0F, 0.0F, 3.0F, 90, 3600, 80, 0.0F, 0, 0xFFDC38);
    // --- VOID ---
    public static final MagicSkillDefinition HOLLOW_MAW = registerGraded("hollow_maw", MagicSchool.VOID, MagicSkillType.BURST, 0, 0, 0, 5.0F, 0.0F, 1.0F, 14, 40, 12, 0.25F, 0, 0x5A1C6E, MagicAttribute.DARK);
    public static final MagicSkillDefinition HUSHWING = registerGraded("hushwing", MagicSchool.VOID, MagicSkillType.PROJECTILE, 0, 0, 0, 0.45F, 0.32F, 1.0F, 16, 90, 120, 0.0F, 0, 0x7B6AA8, MagicAttribute.DARK);
    public static final MagicSkillDefinition GRAVEMOONS = registerGraded("gravemoons", MagicSchool.VOID, MagicSkillType.BARRIER, 0, 1, 1, 6.2F, 1.0F, 1.0F, 24, 160, 200, 0.6F, 0, 0x3B1F55, MagicAttribute.DARK);
    public static final MagicSkillDefinition ANTITHESIS = registerGraded("antithesis", MagicSchool.VOID, MagicSkillType.BURST, 0, 2, 3, 8.5F, 0.0F, 1.0F, 30, 120, 160, 0.9F, 0, 0x9C7BE6, MagicAttribute.DARK);
    public static final MagicSkillDefinition GULLET_OF_THE_DEEP = registerGraded("gullet_of_the_deep", MagicSchool.VOID, MagicSkillType.BURST, 1, 3, 5, 7.5F, 0.0F, 1.45F, 56, 260, 30, 1.1F, 0, 0x24102E, MagicAttribute.DARK);
    public static final MagicSkillDefinition FALLEN_FIRMAMENT = registerGraded("fallen_firmament", MagicSchool.VOID, MagicSkillType.BURST, 2, 4, 5, 9.0F, 0.35F, 3.0F, 98, 1400, 120, 0.0F, 0, 0x2E1042, MagicAttribute.DARK);
    // --- SPATIAL ---
    public static final MagicSkillDefinition TRANSPOSITION = registerGraded("transposition", MagicSchool.SPATIAL, MagicSkillType.BURST, 0, 0, 0, 4.0F, 1.0F, 1.0F, 14, 100, 12, 0.15F, 0, 0xB4F1FF, MagicAttribute.SPATIAL);
    public static final MagicSkillDefinition SHORTREACH = registerGraded("shortreach", MagicSchool.SPATIAL, MagicSkillType.BURST, 0, 0, 0, 4.0F, 0.0F, 1.0F, 14, 90, 60, 0.0F, 0, 0xB4D8E6, MagicAttribute.SPATIAL);
    public static final MagicSkillDefinition COMPRESSION = registerGraded("compression", MagicSchool.SPATIAL, MagicSkillType.BURST, 0, 1, 1, 5.0F, 1.0F, 1.0F, 20, 90, 80, 0.0F, 0, 0x9AE6FF, MagicAttribute.SPATIAL);
    public static final MagicSkillDefinition RIGID_FRAME = registerGraded("rigid_frame", MagicSchool.SPATIAL, MagicSkillType.BURST, 0, 2, 3, 11.0F, 0.0F, 6.0F, 36, 140, 80, 1.0F, 0, 0xD9C58E, MagicAttribute.SPATIAL);
    public static final MagicSkillDefinition CREASE_FOLD = registerGraded("crease_fold", MagicSchool.SPATIAL, MagicSkillType.BURST, 1, 3, 5, 20.0F, 0.0F, 2.5F, 52, 220, 12, 0.0F, 0, 0x8FE0FF, MagicAttribute.SPATIAL);
    public static final MagicSkillDefinition DIASPORA = registerGraded("diaspora", MagicSchool.SPATIAL, MagicSkillType.BURST, 2, 4, 5, 36.0F, 0.0F, 2.5F, 96, 1200, 60, 0.4F, 0, 0x8ED9FF, MagicAttribute.SPATIAL);
    // --- CLASS REWARDS ---
    public static final MagicSkillDefinition HEATED_IRON = registerGraded("heated_iron", MagicSchool.FIRE, MagicSkillType.BURST, 0, 0, 0, 0.5F, 6.0F, 0.55F, 12, 120, 80, 0.0F, 0, 0xFF7A2E);
    public static final MagicSkillDefinition DAWNHAMMER = registerGraded("dawnhammer", MagicSchool.LIGHT, MagicSkillType.BURST, 0, 2, 0, 14.0F, 1.0F, 1.3F, 30, 70, 10, 0.9F, 0, 0xFFD86A, MagicAttribute.DIVINE);
    public static final MagicSkillDefinition GILDED_CHAIN = registerGraded("gilded_chain", MagicSchool.LIGHT, MagicSkillType.BURST, 1, 3, 0, 5.0F, 0.0F, 4.0F, 44, 220, 120, 0.6F, 0, 0xFFD27A, MagicAttribute.DIVINE);
    public static final MagicSkillDefinition IRON_CHARGE = registerGraded("iron_charge", MagicSchool.ARCANE, MagicSkillType.BURST, 0, 0, 0, 5.5F, 1.15F, 0.9F, 12, 60, 6, 0.8F, 0, 0x7CE0FF);
    public static final MagicSkillDefinition SUNDER_GRIP = registerGraded("sunder_grip", MagicSchool.ARCANE, MagicSkillType.BURST, 0, 1, 0, 6.0F, 1.1F, 1.0F, 16, 100, 60, 0.3F, 0, 0xA9B9CF);
    public static final MagicSkillDefinition BLOODSHOUT = registerGraded("bloodshout", MagicSchool.FIRE, MagicSkillType.BURST, 0, 2, 0, 6.0F, 0.0F, 1.0F, 30, 180, 100, 0.0F, 0, 0xD7301A);
    public static final MagicSkillDefinition LIVING_BULWARK = registerGraded("living_bulwark", MagicSchool.ARCANE, MagicSkillType.BARRIER, 0, 2, 0, 5.0F, 0.65F, 1.0F, 30, 220, 120, 0.0F, 12, 0x9AA7B8);
    public static final MagicSkillDefinition HAIL_VOLLEY = registerGraded("hail_volley", MagicSchool.WATER, MagicSkillType.BURST, 0, 1, 0, 1.5F, 1.4F, 2.0F, 22, 140, 60, 0.35F, 0, 0xA9DDF5);
    public static final MagicSkillDefinition SPIRIT_WOLF = registerGraded("spirit_wolf", MagicSchool.WATER, MagicSkillType.BURST, 0, 2, 0, 6.0F, 0.42F, 1.0F, 34, 200, 240, 0.3F, 0, 0x8FE3E0);
    public static final MagicSkillDefinition LEAD_SHOT = registerGraded("lead_shot", MagicSchool.SPATIAL, MagicSkillType.PROJECTILE, 0, 2, 0, 24.0F, 0.0F, 1.5F, 30, 100, 10, 0.8F, 0, 0xE0F6FF, MagicAttribute.SPATIAL);
    public static final MagicSkillDefinition ARCANE_GRASP = registerGraded("arcane_grasp", MagicSchool.ARCANE, MagicSkillType.BURST, 0, 1, 0, 9.0F, 0.6F, 1.0F, 18, 70, 36, 0.0F, 0, 0x9AD8FF);
    public static final MagicSkillDefinition ARCANUM_HARE = registerGraded("arcanum_hare", MagicSchool.ARCANE, MagicSkillType.BURST, 1, 3, 0, 6.0F, 0.42F, 0.6F, 55, 240, 80, 0.0F, 0, 0xB8E8FF);
    public static final MagicSkillDefinition LEECH_CUT = registerGraded("leech_cut", MagicSchool.VOID, MagicSkillType.BURST, 0, 2, 0, 14.0F, 1.0F, 0.9F, 22, 90, 12, 0.0F, 12, 0x9C2C5E, MagicAttribute.DARK);
    public static final MagicSkillDefinition SOMNOLENT_DRAUGHT = registerGraded("somnolent_draught", MagicSchool.WATER, MagicSkillType.BURST, 0, 0, 0, 1.5F, 1.0F, 3.0F, 12, 140, 40, 0.0F, 0, 0xB9A6E8);
    public static final MagicSkillDefinition CONTAGION = registerGraded("contagion", MagicSchool.VOID, MagicSkillType.BURST, 0, 2, 0, 2.4F, 0.0F, 1.5F, 34, 160, 200, 0.0F, 0, 0x552B78, MagicAttribute.DARK);
    public static final MagicSkillDefinition UNSTABLE_COMPOUND = registerGraded("unstable_compound", MagicSchool.LIGHT, MagicSkillType.PROJECTILE, 1, 3, 0, 16.0F, 0.0F, 1.75F, 54, 260, 60, 0.6F, 0, 0xF0B843, MagicAttribute.DIVINE);
    // --- CLASS TREE SIGNATURES (one per line, plus the Warsmith apex that granted nothing) ---
    public static final MagicSkillDefinition ANVIL_FALL = registerGraded("anvil_fall", MagicSchool.FIRE, MagicSkillType.BURST, 1, 3, 0, 18.0F, 0.0F, 2.2F, 48, 200, 30, 0.9F, 10, 0xFF6A2A);
    public static final MagicSkillDefinition SIGIL_FORGE = registerGraded("sigil_forge", MagicSchool.SPATIAL, MagicSkillType.BURST, 0, 2, 0, 12.0F, 0.0F, 1.4F, 26, 140, 400, 0.4F, 0, 0xC9E8FF, MagicAttribute.SPATIAL);
    public static final MagicSkillDefinition WAR_HORN = registerGraded("war_horn", MagicSchool.LIGHT, MagicSkillType.BURST, 0, 2, 0, 7.0F, 0.0F, 3.0F, 30, 160, 80, 0.7F, 6, 0xFFE3A0, MagicAttribute.DIVINE);
    public static final MagicSkillDefinition SIGHT_LINE = registerGraded("sight_line", MagicSchool.SPATIAL, MagicSkillType.BURST, 0, 2, 0, 10.0F, 0.0F, 1.0F, 28, 120, 12, 0.2F, 0, 0xDCF2FF, MagicAttribute.SPATIAL);
    public static final MagicSkillDefinition MANA_BLOOM = registerGraded("mana_bloom", MagicSchool.ARCANE, MagicSkillType.BURST, 0, 2, 0, 11.0F, 0.0F, 2.6F, 34, 170, 60, 0.0F, 0, 0x9CD4FF);
    public static final MagicSkillDefinition VIAL_BREAK = registerGraded("vial_break", MagicSchool.WATER, MagicSkillType.BURST, 0, 2, 0, 6.0F, 0.9F, 2.0F, 24, 130, 160, 0.2F, 0, 0x8FD46F, MagicAttribute.WATER);

    // --- FUSION OUTPUTS ---
    public static final MagicSkillDefinition SCALDING_GEYSER = registerGraded("scalding_geyser", MagicSchool.WATER, MagicSkillType.BURST, 0, 2, 0, 9.0F, 1.3F, 1.2F, 40, 220, 200, 0.5F, 0, 0xE8D7C0, MagicAttribute.WATER);
    public static final MagicSkillDefinition DAWNWELL = registerGraded("dawnwell", MagicSchool.LIGHT, MagicSkillType.BURST, 0, 2, 0, 1.5F, 0.0F, 4.0F, 36, 300, 100, 0.0F, 8, 0xDDF6FF, MagicAttribute.DIVINE);
    public static final MagicSkillDefinition BLACK_ORRERY = registerGraded("black_orrery", MagicSchool.VOID, MagicSkillType.BURST, 1, 3, 0, 8.0F, 0.0F, 4.0F, 60, 320, 100, 0.0F, 0, 0x5B3A8C, MagicAttribute.DARK);
    public static final MagicSkillDefinition CINDER_CHARIOT = registerGraded("cinder_chariot", MagicSchool.FIRE, MagicSkillType.BURST, 1, 3, 0, 8.0F, 0.6F, 2.2F, 56, 360, 100, 0.8F, 0, 0xE0521C);
    public static final MagicSkillDefinition FALLEN_SUN = registerGraded("fallen_sun", MagicSchool.FIRE, MagicSkillType.BURST, 2, 4, 0, 12.0F, 0.0F, 3.0F, 100, 1400, 200, 0.6F, 0, 0xFFB330);
    public static final MagicSkillDefinition TOTAL_ECLIPSE = registerGraded("total_eclipse", MagicSchool.VOID, MagicSkillType.BURST, 2, 4, 0, 20.0F, 0.3F, 9.0F, 100, 1400, 120, 0.5F, 0, 0x1A0B2E, MagicAttribute.DARK);
    public static final MagicSkillDefinition TECTONIC_VERDICT = registerGraded("tectonic_verdict", MagicSchool.SPATIAL, MagicSkillType.BURST, 2, 4, 0, 40.0F, 0.35F, 7.0F, 100, 1400, 60, 1.0F, 0, 0xB0532A, MagicAttribute.SPATIAL);
    // Tier 5, the apex row: a well that turns gravity to one point and swallows the ground under it.
    public static final MagicSkillDefinition EVENT_HORIZON = register("event_horizon", MagicSchool.VOID, MagicSkillType.BURST, 4, 5, 520.0F, 0.0F, 1.0F, 260, 6000, 250, 0.0F, 0, 0xC9A6FF, MagicAttribute.DARK);
    // Tier 5, Celestial Meridian (the id stays equinox for old saves): a sphere cut by a turning great
    // circle into a Day half that burns and a Night half that freezes.
    public static final MagicSkillDefinition EQUINOX = register("equinox", MagicSchool.FIRE, MagicSkillType.BURST, 4, 5, 420.0F, 0.0F, 1.0F, 240, 6000, 240, 0.0F, 0, 0xFF8A3D);
    // Tier 5: a held tornado, sky-tall, that wears every block near it away and throws it back down.
    public static final MagicSkillDefinition CYCLONE = register("cyclone", MagicSchool.WATER, MagicSkillType.BURST, 4, 5, 700.0F, 0.0F, 1.0F, 280, 7200, 400, 0.0F, 0, 0x6FA8C8, MagicAttribute.WIND);
    // Tier 5: four waves of aging run out from the aimed point; stone goes to sand, and every wave that
    // catches a body takes a slice of its life. Handed out by the unlock commands only.
    public static final MagicSkillDefinition TEN_THOUSAND_YEARS = register("ten_thousand_years", MagicSchool.VOID, MagicSkillType.BURST, 4, 5, 480.0F, 0.0F, 1.0F, 250, 6000, 880, 0.0F, 0, 0xB8A07E, MagicAttribute.DARK);
    // Tier 5: a clock face a hundred blocks wide; each hour erupts as the hand reaches it, and at the
    // stroke every hour but one. Handed out by the unlock commands only.
    public static final MagicSkillDefinition LAST_HOUR = register("last_hour", MagicSchool.ARCANE, MagicSkillType.BURST, 4, 5, 400.0F, 0.0F, 1.0F, 230, 6000, 620, 0.0F, 0, 0xDDB84A);

    public static final ResourceLocation STARTER_SKILL = ARCANE_SNAP.id();
    // The legacy starter bonus, rolled only for a player with no race: usually a skill of the
    // normal tier, with the lucky chance of one from the tier above it. The same skills as before the
    // tier shift, at their new numbers - left at 4 and 3 it would roll Gabriel and Judgement.
    private static final float STARTER_LUCKY_CHANCE = 0.18F;
    private static final int STARTER_LUCKY_TIER = 2;
    private static final int STARTER_NORMAL_TIER = 1;
    private static final int STARTER_SPACE_WALKER_LUCKY_WEIGHT = 6;
    public static final Set<ResourceLocation> STARTER_UNLOCKS = Set.of(STARTER_SKILL);
    /**
     * Everyone's magic: the Grimoire and its four incantations, granted to every player
     * ({@code PlayerMagicState.grantBaseMagic}). They stay in AUTHORITY_SKILLS so no reward pool or
     * unlockall rolls them, and show on the codex's Magic page (the other Authority skills on its Authority page).
     */
    public static final Set<ResourceLocation> BASE_MAGIC = Set.of(INCANTATION_1.id(), INCANTATION_2.id(),
            INCANTATION_3.id(), INCANTATION_4.id(), GRIMOIRE.id());
    public static final Set<ResourceLocation> AUTHORITY_SKILLS = Set.of(CREATE_SUBSPACE.id(), MANIPULATE_SPACE.id(), POCKET_DIMENSION.id(), SPATIAL_ARSENAL.id(), SOUL_VOW.id(), WEIGH.id(), SOUL_SIGHT.id(), SOULFIRE.id(), REQUIEM.id(), SOUL_LANTERN.id(), TIDEBOUND.id(),
            INCANTATION_1.id(), INCANTATION_2.id(), INCANTATION_3.id(), INCANTATION_4.id(), GRIMOIRE.id(),
            BURDEN.id(), FRACTURE.id(), LAST_GRAIN.id(), CRITICALITY.id(),
            CAUSAL_BOARD.id(), CAUSAL_ANCHOR.id(), DECREE.id(), RECOMPENSE.id(), SUSPEND.id(),
            DAYDREAM.id(), UNVEIL.id(), INSIST.id(), LULL.id(),
            SCORE.id(), SONG.id(), RIFF.id());
    /**
     * Skills only {@code /magical unlock} and {@code unlockall} hand out: no level-up reward, tower
     * offer or Envy reaches them, and no fusion makes them. Opening a route to one is taking its id out
     * of here. {@code CommandOnlySkillsTest} holds every route shut.
     */
    // Ordinary skill cooldowns (3 or 2 minutes), cleared by /magical refill like any other.
    public static final MagicSkillDefinition DOOM = primordial("doom", 1200, 400, 3600, 0xD8BFEE);
    public static final MagicSkillDefinition GENESIS = primordial("genesis", 1100, 600, 2400, 0xD5E8C7);
    public static final MagicSkillDefinition DAWN = primordial("dawn", 1400, 800, 2400, 0xFFF0C5);
    public static final MagicSkillDefinition SUNDER = primordial("sunder", 1300, 600, 2400, 0xE4C9AE);
    public static final MagicSkillDefinition THE_DEEP = primordial("the_deep", 1200, 800, 2400, 0xBCD8E8);
    public static final MagicSkillDefinition BEFORE = primordial("before", 1100, 1200, 3600, 0xE0DFDB);

    private static MagicSkillDefinition primordial(String id, float damage, int duration, int cooldown, int color) {
        return registerGraded(id, MagicSchool.PRIMORDIAL, MagicSkillType.BURST, PRIMORDIAL_LAYER, 5, 5,
                damage, 1, 1, 0, cooldown, duration, 0, 0, color, MagicAttribute.PRIMORDIAL);
    }
    public static List<MagicSkillDefinition> primordialSkills() {
        return List.of(DOOM, GENESIS, DAWN, SUNDER, THE_DEEP, BEFORE);
    }

    // ---- the Esper line: Telekinesis (registered after every older skill, so no index moves) ----
    //
    // The signature skill is five definitions sharing one name, one per rung (KinesisLadder): a tier
    // is a field of the definition and the apex, the counters and the codex rows all read it, so a
    // skill that climbs is a skill that is swapped. A rung is the hand itself: holding is billed on it,
    // and its numbers are the impact, the speed and the price of a throw. The gestures made with a
    // hand that holds are sub-skills at the tier of the rung that introduces them, each with its own
    // price and clock; reach, mass and force are read off the rung of the caster.
    public static final MagicSkillDefinition TELEKINESIS = kinesis("telekinesis", 0, 1, 1, 1, 6, 6, 0, 0);
    public static final MagicSkillDefinition TELEKINESIS_2 = kinesis("telekinesis_2", 1, 1, 1, 1, 8, 6, 0, 0);
    public static final MagicSkillDefinition TELEKINESIS_3 = kinesis("telekinesis_3", 2, 1, 1, 1, 12, 8, 0, 0);
    public static final MagicSkillDefinition TELEKINESIS_4 = kinesis("telekinesis_4", 3, 1, 1, 1, 16, 8, 0, 0);
    public static final MagicSkillDefinition TELEKINESIS_5 = kinesis("telekinesis_5", 4, 1, 1, 1, 20, 10, 0, 0);
    public static final MagicSkillDefinition TELEKINESIS_CLENCH = kinesis("telekinesis_clench", 1, 8, 1, 1, 14, 40, 0, 0);
    public static final MagicSkillDefinition TELEKINESIS_CLAP = kinesis("telekinesis_clap", 2, 10, 1, 1, 20, 80, 0, 0);
    public static final MagicSkillDefinition TELEKINESIS_REPULSE = kinesis("telekinesis_repulse", 2, 0, 2, 8, 18, 100, 0, 2);
    public static final MagicSkillDefinition TELEKINESIS_UPROOT = kinesis("telekinesis_uproot", 3, 6, 1, 12, 50, 600, 0, 0);
    public static final MagicSkillDefinition TELEKINESIS_STILLNESS = kinesis("telekinesis_stillness", 3, 0, 1, 24, 60, 900, 120, 0);
    public static final MagicSkillDefinition TELEKINESIS_ASCENSION = kinesis("telekinesis_ascension", 4, 300, 1, 1, 240, 6000, 260, 0);
    // The extras: each its own skill, on its own row by power. Levitate and Bulwark are held.
    public static final MagicSkillDefinition TELEKINESIS_LEVITATE = kinesis("telekinesis_levitate", 0, 0, 0.18F, 1, 4, 20, 0, 0);
    public static final MagicSkillDefinition TELEKINESIS_DISARM = kinesis("telekinesis_disarm", 1, 0, 1, 1, 14, 200, 0, 0);

    public static final MagicSkillDefinition TELEKINESIS_BULWARK = kinesis("telekinesis_bulwark", 3, 8, 1.8F, 3, 50, 600, 200, 0);
    // The powers of the Hold wheel (KinesisHold), two to a Hold. Launch, Knock and Batter read damage as a
    // multiplier on the impact; the two drinks read it as what one body gives a second.
    public static final MagicSkillDefinition TELEKINESIS_LAUNCH = kinesis("telekinesis_launch", 0, 1, 1, 1, 8, 20, 0, 0);
    public static final MagicSkillDefinition TELEKINESIS_WHIRL = kinesis("telekinesis_whirl", 0, 3, 1, 1, 8, 40, 0, 0.6F);
    public static final MagicSkillDefinition TELEKINESIS_SHAKE = kinesis("telekinesis_shake", 0, 0, 1, 1, 6, 40, 60, 0);
    public static final MagicSkillDefinition TELEKINESIS_POUR = kinesis("telekinesis_pour", 2, 0, 1, 1, 14, 100, 0, 0);
    public static final MagicSkillDefinition TELEKINESIS_DRINK_LIFE = kinesis("telekinesis_drink_life", 1, 2, 1, 1, 6, 20, 0, 0);
    public static final MagicSkillDefinition TELEKINESIS_DRINK_MANA = kinesis("telekinesis_drink_mana", 1, 5, 1, 1, 2, 20, 0, 0);
    public static final MagicSkillDefinition TELEKINESIS_KNOCK = kinesis("telekinesis_knock", 2, 1, 1, 1, 12, 20, 0, 0);
    public static final MagicSkillDefinition TELEKINESIS_BATTER = kinesis("telekinesis_batter", 2, 1, 1, 1, 16, 50, 0, 1);
    // The Guard stance of the ready hands: the mana is the price of one hand at power 0 (GuardRule.mana), and
    // the clock is only a measure - what tuning makes of it, the hands' own clocks are made of as well.
    public static final MagicSkillDefinition TELEKINESIS_GUARD = kinesis("telekinesis_guard", 2, 0, 1, 1, 4, 80, 0, 0);
    // The Brawl stance, the same way: the price and the damage of one punch at Tier 1 (Brawl, Strike).
    public static final MagicSkillDefinition TELEKINESIS_BRAWL = kinesis("telekinesis_brawl", 0, 3, 1, 1, 2, 10, 0, 0.1F);

    // The Rend stance, the hands of Space (HandBond): one punch that leaves a crack (CrackService). The
    // duration is how long a crack stands, the speed and the size are the front's a third blow lets out of it.
    public static final MagicSkillDefinition REND_CRACK = kinesis("rend_crack", 4, 14, 1, 1, 4, 8, 400, 0.1F);
    // Both hands of it (TearService): the price and the clock are a slit's, and the rest are TearSize's. The size is
    // how wide a gate may go, the speed how fast it tears.
    public static final MagicSkillDefinition REND_TEAR = kinesis("rend_tear", 4, 0, 1, 1, 10, 20, 1400, 0);
    public static final MagicSkillDefinition REND_SHUT = kinesis("rend_shut", 4, 24, 1, 1, 20, 100, 0, 0);
    // The Rend Hold (RendPowers): what is held put away in a space of its own, and somewhere else at once.
    public static final MagicSkillDefinition REND_STOW = kinesis("rend_stow", 4, 0, 1, 1, 8, 20, 0, 0);
    public static final MagicSkillDefinition REND_FOLD = kinesis("rend_fold", 4, 0, 1, 1, 12, 40, 0, 0);

    // The Reap stance, the hands of Soul: one hand into one body (ReapService). The damage is a blow on the soul, the
    // size how far the hand goes, the duration how long a creature is without it.
    public static final MagicSkillDefinition REAP_PULL = kinesis("reap_pull", 4, 8, 1, 1, 8, 10, 160, 0);
    // Both hands, into their own wielder (SpiritService); the clock runs from coming home.
    public static final MagicSkillDefinition REAP_LEAVE = kinesis("reap_leave", 4, 0, 1, 1, 30, 400, 600, 0);
    // The Reap Hold (ReapPowers): the damage is the golem's, before what its size makes of it.
    public static final MagicSkillDefinition REAP_ANIMATE = kinesis("reap_animate", 4, 14, 1, 1, 45, 400, 1200, 0);
    public static final MagicSkillDefinition REAP_EXCHANGE = kinesis("reap_exchange", 4, 0, 1, 1, 40, 200, 1200, 0);

    // The Resound stance, the hands of Sound (ResoundService): a snap, whose clock is how soon its hand has another; the
    // wielder's Riff by hand, whose damage is how much louder it is; both hands, and with a sound between them, whose
    // price is a second's and whose clock is until the next.
    public static final MagicSkillDefinition RESOUND_SNAP = kinesis("resound_snap", 4, 7, 1, 1, 3, 7, 0, 0);
    public static final MagicSkillDefinition RESOUND_PERFORM = kinesis("resound_perform", 4, 1, 1, 1, 1, 0, 0, 0);
    public static final MagicSkillDefinition RESOUND_CLAP = kinesis("resound_clap", 4, 16, 1, 1, 16, 0, 0, 0);
    public static final MagicSkillDefinition RESOUND_FEEDBACK = kinesis("resound_feedback", 4, 70, 1, 1, 12, 100, 0, 0);
    // The Resound Hold (ResoundPowers).
    public static final MagicSkillDefinition RESOUND_FORK = kinesis("resound_fork", 4, 18, 1, 1, 24, 60, 40, 0);
    public static final MagicSkillDefinition RESOUND_SHATTER = kinesis("resound_shatter", 4, 40, 1, 1, 20, 100, 0, 0);

    // The Swordhand stance, the hands of a Sword Summoner (SwordhandService): a swing, worth so many swords of SwordMath.
    public static final MagicSkillDefinition SWORDHAND_CUT = kinesis("swordhand_cut", 0, 5, 1, 1, 4, 10, 0, 0.35F);
    public static final MagicSkillDefinition SWORDHAND_CATCH = kinesis("swordhand_catch", 1, 0, 1, 1, 12, 60, 0, 0.35F);
    public static final MagicSkillDefinition SWORDHAND_HOST = kinesis("swordhand_host", 2, 5, 1, 1, 40, 300, 200, 0);
    // All of them in one blade (LongCutEntity): the damage is what it makes of the last blow of One Blade, the price a second's,
    // the size how long it is, the speed how soon it is.
    public static final MagicSkillDefinition SWORDHAND_LONG_CUT = kinesis("swordhand_long_cut", 4, 20, 1, 1, 14, 400, 0, 1);
    // The Swordhand Hold (SteelPowers): the duration is how long what is drawn out of a creature lasts.
    public static final MagicSkillDefinition SWORDHAND_DRAW = kinesis("swordhand_draw", 1, 0, 1, 1, 18, 120, 1200, 0);
    public static final MagicSkillDefinition SWORDHAND_PINCUSHION = kinesis("swordhand_pincushion", 2, 6, 1, 1, 30, 160, 60, 0);

    // The Puppeteer stance, the hands of Mind (StringService): the damage is the least a tight string does to what runs
    // into it, the price that of one string.
    public static final MagicSkillDefinition PUPPET_STRING = kinesis("puppet_string", 4, 6, 1, 1, 2, 4, 0, 0);
    // A body worked on its strings (PuppetWork): the damage is the jerk's, the price what it costs to take it up
    // (and two thirds of it a second after), the clock the wait between one and the next.
    public static final MagicSkillDefinition PUPPET_WORK = kinesis("puppet_work", 4, 12, 1, 1, 6, 20, 0, 0);
    // The Puppeteer Hold (PuppetPowers): the duration is how long a hang holds, and a knot.
    public static final MagicSkillDefinition PUPPET_HANG = kinesis("puppet_hang", 4, 0, 1, 1, 14, 40, 200, 0);
    public static final MagicSkillDefinition PUPPET_KNOT = kinesis("puppet_knot", 4, 0, 1, 1, 10, 20, 400, 0);
    // Cat's Cradle (CradleEntity): the damage is what the web does to a body it goes through, all of its lines at once.
    public static final MagicSkillDefinition PUPPET_CRADLE = kinesis("puppet_cradle", 4, 25, 1, 1, 35, 120, 0, 0);
    // The Great Puppet (GreatPuppetEntity): the damage is a fist's, the price to raise it (and 8 a second it stands),
    // the duration how long it stands.
    public static final MagicSkillDefinition PUPPET_GIANT = kinesis("puppet_giant", 4, 38, 1, 1, 180, 3600, 400, 1);

    private static MagicSkillDefinition kinesis(String path, int tier, float damage, float speed, float size,
            int mana, int cooldown, int duration, float knockback) {
        return registerGraded(path, MagicSchool.KINESIS, MagicSkillType.BURST, tier, tier, 0,
                damage, speed, size, mana, cooldown, duration, knockback, 0, 0xD9CCFF);
    }

    /** The rungs, in climbing order. */
    public static List<MagicSkillDefinition> telekinesisRungs() {
        return List.of(TELEKINESIS, TELEKINESIS_2, TELEKINESIS_3, TELEKINESIS_4, TELEKINESIS_5);
    }

    /** Every gesture of the Telekinesis hand, in the order the rungs bring them. */
    public static List<MagicSkillDefinition> telekinesisModes() {
        return List.of(TELEKINESIS_LAUNCH, TELEKINESIS_WHIRL, TELEKINESIS_SHAKE, TELEKINESIS_BRAWL, TELEKINESIS_CLENCH, TELEKINESIS_DRINK_LIFE,
                TELEKINESIS_DRINK_MANA, TELEKINESIS_CLAP, TELEKINESIS_REPULSE, TELEKINESIS_POUR, TELEKINESIS_KNOCK,
                TELEKINESIS_BATTER, TELEKINESIS_GUARD, TELEKINESIS_UPROOT, TELEKINESIS_STILLNESS, TELEKINESIS_ASCENSION);
    }

    public static List<MagicSkillDefinition> telekinesisExtras() {
        return List.of(TELEKINESIS_LEVITATE, TELEKINESIS_DISARM, TELEKINESIS_BULWARK);
    }

    /** The hidden skills the hands gain by this. */
    public static List<MagicSkillDefinition> handSkills(com.efkrdnz.magical.magic.kinesis.HandBond bond) {
        return bond == null ? List.of() : byPaths(bond.skills());
    }

    /** Those of one wielder. */
    public static List<MagicSkillDefinition> handSkills(com.efkrdnz.magical.magic.kinesis.HandBonds bonds) {
        return byPaths(bonds.skills());
    }

    private static List<MagicSkillDefinition> byPaths(List<String> paths) {
        return paths.stream().map(path -> get(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, path))).toList();
    }

    /** All of them, whatever by. */
    public static List<MagicSkillDefinition> handSkills() {
        return java.util.Arrays.stream(com.efkrdnz.magical.magic.kinesis.HandBond.values())
                .flatMap(bond -> handSkills(bond).stream()).toList();
    }

    /** As many as {@link #kinesisSubSkills} can ever answer with, for what has to leave room for it. */
    public static List<MagicSkillDefinition> mostKinesisSubSkills() {
        return java.util.stream.Stream.concat(telekinesisModes().stream(), handSkills().stream()).toList();
    }

    /** Every hidden skill a rung stands for in the codex: its gestures, and what its wielder holds besides adds. */
    public static List<MagicSkillDefinition> kinesisSubSkills(ResourceLocation ladderId, com.efkrdnz.magical.magic.kinesis.HandBonds bonds) {
        List<MagicSkillDefinition> modes = kinesisModeDefinitions(ladderId);
        if (modes.isEmpty()) {
            return modes;
        }
        return java.util.stream.Stream.concat(modes.stream(),
                handSkills(bonds).stream()).toList();
    }

    /**
     * Every skill of the Esper line. The class is the only door: they are class rewards (no roll,
     * starter or tower reaches them), never Envied and never in {@code unlockall}, which would hand a
     * wielder five rungs of one ladder at once.
     */
    public static final Set<ResourceLocation> KINESIS_SKILLS = java.util.stream.Stream
            .of(telekinesisRungs(), telekinesisModes(), telekinesisExtras(), handSkills())
            .flatMap(List::stream).map(MagicSkillDefinition::id)
            .collect(java.util.stream.Collectors.toUnmodifiableSet());

    public static boolean isKinesis(ResourceLocation skillId) {
        return KINESIS_SKILLS.contains(skillId);
    }

    /**
     * The held skills of the line: the hand itself and the held extras. Named here rather than flagged
     * on a profile, as Insist and the Riff are: an explicit profile for a skill with a row of its own
     * needs an emblem of its own, and the atlas is spent. {@code GenericHoldInput} reads it to mirror
     * the key to the server.
     */
    public static boolean isHeldKinesis(ResourceLocation skillId) {
        return telekinesisRungs().stream().anyMatch(rung -> rung.id().equals(skillId))
                || TELEKINESIS_LEVITATE.id().equals(skillId) || TELEKINESIS_BULWARK.id().equals(skillId);
    }

    /** The gestures a ladder rung knows, as definitions; empty for anything that is not a rung. */
    public static List<MagicSkillDefinition> kinesisModeDefinitions(ResourceLocation ladderId) {
        if (!MagicalMod.MODID.equals(ladderId.getNamespace())) {
            return List.of();
        }
        return com.efkrdnz.magical.magic.kinesis.KinesisLadder.modesFor(ladderId.getPath()).stream()
                .map(path -> get(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, path)))
                .toList();
    }

    /**
     * The modes a wheel parent offers, in slice order: the Aegis's three or Gabriel's four. Empty for a
     * skill that is not a wheel parent. The one list the input,
     * the dispatcher, the unlock and the pyramid all read, so a slice index means the same mode on
     * both sides of the wire.
     */
    public static List<MagicSkillDefinition> wheelModes(ResourceLocation parentId) {
        if (parentId == null) {
            return List.of();
        }
        if (SOVEREIGN_AEGIS.id().equals(parentId)) {
            return sovereignAegisSubSkills();
        }
        if (GABRIEL.id().equals(parentId)) {
            return gabrielSubSkills();
        }
        return List.of();
    }
    public static final Set<ResourceLocation> COMMAND_ONLY_SKILLS = Set.of(TEN_THOUSAND_YEARS.id(), LAST_HOUR.id(),
            DOOM.id(), GENESIS.id(), DAWN.id(), SUNDER.id(), THE_DEEP.id(), BEFORE.id());
    public static final Set<ResourceLocation> CLASS_REWARD_SKILLS = withKinesis(
            java.util.stream.Stream.concat(telekinesisRungs().stream(), telekinesisExtras().stream()),
            HEATED_IRON.id(),
            DAWNHAMMER.id(),
            GILDED_CHAIN.id(),
            IRON_CHARGE.id(),
            SUNDER_GRIP.id(),
            BLOODSHOUT.id(),
            LIVING_BULWARK.id(),
            HAIL_VOLLEY.id(),
            SPIRIT_WOLF.id(),
            LEAD_SHOT.id(),
            ARCANE_GRASP.id(),
            ARCANUM_HARE.id(),
            LEECH_CUT.id(),
            SOMNOLENT_DRAUGHT.id(),
            CONTAGION.id(),
            UNSTABLE_COMPOUND.id(),
            ANVIL_FALL.id(),
            SIGIL_FORGE.id(),
            WAR_HORN.id(),
            SIGHT_LINE.id(),
            MANA_BLOOM.id(),
            VIAL_BREAK.id(),
            // The Sword Summoner's six. A class reward and nothing else: the hidden chain is
            // the only door, and being a class reward is what lets that chain open it.
            CALL_THE_BLADE.id(),
            SWORD_STANCE.id(),
            THE_KEEL.id(),
            LOOSE.id(),
            BELOW.id(),
            ONE_BLADE.id());

    /** {@code ids} plus the given kinesis definitions: the line's skills join a classifier set here. */
    private static Set<ResourceLocation> withKinesis(java.util.stream.Stream<MagicSkillDefinition> kinesis, ResourceLocation... ids) {
        return java.util.stream.Stream.concat(java.util.Arrays.stream(ids), kinesis.map(MagicSkillDefinition::id))
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }
    public static final Set<ResourceLocation> SIN_GIFTS = Set.of(VAULT_OF_AVARICE.id());

    public static final Set<ResourceLocation> SUB_SKILLS = withKinesis(mostKinesisSubSkills().stream(),
            AEGIS_ULTIMATE_PROTECTION.id(),
            AEGIS_SANCTUARY.id(),
            AEGIS_PERFECT_SEAL.id(),
            GABRIEL_ULTIMATE_PROTECTION.id(),
            GABRIEL_JUDGEMENT.id(),
            GABRIEL_PERFECT_SEAL.id(),
            GABRIEL_HOLY_FIELD.id(),
            BLACK_FLAMES_CAST.id(),
            BLACK_FLAMES_IMBUE.id(),
            BLACK_FLAMES_BRAND.id(),
            SINGULARITY.id(),
            DIMENSIONAL_GUILLOTINE.id(),
            SOUL_VALLEY.id());
    public static final Set<ResourceLocation> CREATED_SKILLS = Set.of(
            BLACK_FLAMES.id(),
            GABRIEL.id(),
            SCALDING_GEYSER.id(),
            DAWNWELL.id(),
            BLACK_ORRERY.id(),
            CINDER_CHARIOT.id(),
            FALLEN_SUN.id(),
            TOTAL_ECLIPSE.id(),
            TECTONIC_VERDICT.id(),
            EVENT_HORIZON.id(),
            EQUINOX.id(),
            CYCLONE.id(),
            SOULFIRE.id(),
            REQUIEM.id(),
            SOUL_LANTERN.id(),
            TIDEBOUND.id());
    /**
     * Every skill that can be handed to a player directly, which is not every skill there is.
     *
     * <p>Three kinds are withheld, and all three for the same reason: something else is the door. A
     * sub-skill arrives with its parent, a created skill is made at the Spell Creator, and an
     * authority's skills are what holding the authority <em>means</em> - they come with it and go
     * when it goes. {@code /magical unlockall} reads this set, and while the authorities were in it
     * the debug command was the cheapest way in the game to be a god and the authority itself was
     * decoration. {@code AuthorityGrantTest} pins the one route in.
     */
    public static final Set<ResourceLocation> ALL_SKILLS = SKILLS.keySet().stream()
            .filter(id -> !SUB_SKILLS.contains(id))
            .filter(id -> !CREATED_SKILLS.contains(id))
            .filter(id -> !AUTHORITY_SKILLS.contains(id))
            .filter(id -> !KINESIS_SKILLS.contains(id))
            .collect(java.util.stream.Collectors.toUnmodifiableSet());

    private MagicContent() {}

    private static MagicSkillDefinition register(String path, MagicSchool school, MagicSkillType type, int tier, int requiredLevel,
            float baseDamage, float baseSpeed, float baseSize, int baseManaCost, int baseCooldownTicks, int baseDurationTicks,
            float baseKnockback, int barrierRestore, int color) {
        return register(path, school, type, tier, requiredLevel, baseDamage, baseSpeed, baseSize, baseManaCost, baseCooldownTicks, baseDurationTicks,
                baseKnockback, barrierRestore, color, MagicAttribute.fromSchool(school));
    }

    private static MagicSkillDefinition register(String path, MagicSchool school, MagicSkillType type, int tier, int requiredLevel,
            float baseDamage, float baseSpeed, float baseSize, int baseManaCost, int baseCooldownTicks, int baseDurationTicks,
            float baseKnockback, int barrierRestore, int color, MagicAttribute attribute) {
        return registerGraded(path, school, type, tier, tier, requiredLevel, baseDamage, baseSpeed, baseSize, baseManaCost, baseCooldownTicks,
                baseDurationTicks, baseKnockback, barrierRestore, color, attribute);
    }

    /**
     * A skill whose look is not its tier: {@code grade} picks the circle, windup and feedback (see
     * {@link MagicSkillDefinition}), {@code tier} everything else.
     *
     * <p>Its own name rather than another {@code register} overload on purpose. An overload one
     * {@code int} longer would let a line that forgot its grade compile silently into "grade =
     * tier", and the tier shift is exactly the edit where that mistake shrinks a skill's visuals.
     */
    private static MagicSkillDefinition registerGraded(String path, MagicSchool school, MagicSkillType type, int tier, int grade, int requiredLevel,
            float baseDamage, float baseSpeed, float baseSize, int baseManaCost, int baseCooldownTicks, int baseDurationTicks,
            float baseKnockback, int barrierRestore, int color) {
        return registerGraded(path, school, type, tier, grade, requiredLevel, baseDamage, baseSpeed, baseSize, baseManaCost, baseCooldownTicks,
                baseDurationTicks, baseKnockback, barrierRestore, color, MagicAttribute.fromSchool(school));
    }

    private static MagicSkillDefinition registerGraded(String path, MagicSchool school, MagicSkillType type, int tier, int grade, int requiredLevel,
            float baseDamage, float baseSpeed, float baseSize, int baseManaCost, int baseCooldownTicks, int baseDurationTicks,
            float baseKnockback, int barrierRestore, int color, MagicAttribute attribute) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, path);
        MagicSkillDefinition definition = new MagicSkillDefinition(id, school, type, tier, grade, requiredLevel, baseDamage, baseSpeed, baseSize,
                baseManaCost, baseCooldownTicks, baseDurationTicks, baseKnockback, barrierRestore, color, attribute);
        SKILLS.put(id, definition);
        ORDERED_IDS.add(id);
        return definition;
    }

    public static MagicSkillDefinition get(ResourceLocation id) {
        return SKILLS.get(id);
    }

    public static List<MagicSkillDefinition> allSkills() {
        return SKILLS.values().stream().filter(skill -> !isSubSkill(skill.id())).toList();
    }

    public static List<MagicSkillDefinition> skillsForTier(int tier) {
        return SKILLS.values().stream().filter(skill -> skill.tier() == tier && !isSubSkill(skill.id())).toList();
    }


    public static List<MagicSkillDefinition> sovereignAegisSubSkills() {
        return List.of(AEGIS_ULTIMATE_PROTECTION, AEGIS_SANCTUARY, AEGIS_PERFECT_SEAL);
    }

    public static List<MagicSkillDefinition> gabrielSubSkills() {
        return List.of(GABRIEL_ULTIMATE_PROTECTION, GABRIEL_JUDGEMENT, GABRIEL_PERFECT_SEAL, GABRIEL_HOLY_FIELD);
    }

    public static List<MagicSkillDefinition> blackFlamesSubSkills() {
        return List.of(BLACK_FLAMES_CAST, BLACK_FLAMES_IMBUE, BLACK_FLAMES_BRAND);
    }

    public static List<MagicSkillDefinition> spatialArsenalSubSkills() {
        return List.of(SINGULARITY, DIMENSIONAL_GUILLOTINE);
    }

    public static List<MagicSkillDefinition> soulVowSubSkills() {
        return List.of(SOUL_VALLEY);
    }

    public static List<MagicSkillDefinition> authoritySkills() {
        return SKILLS.values().stream().filter(skill -> AUTHORITY_SKILLS.contains(skill.id())).toList();
    }

    public static List<ResourceLocation> orderedSkillIds() {
        return List.copyOf(ORDERED_IDS);
    }

    public static List<String> commandIds() {
        return ORDERED_IDS.stream().filter(id -> !isSubSkill(id) && !isCreatedSkill(id)).map(ResourceLocation::getPath).toList();
    }

    public static ResourceLocation skillIdByIndex(int index) {
        return ORDERED_IDS.get(Math.floorMod(index, ORDERED_IDS.size()));
    }

    public static int skillIndex(ResourceLocation id) {
        return ORDERED_IDS.indexOf(id);
    }

    public static int maxTier() {
        return SKILLS.values().stream().filter(MagicContent::hasOwnRow).mapToInt(MagicSkillDefinition::tier).max().orElse(0);
    }

    public static int minTier() {
        return SKILLS.values().stream().filter(MagicContent::hasOwnRow).mapToInt(MagicSkillDefinition::tier).min().orElse(0);
    }

    /**
     * True for a skill the pyramid gives a row of its own. The Authority family is drawn as one
     * row of its own below every school, and a sub-skill rides its parent, so neither widens the
     * span of rows: counting them used to push the deepest row past the last school layer.
     */
    private static boolean hasOwnRow(MagicSkillDefinition skill) {
        return !isAuthoritySkill(skill.id()) && !isSubSkill(skill.id());
    }

    public static boolean isAuthoritySkill(ResourceLocation skillId) {
        return AUTHORITY_SKILLS.contains(skillId);
    }

    public static boolean isClassRewardSkill(ResourceLocation skillId) {
        return CLASS_REWARD_SKILLS.contains(skillId);
    }

    /**
     * A sin's gift rather than a school's skill: it rides the layer of its attribute, not of its
     * school, so Greed's vault sits with the Dark row instead of taking a layer a school needs.
     */
    public static boolean isSinGift(ResourceLocation skillId) {
        return SIN_GIFTS.contains(skillId);
    }

    public static boolean isSubSkill(ResourceLocation skillId) {
        return SUB_SKILLS.contains(skillId);
    }

    public static boolean isCommandOnly(ResourceLocation skillId) {
        return COMMAND_ONLY_SKILLS.contains(skillId);
    }

    /**
     * Whether Envy may awaken a skill a body was hurt by. Never a created skill, a sub-skill or a
     * command-only one, and never the catastrophe row: the guard used to be {@code tier >= 5}, written
     * before the tier shift, and let Envy hand out Event Horizon, the Meridian, Cyclone and Gabriel.
     */
    public static boolean envyMayAwaken(MagicSkillDefinition definition) {
        return !isCreatedSkill(definition.id())
                && !isSubSkill(definition.id())
                && !isCommandOnly(definition.id())
                && !isKinesis(definition.id())
                && definition.tier() <com.efkrdnz.magical.magic.visual.name.SkillNames.LETTERED_TIER;
    }

    public static boolean isCreatedSkill(ResourceLocation skillId) {
        return CREATED_SKILLS.contains(skillId);
    }

    public static ResourceLocation randomProficiencyReward(Set<ResourceLocation> alreadyUnlocked, RandomSource random) {
        List<Integer> tiers = new ArrayList<>();
        List<Integer> weights = new ArrayList<>();
        int totalWeight = 0;
        for (int tier = 0; tier <= maxTier(); tier++) {
            int currentTier = tier;
            boolean hasCandidate = SKILLS.values().stream()
                    .anyMatch(skill -> skill.tier() == currentTier && rewardCandidate(skill, alreadyUnlocked));
            if (!hasCandidate) {
                continue;
            }
            int weight = TierTables.rewardWeight(tier);
            tiers.add(tier);
            weights.add(weight);
            totalWeight += weight;
        }
        if (tiers.isEmpty()) {
            return null;
        }

        int roll = random.nextInt(totalWeight);
        int selectedTier = tiers.getLast();
        for (int i = 0; i < tiers.size(); i++) {
            roll -= weights.get(i);
            if (roll < 0) {
                selectedTier = tiers.get(i);
                break;
            }
        }

        int finalTier = selectedTier;
        List<MagicSkillDefinition> candidates = SKILLS.values().stream()
                .filter(skill -> skill.tier() == finalTier && rewardCandidate(skill, alreadyUnlocked))
                .toList();
        return candidates.get(random.nextInt(candidates.size())).id();
    }

    /** A skill a level-up may roll: not the starter, an authority's, a class's, a sub-skill, a created or a command-only one. */
    private static boolean rewardCandidate(MagicSkillDefinition skill, Set<ResourceLocation> alreadyUnlocked) {
        return !STARTER_SKILL.equals(skill.id())
                && !isAuthoritySkill(skill.id())
                && !isClassRewardSkill(skill.id())
                && !isSubSkill(skill.id())
                && !isCreatedSkill(skill.id())
                && !isCommandOnly(skill.id())
                && !alreadyUnlocked.contains(skill.id());
    }

    public static ResourceLocation randomStarterBonusSkill(Set<ResourceLocation> alreadyUnlocked, RandomSource random) {
        boolean lucky = random.nextFloat() < STARTER_LUCKY_CHANCE;
        ResourceLocation selected = lucky
                ? weightedStarterSkill(alreadyUnlocked, random, STARTER_LUCKY_TIER, true)
                : weightedStarterSkill(alreadyUnlocked, random, STARTER_NORMAL_TIER, false);
        return selected != null ? selected : weightedStarterSkill(alreadyUnlocked, random, STARTER_NORMAL_TIER, false);
    }

    private static ResourceLocation weightedStarterSkill(Set<ResourceLocation> alreadyUnlocked, RandomSource random, int tier, boolean includeLuckySpaceWalker) {
        List<StarterSkillWeight> weights = new ArrayList<>();
        for (MagicSkillDefinition skill : SKILLS.values()) {
            if (skill.tier() == tier && isStarterBonusCandidate(skill.id(), alreadyUnlocked)) {
                weights.add(new StarterSkillWeight(skill.id(), 1));
            }
        }
        if (includeLuckySpaceWalker && isStarterBonusCandidate(SPACE_WALKER.id(), alreadyUnlocked)) {
            weights.add(new StarterSkillWeight(SPACE_WALKER.id(), STARTER_SPACE_WALKER_LUCKY_WEIGHT));
        }
        int totalWeight = weights.stream().mapToInt(StarterSkillWeight::weight).sum();
        if (totalWeight <= 0) {
            return null;
        }
        int roll = random.nextInt(totalWeight);
        for (StarterSkillWeight weight : weights) {
            roll -= weight.weight();
            if (roll < 0) {
                return weight.skillId();
            }
        }
        return weights.getLast().skillId();
    }

    private static boolean isStarterBonusCandidate(ResourceLocation skillId, Set<ResourceLocation> alreadyUnlocked) {
        return !STARTER_SKILL.equals(skillId)
                && !isAuthoritySkill(skillId)
                && !isClassRewardSkill(skillId)
                && !isSubSkill(skillId)
                && !isCreatedSkill(skillId)
                && !isCommandOnly(skillId)
                && !alreadyUnlocked.contains(skillId);
    }

    public static int levelForXp(int xp) {
        if (xp >= 480) {
            if (xp >= 720) {
                return 5;
            }
            return 4;
        }
        if (xp >= 300) {
            return 3;
        }
        if (xp >= 170) {
            return 2;
        }
        if (xp >= 70) {
            return 1;
        }
        return 0;
    }

    public static int xpIntoLevel(int xp) {
        int level = levelForXp(xp);
        return xp - requiredXpForLevel(level);
    }

    public static int xpForNextLevel(int xp) {
        int level = levelForXp(xp);
        int next = requiredXpForLevel(Math.min(5, level + 1));
        if (next <= xp) {
            return 0;
        }
        return next - xp;
    }

    public static int requiredXpForLevel(int level) {
        return switch (level) {
            case 5 -> 720;
            case 4 -> 480;
            case 3 -> 300;
            case 2 -> 170;
            case 1 -> 70;
            default -> 0;
        };
    }

    private record StarterSkillWeight(ResourceLocation skillId, int weight) {}
}
