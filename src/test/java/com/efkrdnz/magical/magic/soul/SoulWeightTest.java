package com.efkrdnz.magical.magic.soul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.soul.SoulWeight.Kind;
import com.efkrdnz.magical.magic.soul.SoulWeight.Reading;
import com.efkrdnz.magical.magic.soul.SoulWeight.Verdict;
import org.junit.jupiter.api.Test;

class SoulWeightTest {
    @Test
    void aSoulThatHasDoneNothingWeighsItsKind() {
        assertEquals(0.05F, SoulWeight.weigh(Reading.of(Kind.INNOCENT, 0, 0)), 1.0E-6F);
        assertEquals(0.35F, SoulWeight.weigh(Reading.of(Kind.MONSTER, 0, 0)), 1.0E-6F);
        assertEquals(Verdict.FEATHER, Verdict.of(SoulWeight.weigh(Reading.of(Kind.PLAYER, 0, 0))));
    }

    @Test
    void aMonsterThatHasKilledFiveIsHeavier() {
        assertEquals(0.60F, SoulWeight.weigh(Reading.of(Kind.MONSTER, 0, 5)), 1.0E-6F);
        assertEquals(0.85F, SoulWeight.weigh(Reading.of(Kind.MONSTER, 10, 5)), 1.0E-6F);
        assertEquals(Verdict.DAMNED, Verdict.of(0.85F));
    }

    @Test
    void aSinfulMurdererIsDamnedAndTheWeightNeverPassesOne() {
        Reading worst = new Reading(Kind.PLAYER, 7, 1.0F, 1.0F, 100, 10000);
        assertEquals(1.0F, SoulWeight.weigh(worst), 1.0E-6F);
        Reading sinner = new Reading(Kind.PLAYER, 3, 0.5F, 0.0F, 0, 0);
        assertEquals(0.10F + 0.30F * 3 / 7 + 0.075F, SoulWeight.weigh(sinner), 1.0E-5F);
    }

    @Test
    void theDamageRunsFromAFifthToTwiceTheBase() {
        assertEquals(2.0F, SoulWeight.damage(10.0F, 0.0F), 1.0E-6F);
        assertEquals(20.0F, SoulWeight.damage(10.0F, 1.0F), 1.0E-6F);
        assertEquals(11.0F, SoulWeight.damage(10.0F, 0.5F), 1.0E-6F);
        assertTrue(SoulWeight.damage(10.0F, Float.NaN) == 2.0F);
    }
}
