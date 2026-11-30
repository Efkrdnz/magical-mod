package com.efkrdnz.magical.magic.apex;

import com.efkrdnz.magical.magic.mind.ManifestGuard;
import com.efkrdnz.magical.magic.primordial.PrimordialScars;
import com.efkrdnz.magical.magic.primordial.PrimordialService;
import com.efkrdnz.magical.magic.service.ConjuredTerrainService;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.level.BlockEvent;

/** One catastrophe's terrain session, with one resolved mode, cap and budget. */
public final class ApexTerrain {
    public static final int PER_CAST_PER_TICK = 96;
    public static final int LEDGER_EDIT_SIZE = 512;

    private final ServerLevel level;
    private final LivingEntity caster;
    private final ApexTerrainMode mode;
    private final int cap;
    /** How deep water may be and still be boiled or frozen for good: deeper water refills itself. */
    public static final int SHALLOW_WATER = 3;

    private ApexBudget budget = new ApexBudget(PER_CAST_PER_TICK);
    private final ApexCracks cracks = new ApexCracks();
    private final List<ConjuredTerrainService.Edit> edits = new ArrayList<>();
    private int changed;
    private boolean unmetered;

    public ApexTerrain(ServerLevel level, LivingEntity caster, ApexTerrainMode mode, int cap) {
        this.level = level;
        this.caster = caster;
        this.mode = mode;
        this.cap = Math.max(0, cap);
    }

    public ApexTerrainMode mode() { return mode; }

    /** Spawn protection answers players; a creature's cast asked mobGriefing when its mode was chosen. */
    private boolean mayTouch(BlockPos pos) {
        return !(caster instanceof Player player) || level.mayInteract(player, pos);
    }

    /** Widen or narrow this session's own bucket; the server-wide bucket still binds. */
    public void perTick(int tokens) {
        if (budget.capacity() != Math.max(1, tokens)) {
            budget = new ApexBudget(tokens);
        }
    }
    /**
     * Stops counting tokens: a Primordial cast is bounded by time instead ({@code PrimordialBudget}),
     * which the token buckets, sized for Tier 5, would hold to a crawl. The cap still binds.
     */
    public void unmetered() {
        unmetered = true;
    }

    public int changed() { return changed; }
    public int remaining() { return Math.max(0, cap - changed); }

    public boolean carve(BlockPos pos) {
        return change(pos, Blocks.AIR.defaultBlockState(), false, false);
    }

    public boolean place(BlockPos pos, BlockState state) {
        return change(pos, state, true, true);
    }

    public boolean transmute(BlockPos pos, BlockState state) {
        return change(pos, state, true, false);
    }

    /** True while this session can still change a block this tick: room under its cap and a token in both buckets. */
    public boolean canSpend() {
        if (mode == ApexTerrainMode.COSMETIC || remaining() <= 0) {
            return false;
        }
        if (unmetered) {
            return true;
        }
        budget.refill(level.getGameTime());
        return budget.available() > 0 && ApexService.blockTokensLeft(level.getServer(), level.getGameTime()) > 0;
    }

    /**
     * Boils a water cell away. Real only in LASTING and only in water at most {@link #SHALLOW_WATER}
     * deep; BORROWED cannot, because its ledger cannot give a fluid back, and COSMETIC changes nothing.
     */
    public boolean evaporate(BlockPos pos) {
        return fluid(pos, Blocks.AIR.defaultBlockState(), false);
    }

    /** Sets a still fluid solid - shallow water to ice, a lava source to obsidian - on the same terms. */
    public boolean freeze(BlockPos pos, BlockState solid) {
        return fluid(pos, solid, true);
    }

    /** Melts ice to water, on the same terms: LASTING only, because the water it makes is a fluid. */
    public boolean melt(BlockPos pos) {
        if (mode != ApexTerrainMode.LASTING || !level.isLoaded(pos)) {
            return false;
        }
        BlockState before = level.getBlockState(pos);
        if (!before.is(BlockTags.ICE)) {
            return false;
        }
        return fluidEdit(pos, before, Blocks.WATER.defaultBlockState(), true, false);
    }

    private boolean fluid(BlockPos pos, BlockState replacement, boolean placement) {
        if (mode != ApexTerrainMode.LASTING || !level.isLoaded(pos)) {
            return false;
        }
        BlockState before = level.getBlockState(pos);
        FluidState fluid = before.getFluidState();
        if (!fluid.isSource() || before.getBlock() != fluid.createLegacyBlock().getBlock()) {
            return false;
        }
        if (fluid.is(FluidTags.WATER) && !shallow(pos)) {
            return false;
        }
        return fluidEdit(pos, before, replacement, placement, placement);
    }

    private boolean shallow(BlockPos pos) {
        for (int depth = 1; depth <= SHALLOW_WATER; depth++) {
            if (!level.getFluidState(pos.below(depth)).is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    private boolean fluidEdit(BlockPos pos, BlockState before, BlockState replacement, boolean placement, boolean matter) {
        if (changed >= cap || !mayTouch(pos) || ConjuredTerrainService.isHeld(level, pos)
                || ManifestGuard.isHeld(level, pos) || !take(1)) {
            return false;
        }
        if (placement) {
            BlockSnapshot snapshot = BlockSnapshot.create(level.dimension(), level, pos, Block.UPDATE_ALL);
            BlockEvent.EntityPlaceEvent event = new BlockEvent.EntityPlaceEvent(snapshot, before, caster);
            if (NeoForge.EVENT_BUS.post(event).isCanceled()) {
                return false;
            }
        } else if (caster instanceof Player player && NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, before, player)).isCanceled()) {
            return false;
        }
        if (!level.setBlock(pos, replacement, Block.UPDATE_ALL)) {
            return false;
        }
        if (matter) {
            ApexMatter.get(level).add(pos, replacement);
        }
        changed++;
        return true;
    }

    public void crack(BlockPos pos, int stage) {
        cracks.show(level, pos, stage);
    }

    private boolean change(BlockPos pos, BlockState replacement, boolean placement, boolean matter) {
        if (mode == ApexTerrainMode.COSMETIC || changed >= cap || !level.isLoaded(pos)
                || !mayTouch(pos) || ConjuredTerrainService.isHeld(level, pos)
                || ManifestGuard.isHeld(level, pos)) {
            return false;
        }
        BlockState before = level.getBlockState(pos);
        // a placement into air asks for room; anything that changes a standing block (a carve, a
        // transmute, a lining) asks what a carve asks, so no chest, portal or bedrock is ever turned
        if (before == replacement || placement && before.isAir() && !PrimordialService.raisable(level, pos)
                || !before.isAir() && !PrimordialService.carvable(level, pos)) {
            return false;
        }
        List<BlockPos> hanging = placement ? List.of() : PrimordialService.hanging(level, pos);
        if (hanging == null) {
            return false;
        }
        int editsNeeded = 1 + hanging.size();
        if (changed + editsNeeded > cap || !take(editsNeeded)) {
            return false;
        }
        if (placement) {
            BlockSnapshot snapshot = BlockSnapshot.create(level.dimension(), level, pos, Block.UPDATE_ALL);
            BlockEvent.EntityPlaceEvent event = new BlockEvent.EntityPlaceEvent(snapshot, before, caster);
            NeoForge.EVENT_BUS.post(event);
            if (event.isCanceled()) {
                giveBackBudget(editsNeeded);
                return false;
            }
        } else if (caster instanceof Player player) {
            // a creature's cast asked mobGriefing when its mode was chosen; a break event wants a player
            BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(level, pos, before, player);
            NeoForge.EVENT_BUS.post(event);
            if (event.isCanceled()) {
                giveBackBudget(editsNeeded);
                return false;
            }
        }

        boolean did;
        if (mode == ApexTerrainMode.BORROWED) {
            ConjuredTerrainService.Edit edit = edit();
            // place asks for room, so it is only for a cell that was air; a standing block is turned
            // (a transmute, a lining) through carve with its replacement, as a Skyfall crater is lined
            did = placement && before.isAir() ? PrimordialService.place(level, edit, pos, replacement)
                    : PrimordialService.carve(level, edit, pos, replacement) != null;
        } else {
            for (BlockPos neighbour : hanging) {
                level.setBlock(neighbour, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
            did = level.setBlock(pos, replacement, Block.UPDATE_ALL);
            if (did && matter) {
                ApexMatter.get(level).add(pos, replacement);
            }
        }
        if (did) {
            changed += editsNeeded;
        } else {
            giveBackBudget(editsNeeded);
        }
        return did;
    }

    private boolean take(int count) {
        if (unmetered) {
            return true;
        }
        budget.refill(level.getGameTime());
        if (count > budget.available() || !ApexService.takeBlockTokens(level.getServer(), level.getGameTime(), count)) {
            return false;
        }
        return budget.take(count);
    }

    /** Global tokens cannot be returned safely after another cast has spent behind us; local can. */
    private void giveBackBudget(int count) {
        // A cancelled claim event is rare. Leaving these few tokens spent keeps the server cap hard.
    }

    private ConjuredTerrainService.Edit edit() {
        if (edits.isEmpty() || edits.get(edits.size() - 1).size() >= LEDGER_EDIT_SIZE) {
            edits.add(ConjuredTerrainService.begin(level));
        }
        return edits.get(edits.size() - 1);
    }

    /** How many borrowed ledger edits this session still holds, each up to {@link #LEDGER_EDIT_SIZE} cells. */
    public int ledgerEdits() {
        return edits.size();
    }

    /**
     * Gives back the newest borrowed ledger edit now - the last ground taken comes back first, so a
     * session that took its ground front-ordered gives it back rim inward. False when none is left.
     */
    public boolean giveBackNewest(Predicate<BlockState> stillOurs) {
        if (edits.isEmpty()) {
            return false;
        }
        PrimordialService.giveBack(level, edits.remove(edits.size() - 1), stillOurs != null ? stillOurs : PrimordialScars::ours);
        return true;
    }

    /** End cracks and schedule borrowed cells; LASTING intentionally owns no undo ledger. */
    public void finish(int scarTicks, Predicate<BlockState> stillOurs) {
        cracks.clear(level);
        if (mode == ApexTerrainMode.BORROWED) {
            Predicate<BlockState> predicate = stillOurs != null ? stillOurs : PrimordialScars::ours;
            for (ConjuredTerrainService.Edit edit : edits) {
                ApexScars.giveBackLater(level, edit, scarTicks, predicate);
            }
        }
    }
}
