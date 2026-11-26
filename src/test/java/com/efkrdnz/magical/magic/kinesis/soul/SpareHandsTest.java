package com.efkrdnz.magical.magic.kinesis.soul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class SpareHandsTest {
    @Test
    void thereAreAtMostEightAndTheOldestGoes() {
        SpareHands hands = SpareHands.NONE;
        for (int i = 0; i < SpareHands.MOST + 3; i++) {
            hands = hands.take(i);
        }
        assertEquals(SpareHands.MOST, hands.count());
        assertEquals(3L + SpareHands.TICKS, hands.until().get(0));
    }

    @Test
    void theOneWithTheLeastTimeIsSpent() {
        SpareHands hands = SpareHands.NONE.take(100).take(50);
        assertEquals(100L + SpareHands.TICKS, hands.spend().until().get(0));
        assertEquals(0, SpareHands.NONE.spend().count());
    }

    @Test
    void eachGoesOnItsOwnTick() {
        SpareHands hands = SpareHands.NONE.take(0).take(10);
        assertEquals(2, hands.live(SpareHands.TICKS - 1).count());
        assertEquals(1, hands.live(SpareHands.TICKS).count());
        assertEquals(0, hands.live(SpareHands.TICKS + 10).count());
    }

    @Test
    void theyStandApartBehindTheirWielder() {
        for (int n = 1; n <= SpareHands.MOST; n++) {
            for (int i = 0; i < n; i++) {
                Vec3 at = SpareHands.place(i, n);
                assertTrue(at.z < 0.0D, "one stands in front");
                for (int j = 0; j < i; j++) {
                    assertTrue(at.distanceTo(SpareHands.place(j, n)) > 0.45D, i + " and " + j + " of " + n + " stand in each other");
                }
            }
        }
    }
}
