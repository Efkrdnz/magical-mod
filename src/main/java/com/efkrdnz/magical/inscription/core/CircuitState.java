package com.efkrdnz.magical.inscription.core;

import java.util.Arrays;
import java.util.List;

/**
 * Where a circuit is. Immutable to everyone but the engine that makes the next one.
 *
 * <p>{@code live} is the nets with a cantrip on them, {@code lit} those and every net a slot is going
 * through. {@code clock} is each part's own count (a delay, what is left of a hold, how full), {@code
 * rest} how long until it can work again, {@code pulse} how long a caster goes on passing charge (and
 * whether a level 0 capacitor has been full since it was last empty), and {@code full} how many slots a battery has.
 */
public final class CircuitState {
    /** One slot on its way. */
    public record Moving(int battery, int level, int age, Way way) {
        public Moving aged() {
            return new Moving(battery, level, age + 1, way);
        }
    }

    final long live;
    final long lit;
    final int[] clock;
    final int[] rest;
    final int[] pulse;
    final int[] full;
    final int[] moment;
    final List<Moving> moving;

    CircuitState(long live, long lit, int[] clock, int[] rest, int[] pulse, int[] full, int[] moment, List<Moving> moving) {
        this.live = live;
        this.lit = lit;
        this.clock = clock;
        this.rest = rest;
        this.pulse = pulse;
        this.full = full;
        this.moment = moment;
        this.moving = List.copyOf(moving);
    }

    /** Everything dead and every battery empty. */
    public static CircuitState fresh(Circuit circuit) {
        int parts = circuit.parts().size();
        return new CircuitState(0L, 0L, new int[parts], new int[parts], new int[parts], new int[parts],
                new int[Trigger.values().length], List.of());
    }

    /** Everything dead and every battery full. */
    public static CircuitState charged(Circuit circuit) {
        CircuitState state = fresh(circuit);
        for (Part part : circuit.parts()) {
            state.full[part.index()] = part.slots();
        }
        return state;
    }

    public boolean live(int net) {
        return net >= 0 && (live >>> net & 1L) != 0L;
    }

    public boolean lit(int net) {
        return net >= 0 && (lit >>> net & 1L) != 0L;
    }

    public long liveNets() {
        return live;
    }

    public long litNets() {
        return lit;
    }

    public int full(int part) {
        return full[part];
    }

    public int clock(int part) {
        return clock[part];
    }

    public int rest(int part) {
        return rest[part];
    }

    /** Whether this caster fired within the last few steps. */
    public boolean firing(int part) {
        return pulse[part] > 0;
    }

    public List<Moving> moving() {
        return moving;
    }

    public CircuitState withFull(int part, int slots) {
        int[] next = full.clone();
        next[part] = Math.max(0, slots);
        return new CircuitState(live, lit, clock, rest, pulse, next, moment, moving);
    }

    /** An event rune that has just been struck: it passes charge for this many steps. */
    public CircuitState withPulse(int part, int steps) {
        int[] next = pulse.clone();
        next[part] = Math.max(next[part], steps);
        return new CircuitState(live, lit, clock, rest, next, full, moment, moving);
    }

    /** Whether an event rune is passing charge now. */
    public boolean pulsing(int part) {
        return pulse[part] > 0;
    }

    /** What a caster's own spell asks of it before it fires again. */
    public CircuitState withRest(int part, int steps) {
        int[] next = rest.clone();
        next[part] = Math.max(0, steps);
        return new CircuitState(live, lit, clock, next, pulse, full, moment, moving);
    }

    /** Whether another step with nothing new would change nothing. */
    public boolean same(CircuitState other) {
        return live == other.live && lit == other.lit && Arrays.equals(clock, other.clock) && Arrays.equals(rest, other.rest)
                && Arrays.equals(pulse, other.pulse) && Arrays.equals(full, other.full) && Arrays.equals(moment, other.moment)
                && moving.equals(other.moving);
    }
}
