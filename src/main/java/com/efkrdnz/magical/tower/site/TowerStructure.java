package com.efkrdnz.magical.tower.site;

import com.efkrdnz.magical.registry.MagicalWorldgen;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * The overworld tower as a structure: the shipped {@link TowerBlueprint} on the ground at 0, 0, one
 * {@link TowerSlicePiece} per chunk column it covers and one {@link TowerPadPiece} under all of them.
 * Its placement ({@link TowerPlacement}) only ever offers it the chunk at the origin, and it offers
 * nothing when no tower is shipped.
 */
public final class TowerStructure extends Structure {
    public static final MapCodec<TowerStructure> CODEC = simpleCodec(TowerStructure::new);
    /**
     * How far past the tower's box on every side the ground is levelled to its floor: far enough to
     * take in the spawn in front of it, so a new player arrives on the plaza rather than in a sea or
     * a hillside.
     */
    public static final int PAD_APRON = 16;

    public TowerStructure(StructureSettings settings) {
        super(settings);
    }

    /** The y of the tower's floor in this world: also where the spawn is measured from. */
    public static int floorY(TowerSite site, ChunkGenerator generator, LevelHeightAccessor height, RandomState random) {
        int surface = generator.getFirstOccupiedHeight(0, 0, Heightmap.Types.WORLD_SURFACE_WG, height, random);
        return site.floorY(surface, generator.getSeaLevel(), height.getMinY(), height.getMaxY());
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        return TowerBlueprint.shipped().map(blueprint -> {
            TowerSite site = blueprint.site();
            int floor = floorY(site, context.chunkGenerator(), context.heightAccessor(), context.randomState());
            BlockPos origin = new BlockPos(site.minX(), floor, site.minZ());
            BoundingBox whole = new BoundingBox(origin.getX(), floor, origin.getZ(),
                    origin.getX() + site.width() - 1, floor + site.height() - 1, origin.getZ() + site.depth() - 1);
            return new GenerationStub(origin, pieces -> {
                pieces.addPiece(new TowerPadPiece(whole.inflatedBy(PAD_APRON, 0, PAD_APRON)));
                for (int cx = whole.minX() >> 4; cx <= whole.maxX() >> 4; cx++) {
                    for (int cz = whole.minZ() >> 4; cz <= whole.maxZ() >> 4; cz++) {
                        BoundingBox slice = new BoundingBox(
                                Math.max(whole.minX(), cx << 4), whole.minY(), Math.max(whole.minZ(), cz << 4),
                                Math.min(whole.maxX(), (cx << 4) + 15), whole.maxY(), Math.min(whole.maxZ(), (cz << 4) + 15));
                        pieces.addPiece(new TowerSlicePiece(origin, slice));
                    }
                }
            });
        });
    }

    @Override
    public StructureType<?> type() {
        return MagicalWorldgen.TOWER.get();
    }
}
