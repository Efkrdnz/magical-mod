package com.efkrdnz.magical.machine.core;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** What a kiln burns, by item id, and how much mana is in one of it. */
public final class ManaFuel {
    /** How much of it a kiln lets out a tick while it burns. */
    public static final int RELEASE_A_TICK = 2;

    private static final Map<String, Integer> ALL = new LinkedHashMap<>();

    static {
        ALL.put("minecraft:redstone", 15);
        ALL.put("minecraft:glowstone_dust", 25);
        ALL.put("minecraft:quartz", 30);
        ALL.put("minecraft:lapis_lazuli", 40);
        ALL.put("minecraft:prismarine_crystals", 50);
        ALL.put("minecraft:amethyst_shard", 60);
        ALL.put("minecraft:diamond", 400);
        ALL.put("minecraft:echo_shard", 600);
        ALL.put("minecraft:nether_star", 4000);
    }

    private ManaFuel() {
    }

    /** The mana in one of it, or 0 when it does not burn. */
    public static int of(String itemId) {
        return itemId == null ? 0 : ALL.getOrDefault(itemId, 0);
    }

    public static boolean burns(String itemId) {
        return of(itemId) > 0;
    }

    /** Every fuel, cheapest first. */
    public static Map<String, Integer> all() {
        return Collections.unmodifiableMap(ALL);
    }
}
