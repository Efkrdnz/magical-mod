package com.efkrdnz.magical.registry;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.tower.floor.firmament.FirmamentBiomeSource;
import com.efkrdnz.magical.tower.floor.firmament.FirmamentChunkGenerator;
import com.efkrdnz.magical.tower.site.TowerPadPiece;
import com.efkrdnz.magical.tower.site.TowerPlacement;
import com.efkrdnz.magical.tower.site.TowerSlicePiece;
import com.efkrdnz.magical.tower.site.TowerStructure;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The mod's worldgen types: the overworld tower's structure, its two kinds of piece and the placement
 * that pins it to the origin, and Floor 1's chunk generator and biome source. The structure and its set themselves are data, under
 * {@code data/magical/worldgen/}.
 */
public final class MagicalWorldgen {
    private static final DeferredRegister<StructureType<?>> STRUCTURES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, MagicalMod.MODID);
    private static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, MagicalMod.MODID);
    private static final DeferredRegister<StructurePlacementType<?>> PLACEMENTS =
            DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, MagicalMod.MODID);
    private static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, MagicalMod.MODID);
    private static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, MagicalMod.MODID);

    public static final DeferredHolder<StructureType<?>, StructureType<TowerStructure>> TOWER =
            STRUCTURES.register("tower", () -> () -> TowerStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> TOWER_SLICE =
            PIECES.register("tower_slice", () -> (StructurePieceType.ContextlessType) TowerSlicePiece::new);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> TOWER_PAD =
            PIECES.register("tower_pad", () -> (StructurePieceType.ContextlessType) TowerPadPiece::new);
    public static final DeferredHolder<StructurePlacementType<?>, StructurePlacementType<TowerPlacement>> ORIGIN_PLACEMENT =
            PLACEMENTS.register("origin", () -> () -> TowerPlacement.CODEC);

    /** Floor 1's generator, the Torn Firmament: {@code "type": "magical:torn_firmament"} in its dimension file. */
    public static final DeferredHolder<MapCodec<? extends ChunkGenerator>, MapCodec<FirmamentChunkGenerator>> FIRMAMENT_GENERATOR =
            GENERATORS.register("torn_firmament", () -> FirmamentChunkGenerator.CODEC);
    /** Floor 1's two-biome source. */
    public static final DeferredHolder<MapCodec<? extends BiomeSource>, MapCodec<FirmamentBiomeSource>> FIRMAMENT_BIOMES =
            BIOME_SOURCES.register("torn_firmament", () -> FirmamentBiomeSource.CODEC);

    /** The structure in {@code data/magical/worldgen/structure/tower.json}. */
    public static final ResourceKey<Structure> TOWER_STRUCTURE =
            ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "tower"));

    /** The structure set in {@code data/magical/worldgen/structure_set/tower.json}. */
    public static final ResourceKey<StructureSet> TOWER_SET =
            ResourceKey.create(Registries.STRUCTURE_SET, ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "tower"));

    private MagicalWorldgen() {}

    public static void register(IEventBus modEventBus) {
        STRUCTURES.register(modEventBus);
        PIECES.register(modEventBus);
        PLACEMENTS.register(modEventBus);
        GENERATORS.register(modEventBus);
        BIOME_SOURCES.register(modEventBus);
    }
}
