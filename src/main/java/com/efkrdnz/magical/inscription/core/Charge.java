package com.efkrdnz.magical.inscription.core;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * What an inscribed item has in it: the mana in each battery, by the battery's first cell, whether its
 * switches are thrown and its pins are out, and the cells a burst has scorched. Immutable, and repaired
 * rather than refused.
 */
public record Charge(Map<Integer, Integer> mana, boolean switched, boolean pulled, Set<Integer> scorched) {
    public static final Charge EMPTY = new Charge(Map.of(), false, false, Set.of());
    /** Nothing has more cells than this, so nothing has more of either. */
    public static final int MOST = 255;

    public Charge {
        TreeMap<Integer, Integer> kept = new TreeMap<>();
        mana.forEach((cell, amount) -> {
            if (cell >= 0 && cell < MOST && amount > 0 && kept.size() < Design.MAX_PARTS) {
                kept.put(cell, Math.min(amount, Design.MAX_CELLS * SlotLevels.mana(SlotLevels.MAX)));
            }
        });
        mana = Collections.unmodifiableMap(kept);
        TreeSet<Integer> black = new TreeSet<>();
        scorched.forEach(cell -> {
            if (cell >= 0 && cell < MOST && black.size() < Design.MAX_CELLS) {
                black.add(cell);
            }
        });
        scorched = Collections.unmodifiableSet(black);
    }

    public static int capacity(Part battery) {
        return battery.slots() * SlotLevels.mana(battery.value());
    }

    public int mana(Part battery) {
        return battery.holdsSlots() ? Math.min(capacity(battery), mana.getOrDefault(battery.first(), 0)) : 0;
    }

    /** How many of its slots are full. */
    public int full(Part battery) {
        return battery.holdsSlots() ? mana(battery) / SlotLevels.mana(battery.value()) : 0;
    }

    /** How full the slot it is filling is, 0 to 1. */
    public float filling(Part battery) {
        int price = SlotLevels.mana(battery.value());
        return battery.holdsSlots() ? (mana(battery) % price) / (float) price : 0.0F;
    }

    /** What the slot it is filling still wants, or 0 when every slot is full. */
    public int wants(Part battery) {
        int has = mana(battery);
        return has >= capacity(battery) ? 0 : SlotLevels.mana(battery.value()) - has % SlotLevels.mana(battery.value());
    }

    /** The first battery with room in it, or null. */
    public Part thirsty(Circuit circuit) {
        for (Part part : circuit.parts()) {
            if (part.holdsSlots() && wants(part) > 0) {
                return part;
            }
        }
        return null;
    }

    public Charge poured(Part battery, int amount) {
        return with(battery, Math.min(capacity(battery), mana(battery) + Math.max(0, amount)));
    }

    /** One slot of it gone. */
    public Charge spent(Part battery) {
        return with(battery, Math.max(0, mana(battery) - SlotLevels.mana(battery.value())));
    }

    public Charge filled(Circuit circuit) {
        Charge next = this;
        for (Part part : circuit.parts()) {
            if (part.holdsSlots()) {
                next = next.with(part, capacity(part));
            }
        }
        return next;
    }

    /** Everything in it lost, and the cell where it happened scorched. */
    public Charge burst(int cell) {
        TreeSet<Integer> black = new TreeSet<>(scorched);
        black.add(cell);
        return new Charge(Map.of(), switched, pulled, black);
    }

    public Charge switched(boolean next) {
        return new Charge(mana, next, pulled, scorched);
    }

    public Charge pulled(boolean next) {
        return new Charge(mana, switched, next, scorched);
    }

    /** What is left of it in this circuit, whatever the circuit was before: no battery over its brim, none that is not there. */
    public Charge settled(Circuit circuit) {
        TreeMap<Integer, Integer> kept = new TreeMap<>();
        for (Part part : circuit.parts()) {
            if (mana(part) > 0) {
                kept.put(part.first(), mana(part));
            }
        }
        return new Charge(kept, switched, pulled, scorched);
    }

    /** As it comes back from the table: mended, its pins put back, and what is in it still in it. */
    public Charge mended(Circuit circuit) {
        return new Charge(settled(circuit).mana, switched, false, Set.of());
    }

    public boolean isEmpty() {
        return equals(EMPTY);
    }

    private Charge with(Part battery, int amount) {
        if (!battery.holdsSlots() || amount == mana(battery)) {
            return this;
        }
        TreeMap<Integer, Integer> next = new TreeMap<>(mana);
        next.put(battery.first(), amount);
        return new Charge(next, switched, pulled, scorched);
    }
}
