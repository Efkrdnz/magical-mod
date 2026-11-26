package com.efkrdnz.magical.magic.kinesis.steel;

import com.efkrdnz.magical.magic.kinesis.Strike;

/** What a hand of Swordhand does with the weapon in it. Sent by ordinal: add at the end. Pure; {@code CutTest} pins it. */
public enum Cut {
    /** A hand at rest. */
    NONE(0, 0, 0.0D, 0),
    /** Out of the formation and into the hand. */
    TAKE(0, 10, 0.0D, 0),
    SLASH(4, 10, 1.0D, 1),
    /** Upward: lifts what it meets. */
    RISING(5, 14, 1.5D, 2),
    /** Across, all before the wielder. */
    SWEEP(5, 14, 1.2D, 2),
    /** A thrust that carries the wielder along. */
    LUNGE(4, 14, 1.4D, 2),
    CHOP(6, 13, 1.0D, 1),
    THRUST(4, 11, 1.0D, 1),
    /** Two quick ones. */
    FLURRY(3, 14, 1.0D, 1),
    /** Down on the ground. */
    SLAM(7, 17, 1.0D, 2),
    /** Raised to be thrown, until the button is up. */
    RAISE(0, 1200, 0.0D, 0),
    /** Thrown: it lands where it lands. */
    HURL(2, 12, 1.4D, 2),
    /** A bow held out, until the button is up. */
    AIM(0, 1200, 0.0D, 0),
    /** The other hand, on the string of it. */
    STRING(0, 1200, 0.0D, 0),
    /** Let go of: the bow, and the hand that was on its string. */
    LOOSE(0, 9, 1.0D, 2),
    /** Both crossed overhead, until a button is up. */
    HAIL(0, 1200, 0.0D, 0),
    /** Pointed ahead: the Host goes. */
    COMMAND(3, 14, 0.0D, 0),
    /** An edge stopped between two palms. */
    CATCH(3, 20, 0.0D, 0),
    /** All of them in one, growing, until a button is up. */
    GROW(0, 1200, 0.0D, 0),
    /** Both on it, as it comes down. */
    FALL(0, 30, 0.0D, 0),
    /** The hand that has its share of a weapon held in both. */
    FOLLOW(0, 14, 0.0D, 0),
    /** At a body that is being finished, for as long as that is. */
    FINISH(0, 1200, 0.0D, 0);

    /** The second of a flurry is so long after the first. */
    public static final int AGAIN = 4;
    /** A shot is cut out of the air within this many ticks of the blow. */
    private static final int OPEN = 2;
    private static final Cut[] VALUES = values();

    private final int lands;
    private final int total;
    private final double power;
    private final int price;

    Cut(int lands, int total, double power, int price) {
        this.lands = lands;
        this.total = total;
        this.power = power;
        this.price = price;
    }

    /** The swing this weapon makes of a blow read off the buttons. */
    public static Cut of(Strike read, WeaponKind kind) {
        return switch (read) {
            case UPPERCUT -> RISING;
            case SWEEP -> SWEEP;
            case LUNGE -> kind == WeaponKind.MACE ? SLAM : LUNGE;
            default -> switch (kind) {
                case AXE -> CHOP;
                case MACE -> SLAM;
                case POLE -> THRUST;
                case TWIN -> FLURRY;
                default -> SLASH;
            };
        };
    }

    /** Ticks from the press to the blow. */
    public int lands() {
        return lands;
    }

    /** In plain swings. */
    public double power() {
        return power;
    }

    /** In plain swings. */
    public int price() {
        return price;
    }

    /** It goes on until the button is up. */
    public boolean isHeld() {
        return this == RAISE || this == AIM || this == STRING || this == HAIL || this == GROW || this == FINISH;
    }

    /** A blow with the weapon itself. */
    public boolean isSwing() {
        return switch (this) {
            case SLASH, RISING, SWEEP, LUNGE, CHOP, THRUST, FLURRY, SLAM -> true;
            default -> false;
        };
    }

    /** Straight on, not round. */
    public boolean isStraight() {
        return this == LUNGE || this == THRUST;
    }

    /** Whether it strikes on this tick of it. */
    public boolean strikes(int age) {
        return isSwing() && (age == lands || this == FLURRY && age == lands + AGAIN);
    }

    /** Whether the blade is moving across what is before the wielder. */
    public boolean isOpen(int age) {
        return isSwing() && this != SLAM && age >= lands - OPEN && age <= lands + OPEN + (this == FLURRY ? AGAIN : 0);
    }

    /** Ticks in all, with this weapon and what tuning makes of the clock; never over before it has landed. */
    public int total(WeaponKind kind, double share) {
        if (isHeld() || !isSwing()) {
            return total;
        }
        int last = lands + (this == FLURRY ? AGAIN : 0);
        return (int) Math.max(last + 3L, Math.round(total * kind.pace() * Math.max(0.2D, share)));
    }

    public static Cut byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : NONE;
    }
}
