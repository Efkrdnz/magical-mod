package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.MagicSkillTuning;
import org.junit.jupiter.api.Test;

class ApexScaleTest {
    /** The size factor the generic stat line gives a number of points. */
    private static double points(int size) {
        return 1.0D + size * 0.18D;
    }

    @Test
    void sizePointsMoveTheRadiusAsTheSquareRootAndStopAtBothEnds() {
        assertEquals(100, Math.round(ApexScale.radius(100, points(0))));
        assertEquals(124, Math.round(ApexScale.radius(100, points(3))));
        assertEquals(138, Math.round(ApexScale.radius(100, points(5))));
        assertEquals(150, Math.round(ApexScale.radius(100, points(8))));
        assertEquals(150, Math.round(ApexScale.radius(100, points(11))));
        assertEquals(68, Math.round(ApexScale.radius(100, points(-3))));
        assertEquals(60, Math.round(ApexScale.radius(100, 0.1D)));
    }

    @Test
    void speedPointsMoveTheTempoWithinItsBounds() {
        assertEquals(1.0D, ApexScale.tempo(0), 1e-9);
        assertEquals(1.51D, ApexScale.tempo(3), 1e-9);
        assertEquals(1.6D, ApexScale.tempo(11), 1e-9);
        assertEquals(0.6D, ApexScale.tempo(-5), 1e-9);
    }

    @Test
    void editCapsFollowTheAreaAndNeverPassTheCeiling() {
        assertEquals(14000, ApexScale.editCap(14000, 100, 100));
        assertEquals(5040, ApexScale.editCap(14000, 60, 100));
        assertEquals(ApexScale.EDIT_CEILING, ApexScale.editCap(14000, 150, 100));
    }

    @Test
    void theSizeFactorIsReadAgainstTheBase() {
        assertEquals(1.0D, ApexScale.sizeFactor(3.4D, 3.4D), 1e-9);
        assertEquals(1.0D, ApexScale.sizeFactor(5.0D, 0.0D), 1e-9);
        // the resolver number at three points
        MagicSkillDefinition equinox = MagicContent.EQUINOX;
        float size = equinox.resolve(new MagicSkillTuning(0, 0, 3, 0, 0)).size();
        assertEquals(points(3), ApexScale.sizeFactor(size, equinox.baseSize()), 1e-6);
    }

    @Test
    void theApexFloorIsSixTenths() {
        assertEquals(0.6F, MagicSkillDefinition.APEX_COST_FLOOR);
    }
}
