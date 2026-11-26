package com.efkrdnz.magical.magic.apex;

/** A refilled token bucket. A refused request consumes nothing, so work waits rather than vanishes. */
public final class ApexBudget {
    private final int capacity;
    private int available;
    private long tick = Long.MIN_VALUE;

    public ApexBudget(int capacity) {
        this.capacity = Math.max(1, capacity);
        this.available = this.capacity;
    }

    public void refill(long gameTick) {
        if (tick != gameTick) {
            tick = gameTick;
            available = capacity;
        }
    }

    public boolean take(int tokens) {
        int safe = Math.max(0, tokens);
        if (safe > available) {
            return false;
        }
        available -= safe;
        return true;
    }

    public int available() {
        return available;
    }

    public int capacity() {
        return capacity;
    }
}
