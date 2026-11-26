package com.efkrdnz.magical.magic.apex;

import java.util.Collection;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Resolves one terrain mode at cast start; it never changes under a standing cast. */
public final class ApexTerrainRules {
    private ApexTerrainRules() {}

    public static ApexTerrainMode resolve(ApexTerrainMode configured, ResourceKey<Level> dimension,
            Collection<? extends String> cosmeticDimensions, boolean casterMayBuild) {
        if (!casterMayBuild || cosmeticDimensions.stream().anyMatch(dimension.location().toString()::equals)) {
            return ApexTerrainMode.COSMETIC;
        }
        return configured;
    }
}
