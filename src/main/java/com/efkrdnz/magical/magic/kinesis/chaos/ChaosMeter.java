package com.efkrdnz.magical.magic.kinesis.chaos;

import com.efkrdnz.magical.magic.kinesis.Strike;

/**
 * The Chaos a wielder of the ghost hands who holds the Authority of Chaos gathers by fighting in Brawl: every blow that
 * lands adds to it, a kill adds more, and it ebbs once the fighting has stopped. Full, both buttons held is Mayhem, which
 * burns it down a tick at a time and is fed a little by every kill in it. Immutable and pure; {@code ChaosMeterTest} pins it.
 *
 * @param chaos   0 to {@link #FULL}
 * @param calm    ticks since anything was added
 * @param raging  in Mayhem
 */
public record ChaosMeter(double chaos, int calm, boolean raging) {
    public static final double FULL = 100.0D;
    public static final ChaosMeter EMPTY = new ChaosMeter(0.0D, 0, false);
    /** What one body struck by one blow is worth, by the blow's power. */
    static final double PER_BODY = 7.0D;
    /** And no blow is worth more than this however many it meets. */
    static final double MOST_A_BLOW = 24.0D;
    static final double PER_KILL = 10.0D;
    /** Ticks after the last blow before it starts to ebb, and what it loses a tick then. */
    static final int CALM_AFTER = 80;
    static final double EBB = 0.5D;
    /** What a kill in Mayhem puts back. */
    static final double FED = 5.0D;
    /** Ticks a full meter lasts in Mayhem when nothing feeds it, before tuning. */
    public static final int RAGE_TICKS = 240;

    public ChaosMeter {
        chaos = Double.isFinite(chaos) ? Math.max(0.0D, Math.min(FULL, chaos)) : 0.0D;
        calm = Math.max(0, calm);
    }

    /** What a blow of this kind adds for so many bodies it met. */
    public static double worth(Strike strike, int bodies) {
        return bodies <= 0 ? 0.0D : Math.min(MOST_A_BLOW, PER_BODY * strike.power() * bodies);
    }

    /** A blow landed on {@code bodies}; in Mayhem the meter only burns, so a blow adds nothing to it. */
    public ChaosMeter struck(Strike strike, int bodies) {
        if (bodies <= 0) {
            return this;
        }
        return raging ? new ChaosMeter(chaos, 0, true) : new ChaosMeter(chaos + worth(strike, bodies), 0, false);
    }

    /** Something died of the hands. */
    public ChaosMeter killed() {
        return new ChaosMeter(chaos + (raging ? FED : PER_KILL), 0, raging);
    }

    /** A tick: Mayhem burns {@code FULL / lasts} of it, and a quiet meter ebbs. Mayhem that has burnt out is over. */
    public ChaosMeter tick(int lasts) {
        if (raging) {
            double left = chaos - FULL / Math.max(1, lasts);
            return left <= 0.0D ? EMPTY : new ChaosMeter(left, calm + 1, true);
        }
        int quiet = calm + 1;
        return new ChaosMeter(quiet > CALM_AFTER ? chaos - EBB : chaos, quiet, false);
    }

    public boolean isFull() {
        return chaos >= FULL - 1.0E-6D;
    }

    /** Into Mayhem; a meter that is not full stays as it is. */
    public ChaosMeter rage() {
        return isFull() ? new ChaosMeter(chaos, 0, true) : this;
    }

    /** Out of it, whatever is left: what is left is not lost, but it has to be filled again to go back in. */
    public ChaosMeter quench() {
        return new ChaosMeter(chaos, 0, false);
    }

    /** 0 to 1. */
    public double share() {
        return chaos / FULL;
    }
}
