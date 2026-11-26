package com.efkrdnz.magical.inscription.core;

import java.util.ArrayList;
import java.util.List;

/** Everything a drawing has been, for going back. Immutable. */
public final class Edits {
    public static final int DEPTH = 64;

    private final List<Drawing> past;
    private final Drawing now;
    private final List<Drawing> undone;

    private Edits(List<Drawing> past, Drawing now, List<Drawing> undone) {
        this.past = past;
        this.now = now;
        this.undone = undone;
    }

    public static Edits of(Drawing first) {
        return new Edits(List.of(), first, List.of());
    }

    public Drawing now() {
        return now;
    }

    /** The next thing it is. The same thing again is not an edit. */
    public Edits then(Drawing next) {
        if (next.equals(now)) {
            return this;
        }
        List<Drawing> before = new ArrayList<>(past);
        before.add(now);
        if (before.size() > DEPTH) {
            before.remove(0);
        }
        return new Edits(List.copyOf(before), next, List.of());
    }

    public boolean canUndo() {
        return !past.isEmpty();
    }

    public boolean canRedo() {
        return !undone.isEmpty();
    }

    public Edits undo() {
        if (past.isEmpty()) {
            return this;
        }
        List<Drawing> after = new ArrayList<>(undone);
        after.add(now);
        return new Edits(past.subList(0, past.size() - 1), past.get(past.size() - 1), List.copyOf(after));
    }

    public Edits redo() {
        if (undone.isEmpty()) {
            return this;
        }
        List<Drawing> before = new ArrayList<>(past);
        before.add(now);
        return new Edits(List.copyOf(before), undone.get(undone.size() - 1), undone.subList(0, undone.size() - 1));
    }
}
