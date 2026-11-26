package com.efkrdnz.magical.inscription.core;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/** What closes a contact. The order is the order the table offers them in; saves keep the name. */
public enum Trigger {
    BUTTON(false, Carry.values()),
    SWITCH(false, Carry.values()),
    PIN(false, Carry.HAND, Carry.WORN, Carry.CHARM, Carry.SHELL),
    SWING(true, Carry.HAND),
    STRIKE(true, Carry.HAND),
    STRUCK(true, Carry.HAND, Carry.WORN, Carry.CHARM),
    HELD(false, Carry.HAND, Carry.WORN),
    SNEAK(false, Carry.HAND, Carry.WORN, Carry.CHARM),
    AIRBORNE(false, Carry.HAND, Carry.WORN, Carry.CHARM),
    FALLING(false, Carry.WORN, Carry.CHARM),
    LOW(false, Carry.HAND, Carry.WORN, Carry.CHARM),
    BURNING(false, Carry.values()),
    WET(false, Carry.values()),
    NIGHT(false, Carry.values()),
    ENEMY(false, Carry.values()),
    THROWN(true, Carry.SHELL),
    LANDED(false, Carry.SHELL),
    STEPPED(false, Carry.SLAB),
    POWERED(false, Carry.SLAB, Carry.MACHINE),
    SIGHTED(false, Carry.MACHINE),
    FED(false, Carry.MACHINE);

    private static final Trigger[] ALL = values();

    private final boolean momentary;
    private final Set<Carry> where;

    Trigger(boolean momentary, Carry... where) {
        this.momentary = momentary;
        this.where = EnumSet.noneOf(Carry.class);
        for (Carry carry : where) {
            this.where.add(carry);
        }
    }

    /** True for an instant: the engine keeps it closed {@link Engine#MOMENT_STEPS} steps. */
    public boolean momentary() {
        return momentary;
    }

    public boolean worksOn(Carry carry) {
        return where.contains(carry);
    }

    public int bit() {
        return 1 << ordinal();
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The trigger of this ordinal, or BUTTON for one that does not exist. */
    public static Trigger of(int ordinal) {
        return ordinal >= 0 && ordinal < ALL.length ? ALL[ordinal] : BUTTON;
    }

    public static Trigger byKey(String key) {
        for (Trigger trigger : ALL) {
            if (trigger.key().equals(key)) {
                return trigger;
            }
        }
        return null;
    }
}
