package com.efkrdnz.magical.tower.floor;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/** The tower's floor dimensions. Each one is data under {@code data/magical/dimension/}. */
public final class FloorDimensions {
    public static final ResourceKey<Level> TORN_FIRMAMENT =
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "torn_firmament"));

    private FloorDimensions() {}
}
