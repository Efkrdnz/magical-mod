package com.efkrdnz.magical.machine.core;

/** What a cell holds: an amount under a brim. Nothing goes in past the brim and nothing comes out below zero. */
public final class ManaStore {
    private final int capacity;
    private int held;

    public ManaStore(int capacity) {
        this.capacity = Math.max(1, capacity);
    }

    public int capacity() {
        return capacity;
    }

    public int held() {
        return held;
    }

    public int room() {
        return capacity - held;
    }

    /** Sets it outright, held between empty and the brim. */
    public void set(int amount) {
        held = Math.max(0, Math.min(capacity, amount));
    }

    /** @return how much of it went in */
    public int give(int amount) {
        int taken = Math.max(0, Math.min(amount, room()));
        held += taken;
        return taken;
    }

    /** @return how much of it came out */
    public int take(int amount) {
        int given = Math.max(0, Math.min(amount, held));
        held -= given;
        return given;
    }

    /** How full, 0 to 1. */
    public float fill() {
        return held / (float) capacity;
    }

    /** What a comparator reads: 0 when empty, 1 the moment anything is in it, 15 only when full. */
    public int comparator() {
        if (held <= 0) {
            return 0;
        }
        return held >= capacity ? 15 : 1 + (int) (13.0F * held / capacity);
    }
}
