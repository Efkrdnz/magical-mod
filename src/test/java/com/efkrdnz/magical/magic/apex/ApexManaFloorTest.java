package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.MagicSkillTuning;
import org.junit.jupiter.api.Test;

/** Efficiency still pays on a catastrophe, but never brings it inside the default pool. */
class ApexManaFloorTest {
    private static final MagicSkillTuning THRIFT = new MagicSkillTuning(0, 0, 0, 0, MagicSkillTuning.ABSOLUTE_MAX);
    /** The default of the maxMana config line. */
    private static final int DEFAULT_POOL = 100;

    @Test
    void theThreeCatastrophesStopAtSixTenthsOfTheirPrice() {
        assertEquals(144, MagicContent.EQUINOX.resolve(THRIFT).manaCost());
        assertEquals(156, MagicContent.EVENT_HORIZON.resolve(THRIFT).manaCost());
        assertEquals(132, MagicContent.GABRIEL_JUDGEMENT.resolve(THRIFT).manaCost());
        assertEquals(150, MagicContent.TEN_THOUSAND_YEARS.resolve(THRIFT).manaCost());
        assertEquals(138, MagicContent.LAST_HOUR.resolve(THRIFT).manaCost());
    }

    @Test
    void efficiencyStillPaysAboveTheFloor() {
        int full = MagicContent.EQUINOX.resolve(MagicSkillTuning.DEFAULT).manaCost();
        int three = MagicContent.EQUINOX.resolve(new MagicSkillTuning(0, 0, 0, 0, 3)).manaCost();
        assertEquals(240, full);
        assertTrue(three < full, "three points of efficiency bought nothing");
    }

    @Test
    void noFlooredCatastropheFitsTheDefaultPool() {
        assertTrue(MagicContent.GABRIEL_JUDGEMENT.resolve(THRIFT).manaCost() > DEFAULT_POOL);
    }

    @Test
    void anOrdinarySkillKeepsTheQuarterFloor() {
        MagicSkillDefinition ordinary = MagicContent.allSkills().stream()
                .filter(s -> s.tier() == 0 && s.baseManaCost() >= 20).findFirst().orElseThrow();
        int cost = ordinary.resolve(THRIFT).manaCost();
        assertTrue(cost < Math.round(ordinary.baseManaCost() * 0.6F), ordinary.id() + " was floored like a catastrophe: " + cost);
    }
}
