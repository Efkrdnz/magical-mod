package com.efkrdnz.magical.magic.primordial;

import com.efkrdnz.magical.magic.apex.ApexTerrain;
import com.efkrdnz.magical.magic.apex.ApexTerrainMode;
import com.efkrdnz.magical.magic.mind.ManifestGuard;
import com.efkrdnz.magical.magic.service.ConjuredTerrainService;
import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Puts a Primordial cast's planned cells into the level, in whichever terrain mode the cast resolved.
 *
 * <p><b>LASTING</b> writes straight to the level, quietly: clients are told, but no neighbour is
 * updated and nothing drops ({@link #QUIET}). A Tier 5 catastrophe edits a few thousand blocks and can
 * afford the careful path; a Doom sphere is a quarter of a million, and through the careful path the
 * carve refuses any block with water beside it or sand above it, which leaves standing islands inside
 * a sphere that was meant to be nothing. Untouchable still means untouchable: a block entity, anything
 * unbreakable, a portal, a pocket shell or a dreamscape, and a cell another edit holds. Protection mods
 * are asked once per chunk with a {@link BlockEvent.BreakEvent} on the first block the cast reaches
 * there, and a refusal keeps the whole chunk.
 *
 * <p><b>BORROWED</b> goes through {@link ApexTerrain}'s ledger with its every rule, so the land comes
 * back exactly; slower and more refusing, which is the price of borrowing it. <b>COSMETIC</b> changes
 * nothing.
 */
public final class PrimordialTerrain implements PrimordialEdits.Writer {
    /** Tell the clients, update no neighbour, drop nothing. */
    public static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    /** A law's own rule for a {@link PrimordialCell#CUSTOM} cell: the replacement, or null to leave it. */
    @FunctionalInterface
    public interface Custom {
        BlockState replace(ServerLevel level, BlockPos pos, BlockState standing, int arg);

        /**
         * Told after a custom cell has actually been changed: the ground was not refused, protected or
         * held. A law that must know what it took (Sunder's lifted slab) records it here, never in
         * {@link #replace}, which runs before the refusals are asked.
         */
        default void applied(ServerLevel level, BlockPos pos, BlockState was, BlockState now, int arg) {}
    }

    private final ServerLevel level;
    private final ServerPlayer caster;
    private final ApexTerrain terrain;
    private final int cap;
    private final Long2BooleanOpenHashMap chunkAllowed = new Long2BooleanOpenHashMap();
    private final BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
    private Custom custom = (level, pos, standing, arg) -> null;
    private int changed;

    public PrimordialTerrain(ServerLevel level, ServerPlayer caster, ApexTerrain terrain, int cap) {
        this.level = level;
        this.caster = caster;
        this.terrain = terrain;
        this.cap = cap;
        terrain.unmetered();
    }

    public PrimordialTerrain custom(Custom rule) {
        this.custom = rule;
        return this;
    }

    public ApexTerrainMode mode() {
        return terrain.mode();
    }

    /** Whether this cast changes ground at all; a cosmetic cast plans nothing. */
    public boolean real() {
        return terrain.mode() != ApexTerrainMode.COSMETIC;
    }

    /** How many borrowed ledger edits the cast still holds; none outside BORROWED. */
    public int ledgerEdits() {
        return terrain.ledgerEdits();
    }

    /** Gives back the newest borrowed ledger edit now; false when none is left. */
    public boolean giveBackNewest(java.util.function.Predicate<BlockState> stillOurs) {
        return terrain.giveBackNewest(stillOurs);
    }

    public int changed() {
        return changed;
    }

    @Override
    public void write(long cell, int payload) {
        if (!real() || changed >= cap) {
            return;
        }
        at.set(cell);
        if (!level.isLoaded(at)) {
            return;
        }
        if (PrimordialCell.op(payload) == PrimordialCell.COLUMN) {
            int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, at.getX(), at.getZ()) - 1;
            if (top < level.getMinY()) {
                return;
            }
            at.setY(top);
        }
        BlockState standing = level.getBlockState(at);
        BlockState replacement = replacement(standing, payload);
        if (replacement == null || replacement == standing || untouchable(standing)) {
            return;
        }
        boolean done = terrain.mode() == ApexTerrainMode.BORROWED ? borrowed(standing, replacement)
                : chunkAllows(standing) && level.setBlock(at, replacement, QUIET);
        if (!done) {
            return;
        }
        changed++;
        int op = PrimordialCell.op(payload);
        if (op == PrimordialCell.CUSTOM || op == PrimordialCell.COLUMN) {
            custom.applied(level, at, standing, replacement, PrimordialCell.arg(payload));
        }
    }

    private BlockState replacement(BlockState standing, int payload) {
        int arg = PrimordialCell.arg(payload);
        return switch (PrimordialCell.op(payload)) {
            case PrimordialCell.ERASE -> standing.isAir() ? null : Blocks.AIR.defaultBlockState();
            case PrimordialCell.PLACE -> standing.canBeReplaced() ? Block.stateById(arg) : null;
            case PrimordialCell.SOLIDIFY -> standing.isAir() || !standing.getFluidState().isEmpty()
                    || standing.canBeReplaced() ? null : Block.stateById(arg);
            default -> custom.replace(level, at, standing, arg);
        };
    }

    private boolean untouchable(BlockState standing) {
        return standing.hasBlockEntity() || standing.getDestroySpeed(level, at) < 0.0F || standing.is(BlockTags.PORTALS)
                || PrimordialService.sacred(level, at) || ConjuredTerrainService.isHeld(level, at) || ManifestGuard.isHeld(level, at);
    }

    /** Protection is asked once per chunk, on the first block of it the cast reaches. */
    private boolean chunkAllows(BlockState standing) {
        long key = ChunkPos.asLong(at.getX() >> 4, at.getZ() >> 4);
        if (chunkAllowed.containsKey(key)) {
            return chunkAllowed.get(key);
        }
        boolean allowed = level.mayInteract(caster, at)
                && !NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, at.immutable(), standing, caster)).isCanceled();
        chunkAllowed.put(key, allowed);
        return allowed;
    }

    private boolean borrowed(BlockState standing, BlockState replacement) {
        BlockPos pos = at.immutable();
        return replacement.isAir() ? terrain.carve(pos)
                : standing.canBeReplaced() ? terrain.place(pos, replacement)
                : terrain.transmute(pos, replacement);
    }
}
