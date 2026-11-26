package com.efkrdnz.magical.inscription.core;

/**
 * One cell's cut.
 *
 * <p>{@code value} is whatever the kind counts: a conduit's arms, a capacitor's or caster's level, a
 * resistor's R, an inductor's N, a link's pair, a junction's way (0 straight is preferred and the side is
 * right, 1 the side is left; 2 and 3 the same with the side preferred), a gap's control (0 left, 1 right),
 * a contact's trigger, a letter's character. {@code flag} makes a contact normally closed. A mark is
 * repaired rather than refused, so nothing read from a file or a wire can be out of range.
 */
public record Mark(MarkKind kind, Facing facing, int value, boolean flag, Spell spell) {
    public Mark {
        facing = facing == null ? Facing.EAST : facing;
        value = Math.max(kind.least(), Math.min(kind.most(), value));
        flag = flag && kind == MarkKind.CONTACT;
        spell = kind == MarkKind.CASTER ? (spell == null ? Spell.NONE : spell) : null;
        if (kind == MarkKind.LETTER) {
            value = Dwarfish.clean((char) value);
            facing = facing == Facing.NORTH || facing == Facing.SOUTH ? Facing.SOUTH : Facing.EAST;
        } else if (kind.metal() || kind == MarkKind.CONDUIT) {
            facing = Facing.EAST;
        }
    }

    public static Mark of(MarkKind kind, Facing facing, int value) {
        return new Mark(kind, facing, value, false, null);
    }

    public static Mark conduit(int arms) {
        return of(MarkKind.CONDUIT, Facing.EAST, arms & 15);
    }

    public static Mark letter(char letter) {
        return of(MarkKind.LETTER, Facing.EAST, letter);
    }

    public static Mark contact(Trigger trigger, boolean normallyClosed, Facing facing) {
        return new Mark(MarkKind.CONTACT, facing, trigger.ordinal(), normallyClosed, null);
    }

    public static Mark caster(int level, Spell spell, Facing facing) {
        return new Mark(MarkKind.CASTER, facing, level, false, spell);
    }

    public boolean is(MarkKind other) {
        return kind == other;
    }

    public Trigger trigger() {
        return Trigger.of(value);
    }

    public Mark facing(Facing next) {
        return new Mark(kind, next, value, flag, spell);
    }

    public Mark value(int next) {
        return new Mark(kind, facing, next, flag, spell);
    }

    public Mark flag(boolean next) {
        return new Mark(kind, facing, value, next, spell);
    }

    public Mark spell(Spell next) {
        return new Mark(kind, facing, value, flag, next);
    }

    /** What the side facing {@code way} is for. */
    public PortRole role(Facing way) {
        return switch (kind) {
            case CONDUIT -> (value & way.bit()) != 0 ? PortRole.JOIN : PortRole.NONE;
            case END, LINK -> PortRole.JOIN;
            case LETTER -> way == facing || way == facing.opposite() ? PortRole.JOIN : PortRole.NONE;
            case SOURCE -> way == facing ? PortRole.OUT : PortRole.NONE;
            case EXHAUST -> way == facing.opposite() ? PortRole.IN : PortRole.NONE;
            case CAPACITOR, RESISTOR, INDUCTOR, CASTER, CONTACT -> through(way);
            case RUNE -> RuneIndex.isHilt(this) ? (way == facing ? PortRole.OUT : PortRole.NONE) : through(way);
            case GAP -> way == (value == 0 ? facing.left() : facing.right()) ? PortRole.CONTROL : through(way);
            case JUNCTION -> junction(way);
        };
    }

    private PortRole through(Facing way) {
        if (way == facing) {
            return PortRole.OUT;
        }
        return way == facing.opposite() ? PortRole.IN : PortRole.NONE;
    }

    private PortRole junction(Facing way) {
        if (way == facing.opposite()) {
            return PortRole.IN;
        }
        Facing side = (value & 1) == 0 ? facing.right() : facing.left();
        boolean sidePreferred = (value & 2) != 0;
        if (way == facing) {
            return sidePreferred ? PortRole.OTHER : PortRole.OUT;
        }
        if (way == side) {
            return sidePreferred ? PortRole.OUT : PortRole.OTHER;
        }
        return PortRole.NONE;
    }

    /** The side this role is on, or null. */
    public Facing side(PortRole role) {
        for (Facing way : Facing.values()) {
            if (role(way) == role) {
                return way;
            }
        }
        return null;
    }

    /** The wheel over it: the next value, round at the ends. A conduit, a letter and a rune have none to turn. */
    public Mark wheel(int steps) {
        // A rune's value is which rune it is, and the forge alone decides that.
        if (kind == MarkKind.CONDUIT || kind == MarkKind.LETTER || kind == MarkKind.RUNE || kind.least() == kind.most()) {
            return this;
        }
        int span = kind.most() - kind.least() + 1;
        return value(kind.least() + Math.floorMod(value - kind.least() + steps, span));
    }

    /** F over it: a gap's control, a junction's sides, a contact's sense. */
    public Mark flipped() {
        return switch (kind) {
            case GAP -> value(1 - value);
            case JUNCTION -> value((value + 1) & 3);
            case CONTACT -> flag(!flag);
            default -> this;
        };
    }
}
