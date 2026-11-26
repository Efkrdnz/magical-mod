package com.efkrdnz.magical.magic;

import com.efkrdnz.magical.MagicalConfig;
import java.util.Collection;
import java.util.List;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * The dimensions Space Walker's folds cannot reach or leave: a boss arena must not be escaped or
 * entered by coordinates, and a dream or a pocket has its own way in and out. The short blink is
 * not a fold and is never sealed.
 */
public final class SpaceWalkerSeals {
    public static final List<String> DEFAULT_SEALED = List.of("magical:chronos_end", "magical:dream", "magical:pocket_space");

    private SpaceWalkerSeals() {}

    public static boolean isSealed(String dimensionId, Collection<? extends String> sealed) {
        if (dimensionId == null || dimensionId.isBlank()) {
            return false;
        }
        String id = dimensionId.strip();
        for (String entry : sealed) {
            if (entry != null && entry.strip().equals(id)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isSealed(ResourceKey<Level> dimension) {
        return isSealed(dimension.location().toString(), sealedDimensions());
    }

    public static List<? extends String> sealedDimensions() {
        return MagicalConfig.SPEC.isLoaded() ? MagicalConfig.SPACE_WALKER_SEALED_DIMENSIONS.get() : DEFAULT_SEALED;
    }

    /** "minecraft:the_nether" reads "Nether", "magical:dungeon_tower" reads "Dungeon Tower". */
    public static String prettyDimension(String id) {
        if (id == null || id.isBlank()) {
            return "Overworld";
        }
        return switch (id) {
            case "minecraft:overworld" -> "Overworld";
            case "minecraft:the_nether" -> "Nether";
            case "minecraft:the_end" -> "The End";
            default -> {
                String path = id.substring(id.indexOf(':') + 1);
                StringBuilder out = new StringBuilder();
                for (String word : path.split("[_/]")) {
                    if (word.isEmpty()) {
                        continue;
                    }
                    if (!out.isEmpty()) {
                        out.append(' ');
                    }
                    out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
                }
                yield out.toString();
            }
        };
    }
}
