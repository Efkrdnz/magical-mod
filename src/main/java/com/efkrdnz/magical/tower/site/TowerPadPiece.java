package com.efkrdnz.magical.tower.site;

import com.efkrdnz.magical.registry.MagicalWorldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * The ground the overworld tower stands on. It places nothing: its box is the whole tower widened by
 * {@link TowerStructure#PAD_APRON}, and the structure's {@code beard_box} adaptation, which reads
 * every piece that does not say otherwise, reads this one, so the terrain is cleared above the floor
 * inside that box, filled up to the floor beneath it, and eased into the land round it over twelve
 * blocks - once, for the whole tower and the plaza in front of it.
 */
public final class TowerPadPiece extends StructurePiece {
    public TowerPadPiece(BoundingBox box) {
        super(MagicalWorldgen.TOWER_PAD.get(), 0, box);
    }

    public TowerPadPiece(CompoundTag tag) {
        super(MagicalWorldgen.TOWER_PAD.get(), tag);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {}

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
            RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {}
}
