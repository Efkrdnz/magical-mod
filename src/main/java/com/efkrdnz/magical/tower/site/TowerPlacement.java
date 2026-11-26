package com.efkrdnz.magical.tower.site;

import com.efkrdnz.magical.registry.MagicalWorldgen;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

/**
 * A structure placement that answers for one chunk in the world, the one at the origin, and for no
 * other: there is one overworld tower and it stands at 0, 0. Vanilla's two placements spread a
 * structure over a grid or rings and cannot be pinned to a chunk. {@code /locate} does not know this
 * placement and will not find the tower; it does not need finding.
 */
public final class TowerPlacement extends StructurePlacement {
    public static final MapCodec<TowerPlacement> CODEC = MapCodec.unit(TowerPlacement::new);

    public TowerPlacement() {
        super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1.0F, 0, Optional.empty());
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState structureState, int x, int z) {
        return x == 0 && z == 0;
    }

    @Override
    public StructurePlacementType<?> type() {
        return MagicalWorldgen.ORIGIN_PLACEMENT.get();
    }
}
