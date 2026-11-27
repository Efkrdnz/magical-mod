package com.efkrdnz.magical.inscription.core;

import java.util.Comparator;

/**
 * What every shipped example is held to and shown in: the material its default item carries, and the
 * order a list puts them in (the wild circuits first, then the lessons, then by the plate they are cut into).
 */
public final class Examples {
    /** The tag of the wild circuits: the most elaborate designs, shown before everything else. */
    public static final String WILD = "wild";
    /** The tag that puts a design among the lessons. */
    public static final String START_HERE = "start-here";
    public static final String LOGIC = "logic";
    /** The tag of an example that rewires a forged weapon's runes: it fits only a forged weapon. */
    public static final String FORGE_RUNES = "forge-runes";

    /** The wild circuits, then lessons, then logic, then forge runes, then the rest by plate, each group by key. */
    public static final Comparator<DesignFile.Entry> ORDER = Comparator.comparingInt(Examples::group)
            .thenComparingInt(entry -> entry.plate().ordinal()).thenComparing(DesignFile.Entry::key);

    private Examples() {
    }

    /**
     * What an example's default item can carry: a netherite blade, head, staff or piece of armour, a
     * plain shield, and the three blanks. Each example has to fit it.
     */
    public static MaterialRow material(PlateKind plate) {
        return switch (plate) {
            case BOSS -> MaterialRow.PLAIN;
            case SHELL -> MaterialRow.SHELL;
            case SLAB -> MaterialRow.SLAB;
            case CHARM -> MaterialRow.CHARM;
            case CORE -> MaterialRow.CORE;
            default -> MaterialRow.NETHERITE;
        };
    }

    private static int group(DesignFile.Entry entry) {
        if (entry.tags().contains(WILD)) {
            return -1;
        }
        if (entry.tags().contains(START_HERE)) {
            return 0;
        }
        if (entry.tags().contains(LOGIC)) {
            return 1;
        }
        return entry.tags().contains(FORGE_RUNES) ? 2 : 3;
    }
}
