package com.efkrdnz.magical.magic.physics;

import static com.efkrdnz.magical.magic.physics.SpellNature.*;

import com.efkrdnz.magical.magic.MagicSchool;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Which natures each skill has: a default per school, and a written exception wherever a skill is
 * something other than its school (a Fire skill that is a dropped anvil, a Light skill that is a horn).
 * Pure: the caller passes the path and the school, so a test can read every skill without a registry.
 */
public final class SpellNatures {
    private static final Map<String, Integer> EXCEPTIONS = new HashMap<>();
    /** Arcane is force by default; these Arcane skills are not physical at all. */
    private static final Set<String> ARCANE_MYTHIC = Set.of("retrograde", "echoes_of_passage", "puppet_sigil",
            "arcane_exile", "mana_bloom", "living_bulwark", "last_hour", "causal_anchor", "causal_board", "decree",
            "recompense", "suspend", "daydream", "unveil", "insist", "lull", "grimoire", "incantation_1", "incantation_2",
            "incantation_3", "incantation_4", "create_subspace", "manipulate_space", "score");

    static {
        // Fire that is not a fire.
        put("anvil_fall", KINETIC, FALLING, HEAT);
        put("bloodshout", SOUND);
        put("equinox", RADIANT, COLD);
        put("fallen_sun", PLASMA, FALLING);
        put("heated_iron", HEAT, KINETIC);
        put("magma_vent", HEAT, GROUNDED);
        put("slag_roller", HEAT, KINETIC, GROUNDED);
        put("smokestack", COMBUSTION);
        // Water.
        put("cyclone", WIND);
        put("scalding_geyser", LIQUID, HEAT);
        put("drowning_bell", SOUND, LIQUID);
        put("leviathan_coil", LIQUID, KINETIC);
        put("deluge_jet", LIQUID, KINETIC);
        put("hail_volley", COLD, KINETIC);
        put("ice_rampart", COLD, KINETIC);
        put("rime_snap", COLD, KINETIC);
        put("spirit_wolf", MYTHIC);
        // Light.
        put("war_horn", SOUND, WIND);
        put("dawnhammer", RADIANT, KINETIC);
        put("gilded_chain", RADIANT, KINETIC);
        put("unstable_compound", LIQUID, COMBUSTION);
        for (String ward : new String[] {"aegis_perfect_seal", "aegis_sanctuary", "aegis_ultimate_protection",
                "sovereign_aegis", "gabriel", "gabriel_holy_field", "gabriel_perfect_seal", "gabriel_ultimate_protection"}) {
            put(ward, MYTHIC);
        }
        // Spatial and Void skills that are mass rather than space.
        put("lead_shot", KINETIC);
        put("tectonic_verdict", KINETIC, GROUNDED);
        put("fallen_firmament", KINETIC, FALLING);
        put("gravemoons", KINETIC, FALLING);
        // Eldritch flesh, except the two that are only looked at or worn; Blood, except the pact.
        put("unblinking_eye", MYTHIC);
        put("skin_of_the_deep", MYTHIC);
        put("blood_sacrifice", MYTHIC);
        // Sound.
        put("song", SOUND);
        put("riff", SOUND);
        // Primordial.
        put("doom", KINETIC, FALLING);
        put("genesis", KINETIC, GROUNDED);
        put("dawn", HEAT);
        put("sunder", KINETIC, GROUNDED, COMBUSTION);
        put("the_deep", LIQUID);
        put("before", MYTHIC);
        put("ten_thousand_years", MYTHIC);
        // The hands of Space: a law of space does not answer to another.
        put("rend_crack", MYTHIC);
        put("rend_tear", MYTHIC);
        put("rend_shut", MYTHIC);
        put("rend_stow", MYTHIC);
        put("rend_fold", MYTHIC);
        // The hands of Soul: there is nothing of a soul for a law of matter to hold.
        put("reap_pull", MYTHIC);
        put("reap_leave", MYTHIC);
        put("reap_animate", MYTHIC);
        put("reap_exchange", MYTHIC);
        put("resound_snap", SOUND);
        put("resound_perform", SOUND);
        put("resound_clap", SOUND);
        put("resound_feedback", SOUND);
        put("resound_fork", SOUND);
        put("resound_shatter", SOUND);
    }

    private SpellNatures() {}

    private static void put(String path, SpellNature... natures) {
        EXCEPTIONS.put(path, SpellNature.mask(natures));
    }

    /**
     * The natures of a skill, or of one of its perks: a perk only changes the answer where it changes
     * what the skill is - the Black Sun is not heat.
     */
    public static int of(String path, MagicSchool school, String perk) {
        if ("dawn".equals(path) && "black_sun".equals(perk)) {
            return MYTHIC.bit();
        }
        if (path.startsWith("black_flames")) {
            return MYTHIC.bit();
        }
        Integer exception = EXCEPTIONS.get(path);
        if (exception != null) {
            return exception;
        }
        if (school == MagicSchool.ARCANE && ARCANE_MYTHIC.contains(path)) {
            return MYTHIC.bit();
        }
        return byDefault(school);
    }

    /** Every path given an exception or named mythic, for the test that holds each to a real skill. */
    static Set<String> named() {
        Set<String> all = new java.util.HashSet<>(EXCEPTIONS.keySet());
        all.addAll(ARCANE_MYTHIC);
        return all;
    }

    public static int of(String path, MagicSchool school) {
        return of(path, school, "");
    }

    static int byDefault(MagicSchool school) {
        return switch (school) {
            case FIRE -> mask(COMBUSTION, HEAT);
            case WATER, BLOOD -> LIQUID.bit();
            case LIGHT -> RADIANT.bit();
            case ARCANE, SWORD, ELDRITCH, KINESIS -> KINETIC.bit();
            case PRIMORDIAL -> mask(KINETIC, GROUNDED);
            case SPATIAL, SOUL, VOID, DARK, CHAOS -> MYTHIC.bit();
        };
    }
}
