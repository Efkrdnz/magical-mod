package com.efkrdnz.magical.inscription.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Lays a forged weapon's runes on its plate, wired so the plate fires exactly what was drawn.
 *
 * <p>One line, the spine: the hilt (the grade) first, then the blade's element and the temper, then each form
 * followed by its own element and modifiers, with the operators in their places between forms, and an End.
 * The forge's draw order puts a modifier or a form's own element before the form it belongs to
 * ({@code reach reach slash}); on the plate a rune belongs to the nearest form behind it ({@link RuneProgram}),
 * so each is laid after the first form of the step the forge gives it to ({@link #owners}).
 *
 * <p>The spine runs along the plate's middle row when it fits there, and otherwise snakes back and forth
 * across the rows from the top, turning on conduit corners. Pure, and the same on every machine.
 */
public final class RuneLayout {
    private RuneLayout() {
    }

    /** The most forms the forge lets one press fire, as {@code ForgeChainCompiler.MAX_FORK_WIDTH}. */
    private static final int MAX_FORK_WIDTH = 4;

    /** The runes in the order the spine carries them. */
    public static List<String> spine(String grade, Optional<String> element, Optional<String> temper, List<String> program) {
        List<String> line = new ArrayList<>();
        line.add(grade);
        element.ifPresent(line::add);
        temper.ifPresent(line::add);
        int[] owner = owners(program);
        for (int i = 0; i < program.size(); i++) {
            RuneIndex.Kind kind = RuneIndex.kind(program.get(i));
            if (held(kind) && owner[i] >= 0) {
                continue; // laid after the form it belongs to
            }
            line.add(program.get(i));
            if (kind == RuneIndex.Kind.FORM) {
                for (int j = 0; j < program.size(); j++) {
                    if (owner[j] == i) {
                        line.add(program.get(j));
                    }
                }
            }
        }
        return line;
    }

    /**
     * For each modifier or form's own element, the place of the first form of the step the forge gives it to,
     * or -1 for one it gives to none; -1 for everything else. The forge holds a modifier until the next
     * step is built, a fork holds its step open for two to four forms, a fork left open at the end takes
     * what is still held, and what is held at the end of a closed chain goes to the first step.
     */
    static int[] owners(List<String> program) {
        int[] owner = new int[program.size()];
        java.util.Arrays.fill(owner, -1);
        List<Integer> held = new ArrayList<>();
        List<Integer> group = new ArrayList<>();
        int width = 1;
        int firstStep = -1;
        for (int i = 0; i < program.size(); i++) {
            RuneIndex.Kind kind = RuneIndex.kind(program.get(i));
            if (held(kind)) {
                held.add(i);
            } else if (kind == RuneIndex.Kind.OPERATOR && "fork".equals(program.get(i))) {
                width = Math.min(MAX_FORK_WIDTH, Math.max(2, width + 1));
            } else if (kind == RuneIndex.Kind.FORM) {
                group.add(i);
                if (group.size() >= width) {
                    for (int mod : held) {
                        owner[mod] = group.get(0);
                    }
                    firstStep = firstStep < 0 ? group.get(0) : firstStep;
                    held.clear();
                    group.clear();
                    width = 1;
                }
            }
        }
        int last = !group.isEmpty() ? group.get(0) : firstStep;
        for (int mod : held) {
            owner[mod] = last;
        }
        return owner;
    }

    /** Whether the forge holds a rune of this kind for the next step: a modifier, or a form's own element. */
    private static boolean held(RuneIndex.Kind kind) {
        return kind == RuneIndex.Kind.MODIFIER || kind == RuneIndex.Kind.ELEMENT;
    }

    /** The plate with the spine on it, or null when the plate has no room for it. */
    public static Design lay(PlateKind plate, String grade, Optional<String> element, Optional<String> temper,
            List<String> program) {
        return lay(plate, spine(grade, element, temper, program));
    }

    /** The plate with these runes on one line, the first of them the hilt, or null when it has no room. */
    public static Design lay(PlateKind plate, List<String> runes) {
        for (String id : runes) {
            if (RuneIndex.of(id) < 0) {
                return null;
            }
        }
        List<Integer> path = straight(plate);
        Design laid = path == null ? null : along(plate, path, runes);
        if (laid != null) {
            return laid;
        }
        path = snake(plate);
        return path == null ? null : along(plate, path, runes);
    }

    /** The middle row, from its first cell on the plate to its last. */
    private static List<Integer> straight(PlateKind plate) {
        int y = plate.height() / 2;
        List<Integer> path = new ArrayList<>();
        for (int x = 0; x < plate.width(); x++) {
            if (plate.has(x, y)) {
                if (!path.isEmpty() && plate.x(path.get(path.size() - 1)) != x - 1) {
                    return null;
                }
                path.add(plate.cell(x, y));
            }
        }
        return path.isEmpty() ? null : path;
    }

    /** Back and forth across every row from the top, turning down at the end of each. */
    private static List<Integer> snake(PlateKind plate) {
        List<Integer> path = new ArrayList<>();
        boolean east = true;
        int at = -1;
        for (int y = 0; y < plate.height(); y++) {
            int lo = first(plate, y);
            int hi = last(plate, y);
            if (lo < 0) {
                continue;
            }
            int from;
            if (at < 0) {
                from = east ? lo : hi;
            } else {
                from = plate.x(at);
                if (from < lo || from > hi || plate.y(at) != y - 1) {
                    break;
                }
            }
            int turn = east ? hi : lo;
            if (y + 1 < plate.height() && first(plate, y + 1) >= 0) {
                turn = east ? Math.min(hi, last(plate, y + 1)) : Math.max(lo, first(plate, y + 1));
            }
            for (int x = from; east ? x <= turn : x >= turn; x += east ? 1 : -1) {
                path.add(plate.cell(x, y));
            }
            at = path.get(path.size() - 1);
            east = !east;
        }
        return path.isEmpty() ? null : path;
    }

    private static int first(PlateKind plate, int y) {
        for (int x = 0; x < plate.width(); x++) {
            if (plate.has(x, y)) {
                return x;
            }
        }
        return -1;
    }

    private static int last(PlateKind plate, int y) {
        for (int x = plate.width() - 1; x >= 0; x--) {
            if (plate.has(x, y)) {
                return x;
            }
        }
        return -1;
    }

    /** The runes on the straight cells of the path, conduit on its corners, an End after the last rune. */
    private static Design along(PlateKind plate, List<Integer> path, List<String> runes) {
        Mark[] marks = new Mark[plate.cells()];
        int next = 0;
        for (int i = 0; i < path.size(); i++) {
            int cell = path.get(i);
            Facing out = i + 1 < path.size() ? way(plate, cell, path.get(i + 1)) : null;
            Facing in = i > 0 ? way(plate, path.get(i - 1), cell) : out;
            if (next == runes.size()) {
                marks[cell] = Mark.of(MarkKind.END, Facing.EAST, 0);
                return Design.of(plate, marks);
            }
            if (out == null) {
                return null;
            }
            if (in == out) {
                marks[cell] = RuneIndex.mark(runes.get(next++), out);
            } else {
                marks[cell] = Mark.conduit(in.opposite().bit() | out.bit());
            }
        }
        return null;
    }

    private static Facing way(PlateKind plate, int from, int to) {
        return Facing.toward(plate.x(to) - plate.x(from), plate.y(to) - plate.y(from));
    }
}
