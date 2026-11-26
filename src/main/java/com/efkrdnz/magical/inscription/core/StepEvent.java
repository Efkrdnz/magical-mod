package com.efkrdnz.magical.inscription.core;

/**
 * Something that happened in one step. {@code part} is what it happened to, {@code turns} the inductor
 * that holds a spell (0 for none), {@code way} what a slot that has just left will take, {@code battery} where the
 * slot that fires a caster came from (-1 for a cantrip).
 */
public record StepEvent(Type type, int part, int level, int turns, Way way, int battery) {
    public enum Type {
        /** A slot left its battery. */
        LEFT,
        /** A caster fires. */
        CAST,
        /** A slot too low for its caster: gone. */
        FIZZLE,
        /** Too much for what it came to. Everything in the item is lost. */
        BURST,
        /** Cantrips begin to leave by an exhaust. */
        VENT
    }

    static StepEvent of(Type type, Part part, int level) {
        return new StepEvent(type, part.index(), level, 0, null, -1);
    }
}
