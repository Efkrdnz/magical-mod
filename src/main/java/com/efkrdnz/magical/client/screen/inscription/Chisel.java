package com.efkrdnz.magical.client.screen.inscription;

import com.efkrdnz.magical.inscription.core.Drawing;

/** A drawing being cut: 4 ticks a mark and never more than 80, after which it is asked for. Pure. */
public final class Chisel {
    public static final int TICKS_A_MARK = 4;
    public static final int MOST_TICKS = 80;
    private static final int PATIENCE = 100;

    private final Drawing drawing;
    private final int marks;
    private final int length;
    private int age;

    public Chisel(Drawing drawing) {
        this.drawing = drawing;
        this.marks = drawing.design().cut();
        this.length = Math.max(TICKS_A_MARK, Math.min(MOST_TICKS, marks * TICKS_A_MARK));
    }

    public Drawing drawing() {
        return drawing;
    }

    public void tick() {
        age++;
    }

    public boolean done() {
        return age >= length;
    }

    /** The server was asked long ago and has said nothing. */
    public boolean overdue() {
        return age >= length + PATIENCE;
    }

    /** How many marks are cut, and the part of the next one, at this moment. */
    public float cut(float partial) {
        return marks * Math.min(1.0F, (age + partial) / length);
    }

    public int age() {
        return age;
    }
}
