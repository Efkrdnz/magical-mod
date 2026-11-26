package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

class ApexTerrainRulesTest {
    private static final ResourceKey<Level> OVERWORLD = Level.OVERWORLD;
    private static final ResourceKey<Level> DREAM = ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath("magical", "dream"));

    @Test
    void configListedDimensionAndBuildPermissionResolveOnce() {
        assertEquals(ApexTerrainMode.LASTING,
                ApexTerrainRules.resolve(ApexTerrainMode.LASTING, OVERWORLD, List.of("magical:dream"), true));
        assertEquals(ApexTerrainMode.BORROWED,
                ApexTerrainRules.resolve(ApexTerrainMode.BORROWED, OVERWORLD, List.of(), true));
        assertEquals(ApexTerrainMode.COSMETIC,
                ApexTerrainRules.resolve(ApexTerrainMode.LASTING, DREAM, List.of("magical:dream"), true));
        assertEquals(ApexTerrainMode.COSMETIC,
                ApexTerrainRules.resolve(ApexTerrainMode.LASTING, OVERWORLD, List.of(), false));
    }
}
