package com.efkrdnz.magical.magic.kinesis.rend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.kinesis.rend.TearSize.Kind;
import org.junit.jupiter.api.Test;

final class TearSizeTest {
    @Test
    void whatItIsComesWithTheTicks() {
        assertEquals(Kind.NONE, TearSize.of(9.9D, 1.0D, 1.0D).kind());
        assertEquals(new TearSize(Kind.SLIT, 0.6D, 2.2D), TearSize.of(10.0D, 1.0D, 1.0D));
        assertEquals(new TearSize(Kind.DOOR, 2.0D, 3.4D), TearSize.of(20.0D, 1.0D, 1.0D));
        assertEquals(new TearSize(Kind.GATE, 4.0D, 5.6D), TearSize.of(40.0D, 1.0D, 1.0D));
        assertEquals(new TearSize(Kind.GATE, 12.0D, 10.0D), TearSize.of(100.0D, 1.0D, 1.0D));
        assertEquals(new TearSize(Kind.GATE, 12.0D, 10.0D), TearSize.of(4000.0D, 1.0D, 1.0D));
    }

    @Test
    void itOnlyEverOpens() {
        TearSize before = TearSize.of(0.0D, 1.0D, 1.0D);
        assertEquals(0.0D, before.width());
        for (double t = 0.5D; t < 130.0D; t += 0.5D) {
            TearSize now = TearSize.of(t, 1.0D, 1.0D);
            assertTrue(now.width() >= before.width() && now.height() >= before.height(), "at " + t);
            before = now;
        }
        assertEquals(0.0D, TearSize.of(3.9D, 1.0D, 1.0D).width(), "it gave before the hands were in");
    }

    @Test
    void sizeWidensTheGreatestAndSpeedShortensTheWait() {
        assertTrue(TearSize.of(200.0D, 2.0D, 1.0D).width() > 12.0D);
        assertTrue(TearSize.of(200.0D, 100.0D, 1.0D).width() <= 16.0D);
        assertTrue(TearSize.of(200.0D, 0.01D, 1.0D).width() >= 4.0D, "a gate is never narrower than a gate");
        assertEquals(Kind.GATE, TearSize.of(20.0D, 1.0D, 2.0D).kind());
        assertEquals(Kind.DOOR, TearSize.of(40.0D, 1.0D, 0.5D).kind());
    }

    @Test
    void aWielderWhoCannotHaveItAllHasLess() {
        TearSize gate = TearSize.of(100.0D, 1.0D, 1.0D);
        assertEquals(gate, gate.atMost(Kind.GATE));
        assertEquals(new TearSize(Kind.DOOR, 2.0D, 3.4D), gate.atMost(Kind.DOOR));
        assertEquals(new TearSize(Kind.SLIT, 0.6D, 2.2D), gate.atMost(Kind.SLIT));
        assertEquals(Kind.NONE, gate.atMost(Kind.NONE).kind());
        TearSize slit = TearSize.of(12.0D, 1.0D, 1.0D);
        assertEquals(slit, slit.atMost(Kind.GATE), "less reached is not made more");
    }

    @Test
    void aBiggerOpeningIsDearerAndItsFootStaysWhereItWas() {
        assertTrue(Kind.SLIT.mana(1.0F) < Kind.DOOR.mana(1.0F) && Kind.DOOR.mana(1.0F) < Kind.GATE.mana(1.0F));
        for (double height : new double[] {4.0D, 6.0D, 8.0D}) {
            assertEquals(-TearSize.BELOW, TearSize.rise(height) - height * 0.5D, 1.0E-9D);
        }
        assertEquals(0.0D, TearSize.rise(2.0D), "a slit is at the hands");
    }
}
