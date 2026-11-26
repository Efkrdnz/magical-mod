package com.efkrdnz.magical.magic.incantation;

import static com.efkrdnz.magical.magic.incantation.ReciteFixtures.id;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Socketing moves copies: a verse put into a socket leaves the Library, one taken out goes back. The
 * change is the difference between the old sockets and the new, per verse; what a staff may hold is
 * its tier's socket count, of plain modifiers only. Better tiers never read worse.
 */
class StaffSocketsTest {

    @Test
    void theChangeIsTheDifferencePerVerse() {
        Map<net.minecraft.resources.ResourceLocation, Integer> change = StaffSockets.change(
                List.of(id("weight"), id("haste")), List.of(id("haste"), id("seeker")));
        assertEquals(Map.of(id("weight"), -1, id("seeker"), 1), change, "haste stays put, weight comes back, seeker goes in");
        assertTrue(StaffSockets.change(List.of(id("weight")), List.of(id("weight"))).isEmpty());
    }

    @Test
    void aStaffHoldsItsTiersSocketsOfPlainModifiers() {
        assertEquals(StaffSockets.Problem.TOO_MANY,
                StaffSockets.problem(StaffTier.GOLDEN, List.of(id("weight"), id("haste"))));
        assertEquals(StaffSockets.Problem.NOT_A_MODIFIER,
                StaffSockets.problem(StaffTier.NETHERITE, List.of(id("needle"))));
        assertEquals(null, StaffSockets.problem(StaffTier.NETHERITE, List.of(id("weight"), id("weight"))));
        assertEquals(null, StaffSockets.problem(StaffTier.WOODEN, List.of()));
        assertEquals(StaffSockets.Problem.TOO_MANY, StaffSockets.problem(StaffTier.WOODEN, List.of(id("weight"))));
    }

    @Test
    void betterTiersNeverReadWorse() {
        StaffTier[] tiers = StaffTier.values();
        for (int i = 1; i < tiers.length; i++) {
            StaffTier lower = tiers[i - 1];
            StaffTier higher = tiers[i];
            assertTrue(higher.sockets() >= lower.sockets(), higher + " sockets");
            assertTrue(higher.rechargeScale() <= lower.rechargeScale(), higher + " recharge");
            assertTrue(higher.extraBreath() >= lower.extraBreath(), higher + " breath");
            assertTrue(higher.spread() <= lower.spread(), higher + " spread");
        }
        assertEquals(0, StaffTier.WOODEN.sockets());
        assertEquals(2, StaffTier.NETHERITE.sockets());
    }
}
