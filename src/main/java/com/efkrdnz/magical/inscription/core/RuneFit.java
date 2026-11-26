package com.efkrdnz.magical.inscription.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A design laid on a weapon whose runes are its own. Shared designs carry forge runes, and a weapon carries
 * only the runes it was forged with, so laying one on the other matches them by id: never inventing a rune
 * the weapon was not forged with, and never losing one it was.
 *
 * <p>The design's runes are taken in reading order, each kept while the weapon still has one of that rune to
 * give and left out once it has not. Whatever the weapon has that the design does not place is laid aside:
 * where the weapon's own plate holds it, if that cell is free, and otherwise in the last free cells of the
 * plate, unwired, for the table to wire. A rune with no free cell at all is lost, and said to be.
 *
 * @param design   the design as it can be cut into this weapon
 * @param leftOut  runes of the design this weapon was not forged with, in reading order
 * @param laidAside runes of this weapon the design did not place, put on the plate unwired
 * @param lost     runes of this weapon there was no room for, which an engraving would take off it
 */
public record RuneFit(Design design, List<String> leftOut, List<String> laidAside, List<String> lost) {
    public RuneFit {
        leftOut = List.copyOf(leftOut);
        laidAside = List.copyOf(laidAside);
        lost = List.copyOf(lost);
    }

    /** The design as it was: nothing to fit it to. */
    public static RuneFit none(Design design) {
        return new RuneFit(design, List.of(), List.of(), List.of());
    }

    public boolean changed() {
        return !leftOut.isEmpty() || !laidAside.isEmpty() || !lost.isEmpty();
    }

    /**
     * @param incoming what is being laid
     * @param forged   how many of each rune the weapon carries (empty for an item that was never forged,
     *                 which takes no runes at all)
     * @param current  the weapon's plate as it is now, where its own runes are looked for; may be null
     */
    public static RuneFit of(Design incoming, Map<String, Integer> forged, Design current) {
        PlateKind plate = incoming.plate();
        Mark[] marks = new Mark[plate.cells()];
        for (int cell = 0; cell < marks.length; cell++) {
            marks[cell] = incoming.at(cell);
        }
        Map<String, Integer> left = new HashMap<>(forged);
        List<String> leftOut = new ArrayList<>();
        for (int cell : incoming.cellsOf(MarkKind.RUNE)) {
            String id = RuneIndex.id(incoming.at(cell).value());
            int have = left.getOrDefault(id, 0);
            if (have > 0) {
                left.put(id, have - 1);
            } else {
                marks[cell] = null;
                leftOut.add(id);
            }
        }
        List<String> laidAside = new ArrayList<>();
        List<String> lost = new ArrayList<>();
        // In the weapon's own order where it has a plate, then by the rune's place in the index.
        List<String> owed = new ArrayList<>();
        if (current != null && current.plate() == plate) {
            for (int cell : current.cellsOf(MarkKind.RUNE)) {
                String id = RuneIndex.id(current.at(cell).value());
                if (left.getOrDefault(id, 0) > 0) {
                    left.merge(id, -1, Integer::sum);
                    if (marks[cell] == null) {
                        marks[cell] = current.at(cell);
                        laidAside.add(id);
                    } else {
                        owed.add(id);
                    }
                }
            }
        }
        for (int rune = 0; rune < RuneIndex.size(); rune++) {
            String id = RuneIndex.id(rune);
            for (int n = left.getOrDefault(id, 0); n > 0; n--) {
                owed.add(id);
            }
        }
        int free = marks.length - 1;
        for (String id : owed) {
            while (free >= 0 && (marks[free] != null || !plate.has(plate.x(free), plate.y(free)))) {
                free--;
            }
            if (free < 0) {
                lost.add(id);
                continue;
            }
            marks[free] = RuneIndex.mark(id, Facing.EAST);
            laidAside.add(id);
        }
        return new RuneFit(Design.of(plate, marks), leftOut, laidAside, lost);
    }
}
