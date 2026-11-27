package com.efkrdnz.magical.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.visual.MagicVisualContent;
import com.efkrdnz.magical.magic.visual.VisualProfiles;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.SharedConstants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The tier shift, skill by skill.
 *
 * <p>Today's whole roster sits on Tiers 1-3 and Tiers 4-5 are kept for what comes next: Judgement,
 * Sovereign Aegis and Space Walker on Tier 4, Gabriel alone on Tier 5. The grade is the tier each skill had
 * before, and it is what keeps every circle the size it was. Tiers here are code tiers, shown + 1.
 */
class TierShiftTest {

    /** Code tier then grade, for every skill above the line - sub-skills included. */
    private static final Map<String, int[]> SHIFT = new LinkedHashMap<>();

    static {
        shift(4, 4, "gabriel", "gabriel_ultimate_protection", "gabriel_judgement", "gabriel_perfect_seal", "gabriel_holy_field", "event_horizon", "equinox", "cyclone",
                "ten_thousand_years", "last_hour");
        shift(3, 4, "judgement", "sovereign_aegis", "space_walker", "aegis_ultimate_protection", "aegis_sanctuary", "aegis_perfect_seal");
        shift(2, 4, "echoes_of_passage", "circle_arsenal", "crucible", "leviathan_coil", "heavens_gaze", "fallen_firmament",
                "diaspora", "fallen_sun", "total_eclipse", "tectonic_verdict");
        shift(1, 3, "puppet_sigil", "ash_effigy", "deluge_jet", "prism_cascade", "purification",
                "divine_divider", "gullet_of_the_deep", "crease_fold", "gilded_chain", "arcanum_hare", "unstable_compound",
                "anvil_fall", "black_orrery", "cinder_chariot");
        shift(0, 2, "arcane_exile", "magma_vent", "ice_rampart", "cleansing_ray", "antithesis", "rigid_frame", "dawnhammer",
                "bloodshout", "living_bulwark", "spirit_wolf", "lead_shot", "leech_cut", "contagion", "sigil_forge", "war_horn",
                "sight_line", "mana_bloom", "vial_break", "scalding_geyser", "dawnwell");
        shift(0, 1, "retrograde", "wildfire", "flare_ring", "drowning_bell", "revelation", "gravemoons", "compression",
                "sunder_grip", "hail_volley", "arcane_grasp");
        shift(0, 0, "arcane_snap", "lodestone", "smokestack", "slag_roller", "rip_current", "rime_snap", "glint",
                "lantern_brand", "hollow_maw", "hushwing", "transposition", "shortreach", "heated_iron", "iron_charge",
                "somnolent_draught");
        // The Esper line, registered after the shift at its own tiers, so its grade is its tier. One
        // signature skill per row (five rungs), its wheel's modes at the rung that brings them, and
        // the "Telekinesis: X" extras by power.
        shift(4, 4, "telekinesis_5", "telekinesis_ascension", "rend_crack", "rend_tear", "rend_shut", "rend_stow", "rend_fold",
                "reap_pull", "reap_leave", "reap_animate", "reap_exchange",
                "resound_snap", "resound_perform", "resound_clap", "resound_feedback", "resound_fork", "resound_shatter", "swordhand_long_cut",
                "puppet_string", "puppet_work", "puppet_hang", "puppet_knot", "puppet_cradle", "puppet_giant", "brawl_mayhem");
        shift(3, 3, "telekinesis_4", "telekinesis_uproot", "telekinesis_stillness", "telekinesis_bulwark");
        shift(2, 2, "telekinesis_3", "telekinesis_clap", "telekinesis_repulse", "telekinesis_guard",
                "telekinesis_pour", "telekinesis_knock", "telekinesis_batter", "swordhand_host", "swordhand_pincushion");
        shift(1, 1, "telekinesis_2", "telekinesis_clench", "telekinesis_disarm", "telekinesis_drink_life", "telekinesis_drink_mana", "swordhand_catch",
                "swordhand_draw");
        shift(0, 0, "telekinesis", "telekinesis_levitate", "telekinesis_launch", "telekinesis_whirl", "telekinesis_shake", "telekinesis_brawl",
                "swordhand_cut");
    }

    private static void shift(int tier, int grade, String... paths) {
        for (String path : paths) {
            SHIFT.put(path, new int[] {tier, grade});
        }
    }

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void everySkillAboveTheLineSitsWhereTheShiftPutItAndKeepsItsGrade() {
        for (Map.Entry<String, int[]> entry : SHIFT.entrySet()) {
            MagicSkillDefinition skill = MagicContent.get(ResourceLocation.fromNamespaceAndPath("magical", entry.getKey()));
            assertNotNull(skill, entry.getKey() + " is not registered");
            assertEquals(entry.getValue()[0], skill.tier(), entry.getKey() + " tier");
            assertEquals(entry.getValue()[1], skill.grade(), entry.getKey() + " grade");
        }
        Set<String> aboveTheLine = MagicContent.orderedSkillIds().stream()
                .map(MagicContent::get)
                .filter(skill -> skill.tier() >= 0)
                .map(skill -> skill.id().getPath())
                .collect(Collectors.toSet());
        assertEquals(SHIFT.keySet(), aboveTheLine,
                "a skill above the line that is not in this table was registered without a decision about its tier and grade");
    }

    @Test
    void nothingBelowTheLineMoved() {
        for (ResourceLocation id : MagicContent.orderedSkillIds()) {
            MagicSkillDefinition skill = MagicContent.get(id);
            if (skill.tier() < 0 && skill.tier() != MagicContent.PRIMORDIAL_LAYER) {
                assertEquals(skill.tier(), skill.grade(), id + " is forbidden or Authority magic and keeps its own look");
            }
        }
    }

    @Test
    void theRowsAreTheRosterOnTheFirstThreeAndAlmostNothingAbove() {
        // The roster plus the Esper line's own: Telekinesis and Levitate on Tier 1, a rung and an
        // extra on Tier 2, a rung on Tier 3, a rung and Bulwark on Tier 4, the last rung on Tier 5.
        assertEquals(45 + 2, MagicContent.skillsForTier(0).size(), "Tier 1");
        assertEquals(14 + 2, MagicContent.skillsForTier(1).size(), "Tier 2");
        assertEquals(10 + 1, MagicContent.skillsForTier(2).size(), "Tier 3");
        assertEquals(Set.of(MagicContent.JUDGEMENT, MagicContent.SOVEREIGN_AEGIS, MagicContent.SPACE_WALKER,
                MagicContent.TELEKINESIS_4, MagicContent.TELEKINESIS_BULWARK), Set.copyOf(MagicContent.skillsForTier(3)), "Tier 4");
        assertEquals(Set.of(MagicContent.GABRIEL, MagicContent.EVENT_HORIZON, MagicContent.EQUINOX, MagicContent.CYCLONE,
                MagicContent.TEN_THOUSAND_YEARS, MagicContent.LAST_HOUR, MagicContent.TELEKINESIS_5),
                Set.copyOf(MagicContent.skillsForTier(4)), "Tier 5");
        assertEquals(4, MagicContent.maxTier(), "Gabriel still holds the top row open");
    }

    @Test
    void theLookFollowsTheGradeNotTheTier() {
        MagicVisualContent.init();
        for (ResourceLocation id : MagicContent.orderedSkillIds()) {
            MagicSkillDefinition skill = MagicContent.get(id);
            if (skill.tier() < 0 || MagicContent.isSubSkill(id)) {
                continue;
            }
            assertEquals(skill.grade(), VisualProfiles.of(skill).tier().tier(), id + " draws at the wrong escalation");
        }
        assertTrue(VisualProfiles.hardProblems().isEmpty(), "validation must read the grade: " + VisualProfiles.hardProblems());
    }
}
