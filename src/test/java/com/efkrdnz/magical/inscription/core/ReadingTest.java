package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ReadingTest {
    private static String said(Design design) {
        StringBuilder said = new StringBuilder();
        for (Reading.Line line : Reading.of(Circuit.compile(design))) {
            said.append(said(line.phrase())).append('\n');
        }
        return said.toString().strip();
    }

    /** The last word of each key and what is in it: enough to see the shape of a sentence. */
    private static String said(Phrase phrase) {
        StringBuilder said = new StringBuilder(phrase.key().substring(phrase.key().lastIndexOf('.') + 1));
        if (!phrase.args().isEmpty()) {
            said.append('(');
            for (int i = 0; i < phrase.args().size(); i++) {
                Object arg = phrase.args().get(i);
                said.append(i > 0 ? ", " : "").append(arg instanceof Phrase inner ? said(inner) : arg);
            }
            said.append(')');
        }
        return said.toString();
    }

    private static Rig.Turn casts(int level) {
        return mark -> mark.value(level).spell(Spell.verses("magical:needle"));
    }

    @Test
    void whatIsBlankAndWhatDoesNothing() {
        assertEquals("blank", said(Design.empty(PlateKind.BLADE)));
        assertEquals("nothing", said(Rig.draw(Rig.rows("=c="))));
    }

    @Test
    void aSwungCantrip() {
        assertEquals("cantrip(swing, casts(needle, plate, look))",
                said(Rig.draw(Rig.rows(">=/=*"), 2, 0, Rig.on(Trigger.SWING), 4, 0, casts(0))));
    }

    @Test
    void delaysAndHoldsAreSaid() {
        assertEquals("cantrip(linger(after(sneak, 1.5), 2), casts(needle, plate, look))",
                said(Rig.draw(Rig.rows(">=/=r=i=*"), 2, 0, Rig.on(Trigger.SNEAK), 4, 0, Rig.value(3), 6, 0, Rig.value(2), 8, 0, casts(0))));
    }

    @Test
    void aNotIsReadThroughItsJunction() {
        String said = said(Rig.draw(Rig.rows(
                ">=/──┐  ",
                "     │  ",
                ">=+==|=<",
                "  │     ",
                "  └─*   "), 2, 0, Rig.on(Trigger.WET), 4, 4, casts(0)));
        assertEquals("cantrip(wet, casts(needle, plate, look))", said, "unless.wet");
    }

    @Test
    void anAndOfTwo() {
        assertEquals("cantrip(and(sneak, night), casts(needle, plate, look))", said(Rig.draw(Rig.rows(
                ">=/─┐   ",
                "    │   ",
                ">=/=|=* "), 2, 0, Rig.on(Trigger.SNEAK), 2, 2, Rig.on(Trigger.NIGHT), 6, 2, casts(0))));
    }

    @Test
    void aClockRunsOnItsOwn() {
        assertEquals("own(casts(needle, plate, look))", said(Rig.draw(Rig.rows(
                "  ┌=r=┬=* ",
                "  │   │   ",
                ">=+===|=< "), 2, 2, Rig.value(1), 8, 0, casts(0))));
    }

    @Test
    void aSlotWithItsWaitAndItsHold() {
        assertEquals("slot(switch, a_slot(II, 2), waits(1, held(casts(needle, plate, look), 2)))",
                said(Rig.draw(Rig.rows("o=cc=/=r=i=*=o"), 2, 0, Rig.value(2), 3, 0, Rig.value(2), 5, 0, Rig.on(Trigger.SWITCH),
                        7, 0, Rig.value(2), 9, 0, Rig.value(2), 11, 0, casts(2))));
    }

    @Test
    void aSlotThatIsWrongIsSaidToBe() {
        assertEquals("slot_always(one_slot(III, 1), end(bursts(I)))",
                said(Rig.draw(Rig.rows("o=c=*=o"), 2, 0, Rig.value(3), 4, 0, casts(1))));
        assertEquals("slot_always(one_slot(I, 1), end(fizzles(III)))",
                said(Rig.draw(Rig.rows("o=c=*=o"), 2, 0, Rig.value(1), 4, 0, casts(3))));
    }

    @Test
    void aWordIsSaidToLight() {
        assertEquals("word(SAFE, pin)", said(Rig.draw(Rig.rows(">=/=SAFE"), 2, 0, Rig.on(Trigger.PIN))));
        assertEquals("word_always(GO)", said(Rig.draw(Rig.rows(">=GO"))));
        assertTrue(said(Rig.draw(Rig.rows("o=c=GO*=o"), 2, 0, Rig.value(1), 6, 0, casts(1))).endsWith("word_slot(GO)"));
    }

    @Test
    void wordsGoTheWayTheyLie() {
        Design down = Design.empty(PlateKind.SLAB).put(0, Mark.letter('U').facing(Facing.SOUTH))
                .put(15, Mark.letter('P').facing(Facing.SOUTH));
        assertEquals(List.of(new Reading.Word(0, "UP")), Reading.Word.of(down));
        assertEquals(List.of(), Reading.Word.of(Design.empty(PlateKind.SLAB).put(0, Mark.letter('U'))));
    }

    @Test
    void whatCannotBeSaidDoesNotTakeForever() {
        StringBuilder top = new StringBuilder(">");
        PlateKind plate = PlateKind.SLAB;
        Mark[] marks = new Mark[plate.cells()];
        for (int y = 0; y < 15; y++) {
            for (int x = 0; x < 15; x++) {
                marks[plate.cell(x, y)] = (x + y) % 2 == 0 ? Mark.conduit(15)
                        : Mark.of(y % 2 == 0 ? MarkKind.GAP : MarkKind.JUNCTION, Facing.of(x * 3 + y), x & 1);
            }
        }
        marks[0] = Mark.of(MarkKind.SOURCE, Facing.EAST, 0);
        marks[224] = Mark.caster(0, Spell.verses("magical:needle"), Facing.EAST);
        long start = System.nanoTime();
        Circuit circuit = Circuit.compile(Design.of(plate, marks));
        Reading.of(circuit);
        Review.of(circuit, null, Review.Book.OPEN);
        assertTrue(System.nanoTime() - start < 2_000_000_000L, top.toString());
    }
}
