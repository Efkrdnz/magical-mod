package com.efkrdnz.magical.magic.kinesis.steel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.kinesis.Strike;
import org.junit.jupiter.api.Test;

class CutTest {
    @Test
    void theKindOfWeaponDecidesThePlainSwing() {
        assertEquals(Cut.SLASH, Cut.of(Strike.PUNCH, WeaponKind.SWORD));
        assertEquals(Cut.SLASH, Cut.of(Strike.PUNCH, WeaponKind.GREAT));
        assertEquals(Cut.CHOP, Cut.of(Strike.PUNCH, WeaponKind.AXE));
        assertEquals(Cut.SLAM, Cut.of(Strike.PUNCH, WeaponKind.MACE));
        assertEquals(Cut.THRUST, Cut.of(Strike.PUNCH, WeaponKind.POLE));
        assertEquals(Cut.FLURRY, Cut.of(Strike.PUNCH, WeaponKind.TWIN));
        assertEquals(Cut.RISING, Cut.of(Strike.UPPERCUT, WeaponKind.AXE));
        assertEquals(Cut.SWEEP, Cut.of(Strike.SWEEP, WeaponKind.POLE));
        assertEquals(Cut.LUNGE, Cut.of(Strike.LUNGE, WeaponKind.SWORD));
    }

    @Test
    void aFlurryStrikesTwiceAndEverySwingAtLeastOnce() {
        for (Cut cut : Cut.values()) {
            int struck = 0;
            for (int age = 0; age <= cut.total(WeaponKind.SWORD, 1.0D) && age < 60; age++) {
                struck += cut.strikes(age) ? 1 : 0;
            }
            assertEquals(!cut.isSwing() ? 0 : cut == Cut.FLURRY ? 2 : 1, struck, cut.name());
        }
    }

    @Test
    void noTuningEndsASwingBeforeItHasLanded() {
        for (Cut cut : Cut.values()) {
            for (WeaponKind kind : WeaponKind.values()) {
                if (cut.isSwing()) {
                    int last = cut.lands() + (cut == Cut.FLURRY ? Cut.AGAIN : 0);
                    assertTrue(cut.total(kind, 0.01D) > last, cut + " of a " + kind);
                    assertTrue(cut.total(kind, 1.0D) > last, cut + " of a " + kind);
                }
            }
        }
        assertEquals(15, Cut.SLASH.total(WeaponKind.GREAT, 1.0D), "half as slow again");
    }

    @Test
    void theAirIsOpenRoundTheBlowAndAtNoOtherTime() {
        assertTrue(Cut.SLASH.isOpen(Cut.SLASH.lands()));
        assertFalse(Cut.SLASH.isOpen(0));
        assertFalse(Cut.SLASH.isOpen(Cut.SLASH.total(WeaponKind.SWORD, 1.0D)));
        assertFalse(Cut.SLAM.isOpen(Cut.SLAM.lands()), "a mace comes down, not across");
        assertFalse(Cut.AIM.isOpen(5));
    }

    @Test
    void anOrdinalFromNowhereIsNoCut() {
        assertEquals(Cut.NONE, Cut.byOrdinal(-1));
        assertEquals(Cut.NONE, Cut.byOrdinal(99));
        assertEquals(WeaponKind.SWORD, WeaponKind.byOrdinal(99));
    }
}
