package com.efkrdnz.magical.inscription.core;

/** When a line is live, in words rather than steps. {@link Unknown} is a line nobody can put in words. */
public sealed interface Expr {
    Expr ALWAYS = new Constant(true);
    Expr NEVER = new Constant(false);
    Expr UNKNOWN = new Unknown();

    record Constant(boolean value) implements Expr {
    }

    record Unknown() implements Expr {
    }

    record On(Trigger trigger, boolean not) implements Expr {
    }

    /** This caster has just fired. */
    record Fired(int cell) implements Expr {
    }

    /** The way a junction prefers leads nowhere. */
    record Turned(int cell) implements Expr {
    }

    record And(Expr first, Expr second) implements Expr {
    }

    record Or(Expr first, Expr second) implements Expr {
    }

    record Not(Expr of) implements Expr {
    }

    /** It has been so for this many half seconds. */
    record After(Expr of, int units) implements Expr {
    }

    /** It is so, or was, this many half seconds ago. */
    record Linger(Expr of, int units) implements Expr {
    }

    static Expr and(Expr first, Expr second) {
        if (first.equals(NEVER) || second.equals(NEVER)) {
            return NEVER;
        }
        if (first.equals(ALWAYS) || first.equals(second)) {
            return second;
        }
        if (second.equals(ALWAYS)) {
            return first;
        }
        return known(first, second) ? new And(first, second) : UNKNOWN;
    }

    static Expr or(Expr first, Expr second) {
        if (first.equals(ALWAYS) || second.equals(ALWAYS)) {
            return ALWAYS;
        }
        if (first.equals(NEVER) || first.equals(second)) {
            return second;
        }
        if (second.equals(NEVER)) {
            return first;
        }
        return known(first, second) ? new Or(first, second) : UNKNOWN;
    }

    static Expr not(Expr of) {
        return switch (of) {
            case Constant constant -> constant.value() ? NEVER : ALWAYS;
            case Unknown unknown -> UNKNOWN;
            case On on -> new On(on.trigger(), !on.not());
            case Not not -> not.of();
            case And and -> or(not(and.first()), not(and.second()));
            case Or or -> and(not(or.first()), not(or.second()));
            default -> new Not(of);
        };
    }

    static Expr after(Expr of, int units) {
        return plain(of) ? of : new After(of, units);
    }

    static Expr linger(Expr of, int units) {
        return plain(of) ? of : new Linger(of, units);
    }

    private static boolean plain(Expr of) {
        return of instanceof Constant || of instanceof Unknown;
    }

    private static boolean known(Expr first, Expr second) {
        return !(first instanceof Unknown) && !(second instanceof Unknown);
    }

    /** How much there is to say. */
    default int size() {
        return switch (this) {
            case And and -> and.first().size() + and.second().size();
            case Or or -> or.first().size() + or.second().size();
            case Not not -> not.of().size() + 1;
            case After after -> after.of().size() + 1;
            case Linger linger -> linger.of().size() + 1;
            default -> 1;
        };
    }

    /** In words that follow "when". */
    default Phrase phrase(PlateKind plate) {
        return switch (this) {
            case Constant constant -> Phrase.of(WORDS + (constant.value() ? "always" : "never"));
            case Unknown unknown -> Phrase.of(WORDS + "unknown");
            case On on -> Phrase.of((on.not() ? "inscription.magical.unless." : "inscription.magical.when.") + on.trigger().key());
            case Fired fired -> Phrase.of(WORDS + "fired", plate.x(fired.cell()) + 1, plate.y(fired.cell()) + 1);
            case Turned turned -> Phrase.of(WORDS + "turned", plate.x(turned.cell()) + 1, plate.y(turned.cell()) + 1);
            case And and -> Phrase.of(WORDS + "and", and.first().within(plate), and.second().within(plate));
            case Or or -> Phrase.of(WORDS + "or", or.first().within(plate), or.second().within(plate));
            case Not not -> Phrase.of(WORDS + "not", not.of().phrase(plate));
            case After after -> Phrase.of(WORDS + "after", after.of().within(plate), seconds(after.units()));
            case Linger linger -> Phrase.of(WORDS + "linger", linger.of().within(plate), seconds(linger.units()));
        };
    }

    private Phrase within(PlateKind plate) {
        return this instanceof Or ? Phrase.of(WORDS + "group", phrase(plate)) : phrase(plate);
    }

    /** Half seconds, said in seconds. */
    static String seconds(int units) {
        return units % 2 == 0 ? Integer.toString(units / 2) : units / 2 + ".5";
    }

    String WORDS = "inscription.magical.words.";
}
