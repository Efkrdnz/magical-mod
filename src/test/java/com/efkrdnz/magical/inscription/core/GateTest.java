package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** No gate is a mark: these four are marks put together, and this is what they answer. */
class GateTest {
    private static final int SETTLED = 14;

    private static Rig settled(Rig rig, boolean a, boolean b) {
        if (a) {
            rig.close(Trigger.SWITCH);
        }
        if (b) {
            rig.close(Trigger.BUTTON);
        }
        return rig.run(SETTLED);
    }

    private static void table(String name, boolean[] expected, java.util.function.Supplier<Rig> gate, int x, int y) {
        for (int i = 0; i < 4; i++) {
            boolean a = (i & 2) != 0;
            boolean b = (i & 1) != 0;
            assertEquals(expected[i], settled(gate.get(), a, b).live(x, y), name + " " + a + " " + b);
        }
    }

    private static Rig and() {
        return Rig.of(Rig.rows(
                ">=/─┐   ",
                "    │   ",
                ">=/=|=o "), 2, 0, Rig.on(Trigger.SWITCH), 2, 2, Rig.on(Trigger.BUTTON));
    }

    private static Rig or() {
        return Rig.of(Rig.rows(
                ">=/─┐   ",
                "    ├─o ",
                ">=/─┘   "), 2, 0, Rig.on(Trigger.SWITCH), 2, 2, Rig.on(Trigger.BUTTON));
    }

    private static Rig not() {
        return Rig.of(Rig.rows(
                ">=/──┐  ",
                "     │  ",
                ">=+==|=<",
                "  │     ",
                "  └─o   "), 2, 0, Rig.on(Trigger.SWITCH));
    }

    private static Rig xor() {
        return Rig.of(Rig.rows(
                        ">=/=+==|=<",
                        "   @│  @  ",
                        "    ├───o ",
                        "   @│  @  ",
                        ">=/=+==|=<"),
                2, 0, Rig.on(Trigger.SWITCH), 2, 4, Rig.on(Trigger.BUTTON), 4, 4, Rig.value(1), 7, 0, Rig.value(1),
                3, 1, Rig.value(1), 7, 3, Rig.value(1), 3, 3, Rig.value(2), 7, 1, Rig.value(2));
    }

    @Test
    void and_() {
        table("and", new boolean[] {false, false, false, true}, GateTest::and, 5, 2);
    }

    @Test
    void or_() {
        table("or", new boolean[] {false, true, true, true}, GateTest::or, 5, 1);
    }

    @Test
    void not_() {
        table("not", new boolean[] {true, true, false, false}, GateTest::not, 3, 4);
    }

    @Test
    void xor_() {
        table("xor", new boolean[] {false, true, true, false}, GateTest::xor, 5, 2);
    }

    @Test
    void aSlotKeepsItsLevelThroughAnAnd() {
        Rig rig = Rig.of(Rig.rows(
                "  >=/─┐    ",
                "      │    ",
                "o=c===|=*=o"), 4, 0, Rig.on(Trigger.SWITCH), 2, 2, Rig.value(3), 8, 2, Rig.value(3));
        rig.run(10);
        assertEquals(0, rig.count(StepEvent.Type.LEFT));
        rig.close(Trigger.SWITCH).run(10);
        assertEquals(1, rig.count(StepEvent.Type.CAST));
        assertEquals(3, rig.events.get(rig.events.size() - 1).level());
        assertTrue(rig.events.stream().noneMatch(event -> event.type() == StepEvent.Type.BURST));
    }
}
