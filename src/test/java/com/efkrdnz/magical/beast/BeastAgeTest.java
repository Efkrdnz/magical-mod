package com.efkrdnz.magical.beast;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BeastAgeTest {
    private static final double EPS = 1e-9;

    @Test
    void thePrimeIsTheRankAsWritten() {
        BeastAge p = BeastAge.PRIME;
        assertEquals(1.0, p.speed(), EPS);
        assertEquals(1.0, p.physicalHit(), EPS);
        assertEquals(1.0, p.spellHit(), EPS);
        assertEquals(1.0, p.size(), EPS);
        assertEquals(1.0, p.healthFactor(0.35), EPS);
        assertNull(p.langKey(), "a Prime has no word before its name");
    }

    @Test
    void theYoungLeanOnTheBodyAndTheOldOnTheRule() {
        assertTrue(BeastAge.YEARLING.speed() > 1 && BeastAge.GRIZZLED.speed() < 1);
        assertTrue(BeastAge.YEARLING.physicalRate() > 1 && BeastAge.YEARLING.spellRate() < 1);
        assertTrue(BeastAge.GRIZZLED.physicalRate() < 1 && BeastAge.GRIZZLED.spellRate() > 1);
        assertTrue(BeastAge.YEARLING.size() < 1 && BeastAge.GRIZZLED.size() > 1);
    }

    @Test
    void everyAgeIsExactlyAsDangerousAsThePrime() {
        for (BeastAge age : BeastAge.values()) {
            for (int i = 0; i <= 20; i++) {
                double s = i / 20.0;
                assertEquals(1.0, age.healthFactor(s) * age.damageRate(s), EPS, age + " at share " + s);
            }
        }
    }

    @Test
    void healthMovesWithTheBeastsNature() {
        // the spec's worked numbers: a wolf is a third body, a bear three quarters
        assertEquals(1.0532, BeastAge.YEARLING.healthFactor(0.35), 1e-4);
        assertEquals(0.9083, BeastAge.GRIZZLED.healthFactor(0.35), 1e-4);
        assertEquals(1.1124, BeastAge.GRIZZLED.healthFactor(0.75), 1e-4, "an old bear keeps more hide");
        assertEquals(0.8684, BeastAge.YEARLING.healthFactor(0.75), 1e-4);
    }

    @Test
    void agesAreReadByNameAndAnythingElseIsPrime() {
        assertEquals(BeastAge.GRIZZLED, BeastAge.of("grizzled"));
        assertEquals(BeastAge.YEARLING, BeastAge.of(" Yearling "));
        assertEquals(BeastAge.PRIME, BeastAge.of(null));
        assertEquals(BeastAge.PRIME, BeastAge.of("ancient"));
        assertEquals(BeastAge.PRIME, BeastAge.byId(9));
        for (BeastAge age : BeastAge.values()) {
            assertEquals(age, BeastAge.of(age.key()));
            assertEquals(age, BeastAge.byId(age.ordinal()));
        }
    }

    @Test
    void aClockNeverFallsUnderATick() {
        assertEquals(1, BeastAge.ticks(1, 0.5));
        assertEquals(63, BeastAge.ticks(70, 0.9));
        assertEquals(77, BeastAge.ticks(70, 1.1));
    }
}
