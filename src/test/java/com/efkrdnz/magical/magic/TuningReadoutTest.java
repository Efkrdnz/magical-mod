package com.efkrdnz.magical.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The effective-value column: what the points spent actually reach, from the functions the casts call. */
class TuningReadoutTest {
    private static String read(MagicSkillDefinition skill, MagicSkillTuning tuning, MagicTuningStat stat) {
        return TuningReadout.value(skill, tuning, stat);
    }

    @Test
    void judgementReadsItsVerdictItsRadiusItsTimeAndItsPrice() {
        MagicSkillTuning none = MagicSkillTuning.DEFAULT;
        assertEquals("320", read(MagicContent.GABRIEL_JUDGEMENT, none, MagicTuningStat.DAMAGE));
        assertEquals("100 m", read(MagicContent.GABRIEL_JUDGEMENT, none, MagicTuningStat.SIZE));
        assertEquals("3.0 s", read(MagicContent.GABRIEL_JUDGEMENT, none, MagicTuningStat.SPEED));
        assertEquals("220 mana", read(MagicContent.GABRIEL_JUDGEMENT, none, MagicTuningStat.EFFICIENCY));
        assertEquals("124 m", read(MagicContent.GABRIEL_JUDGEMENT, new MagicSkillTuning(0, 0, 3, 0, 0), MagicTuningStat.SIZE));
        // three tempo points shorten the Verdict to 40 ticks
        assertEquals("2.0 s", read(MagicContent.GABRIEL_JUDGEMENT, new MagicSkillTuning(0, 3, 0, 0, 0), MagicTuningStat.SPEED));
    }

    @Test
    void theWellAndTheMeridianReadTheirOwnNumbers() {
        MagicSkillTuning none = MagicSkillTuning.DEFAULT;
        assertEquals("0.080/t", read(MagicContent.EVENT_HORIZON, none, MagicTuningStat.SPEED));
        assertEquals("312", read(MagicContent.EVENT_HORIZON, none, MagicTuningStat.DAMAGE));
        assertEquals("100 m", read(MagicContent.EVENT_HORIZON, none, MagicTuningStat.SIZE));
        assertEquals("5.0", read(MagicContent.EQUINOX, none, MagicTuningStat.DAMAGE));
        assertEquals("12.0 s", read(MagicContent.EQUINOX, none, MagicTuningStat.SPEED));
        assertEquals("240 mana", read(MagicContent.EQUINOX, none, MagicTuningStat.EFFICIENCY));
    }

    @Test
    void theAgesAndTheHourReadTheirOwnNumbers() {
        MagicSkillTuning none = MagicSkillTuning.DEFAULT;
        assertEquals("19", read(MagicContent.TEN_THOUSAND_YEARS, none, MagicTuningStat.DAMAGE));
        assertEquals("4.0 m/s", read(MagicContent.TEN_THOUSAND_YEARS, none, MagicTuningStat.SPEED));
        assertEquals("100 m", read(MagicContent.TEN_THOUSAND_YEARS, none, MagicTuningStat.SIZE));
        assertEquals("250 mana", read(MagicContent.TEN_THOUSAND_YEARS, none, MagicTuningStat.EFFICIENCY));
        assertEquals("100", read(MagicContent.LAST_HOUR, none, MagicTuningStat.DAMAGE));
        assertEquals("12.0 s", read(MagicContent.LAST_HOUR, none, MagicTuningStat.SPEED));
        assertEquals("100 m", read(MagicContent.LAST_HOUR, none, MagicTuningStat.SIZE));
        // the front never outruns a sprint, however much tempo is bought
        assertEquals("5.2 m/s", read(MagicContent.TEN_THOUSAND_YEARS, new MagicSkillTuning(0, 6, 0, 0, 0), MagicTuningStat.SPEED));
    }

    @Test
    void theCycloneReadsItsShearItsChargeAndItsPrice() {
        MagicSkillTuning none = MagicSkillTuning.DEFAULT;
        assertEquals("24 m x1.00", read(MagicContent.CYCLONE, none, MagicTuningStat.DAMAGE));
        assertEquals("7.0 s", read(MagicContent.CYCLONE, none, MagicTuningStat.SPEED));
        assertEquals("280 mana", read(MagicContent.CYCLONE, none, MagicTuningStat.EFFICIENCY));
        // three Speed points shorten the forming; Power widens the shear
        assertEquals("4.7 s", read(MagicContent.CYCLONE, new MagicSkillTuning(0, 3, 0, 0, 0), MagicTuningStat.SPEED));
        assertTrue(read(MagicContent.CYCLONE, new MagicSkillTuning(3, 0, 0, 0, 0), MagicTuningStat.DAMAGE).startsWith("36 m"));
    }

    @Test
    void anOrdinarySkillReadsItsResolvedStats() {
        MagicSkillDefinition skill = MagicContent.allSkills().stream().filter(s -> s.tier() == 0 && s.baseDamage() > 0).findFirst().orElseThrow();
        MagicSkillResolvedStats stats = skill.resolve(MagicSkillTuning.DEFAULT);
        assertEquals(String.format(java.util.Locale.ROOT, "%.1f", stats.damage()), read(skill, MagicSkillTuning.DEFAULT, MagicTuningStat.DAMAGE));
        assertEquals(stats.manaCost() + " mana", read(skill, MagicSkillTuning.DEFAULT, MagicTuningStat.EFFICIENCY));
    }
}
