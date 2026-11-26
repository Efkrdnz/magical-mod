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
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.neoforged.neoforge.common.world.PieceBeardifierModifier;

/**
 * One chunk column of the overworld tower. A slice's box is the tower's box cut to one chunk, so when
 * worldgen decorates that chunk the slice writes exactly that chunk's share and touches nothing else:
 * the tower goes up a column at a time as the land around 0, 0 is generated, on the worldgen threads,
 * and never in one stroke.
 *
 * <p>A slice shapes no ground. The ground is shaped once, round the whole tower, by
 * {@link TowerPadPiece}; fifty slices each bearding their own column would add their kernels together
 * along every seam.
 */
public final class TowerSlicePiece extends StructurePiece implements PieceBeardifierModifier {
    private final BlockPos origin;

    public TowerSlicePiece(BlockPos origin, BoundingBox box) {
        super(MagicalWorldgen.TOWER_SLICE.get(), 0, box);
        this.origin = origin;
    }

    public TowerSlicePiece(CompoundTag tag) {
        super(MagicalWorldgen.TOWER_SLICE.get(), tag);
        int[] at = tag.getIntArray("Origin");
        this.origin = new BlockPos(at[0], at[1], at[2]);
    }

    /** The tower box's lowest corner in this world. */
    public BlockPos origin() {
        return origin;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putIntArray("Origin", new int[] {origin.getX(), origin.getY(), origin.getZ()});
    }

    /** {@code chunkBox} is the chunk being decorated; the blueprint clips it to the tower itself. */
    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
            RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        TowerBlueprint.shipped().ifPresent(blueprint -> blueprint.placeInto(level, origin, chunkBox));
    }

    @Override
    public BoundingBox getBeardifierBox() {
        return boundingBox;
    }

    @Override
    public TerrainAdjustment getTerrainAdjustment() {
        return TerrainAdjustment.NONE;
    }

    @Override
    public int getGroundLevelDelta() {
        return 0;
    }
}
