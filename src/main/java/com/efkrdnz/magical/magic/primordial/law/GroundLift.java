package com.efkrdnz.magical.magic.primordial.law;

import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.PrimordialCell;
import com.efkrdnz.magical.magic.primordial.PrimordialTerrain;
import com.efkrdnz.magical.magic.primordial.shape.MovingGround;
import com.efkrdnz.magical.mixin.ServerGamePacketListenerImplAccessor;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * The server half of {@link MovingGround}: what a lifting piece takes out of the ground and puts back
 * where it lands, and every body standing on it carried while it moves. A law that moves ground owns
 * one of these and hands it its custom cells and its bodies.
 *
 * <ul>
 *   <li>{@link #capture} reads the ground round the aim once, as the law begins: the surface the plan
 *       is built over, and what bodies stand on.</li>
 *   <li>A LIFT cell takes a {@link MovingGround#movable} block away and keeps it; a DROP cell writes what
 *       was kept {@link MovingGround#landing} blocks off where it stood, through the law's own touch
 *       ({@code landed}).</li>
 *   <li>{@link #carry} holds a body on its piece: a mob is put there, a player is moved by their own
 *       client, and the server only keeps them from being kicked as a flyer and forgives the fall.</li>
 * </ul>
 */
final class GroundLift {
    /** Mobs keep being carried a few ticks past the landing, while the blocks under them are written. */
    static final int SETTLE = 6;

    private final PrimordialEntity cast;
    private final MovingGround shape;
    private final BiFunction<BlockState, BlockPos, BlockState> landed;
    private final Long2ObjectOpenHashMap<BlockState> lifted = new Long2ObjectOpenHashMap<>();
    private final IntOpenHashSet[] carried;
    private int reach;
    private int size;
    private int ox;
    private int oy;
    private int oz;
    private int[] surface;
    private int[] stand;

    GroundLift(PrimordialEntity cast, MovingGround shape, BiFunction<BlockState, BlockPos, BlockState> landed) {
        this.cast = cast;
        this.shape = shape;
        this.landed = landed;
        this.carried = new IntOpenHashSet[shape.pieces()];
        for (int i = 0; i < carried.length; i++) {
            carried[i] = new IntOpenHashSet();
        }
    }

    /** Reads the ground round the aim once: the surface (WORLD_SURFACE) and what bodies stand on (MOTION_BLOCKING). */
    void capture(ServerLevel level) {
        if (surface != null) {
            return;
        }
        BlockPos at = cast.blockPosition();
        ox = at.getX();
        oy = at.getY();
        oz = at.getZ();
        reach = (int) Math.ceil(shape.extent());
        size = reach * 2 + 1;
        surface = new int[size * size];
        stand = new int[size * size];
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                int i = (dx + reach) * size + dz + reach;
                surface[i] = level.getHeight(Heightmap.Types.WORLD_SURFACE, ox + dx, oz + dz);
                stand[i] = level.getHeight(Heightmap.Types.MOTION_BLOCKING, ox + dx, oz + dz);
            }
        }
    }

    boolean captured() {
        return surface != null;
    }

    int ox() { return ox; }
    int oy() { return oy; }
    int oz() { return oz; }

    /** The captured surface, for the plan; outside the capture, the aim's height. Safe to read off-thread. */
    MovingGround.Heights heights() {
        int[] heights = surface;
        int r = reach;
        int n = size;
        int x0 = ox;
        int y0 = oy;
        int z0 = oz;
        return (x, z) -> {
            int dx = x - x0;
            int dz = z - z0;
            return Math.abs(dx) > r || Math.abs(dz) > r ? y0 : heights[(dx + r) * n + dz + r];
        };
    }

    /** The first free block over what a body stood on at the start, at a column, no higher than the piece. */
    double standAt(int x, int z) {
        int dx = x - ox;
        int dz = z - oz;
        if (Math.abs(dx) > reach || Math.abs(dz) > reach) {
            return oy;
        }
        int i = (dx + reach) * size + dz + reach;
        return Math.min(stand[i], shape.topOf((cx, cz) -> surface[i], x, z, oy) + 1);
    }

    boolean carrying(int piece, int id) {
        return carried[piece].contains(id);
    }

    /** The bodies, and the caster too: a caster stands on their own ground and is carried with it. */
    List<LivingEntity> withOwner(List<LivingEntity> bodies) {
        if (!(cast.owner() instanceof LivingEntity owner) || bodies.contains(owner) || owner.level() != cast.level()) {
            return bodies;
        }
        List<LivingEntity> all = new ArrayList<>(bodies);
        all.add(owner);
        return all;
    }

    /** Whether the ground a piece lands as has been written: every cell of its landing applied. */
    boolean groundBack(int p) {
        return cast.groundClock() >= shape.landAt(p) + 4;
    }

    /** Whether a piece holds its riders at {@code age}: from its ground's removal until that ground is written back. */
    boolean holding(int p, int age) {
        return surface != null && age >= shape.removeFrom(p) && (age < shape.landAt(p) + SETTLE || !groundBack(p));
    }

    /**
     * Whether a planned cell must still be written when the cast ends early: a lift or drop of a piece
     * whose ground has started coming out. Its blocks are held nowhere but here, so a drop left
     * unwritten is ground lost; a piece not yet touched stays where it stands.
     */
    boolean finishes(int payload, int age) {
        if (PrimordialCell.op(payload) != PrimordialCell.CUSTOM) {
            return false;
        }
        int piece = MovingGround.pieceOf(PrimordialCell.arg(payload));
        return piece >= 0 && piece < shape.pieces() && age >= shape.removeFrom(piece);
    }

    /**
     * Holds every body standing on a moving piece on its surface, from the removal of its ground until
     * that ground is written back where it landed. Each body's piece is asked once a tick.
     */
    void carry(List<LivingEntity> bodies, int age) {
        if (surface == null) {
            return;
        }
        for (LivingEntity body : bodies) {
            double dx = body.getX() - cast.getX();
            double dz = body.getZ() - cast.getZ();
            int here = shape.pieceAt(dx, dz);
            for (int p = 0; p < carried.length; p++) {
                if (p != here) {
                    carried[p].remove(body.getId());
                }
            }
            if (here < 0) {
                continue;
            }
            if (holding(here, age)) {
                carryOne(body, here, dx, dz, age);
            } else {
                carried[here].remove(body.getId());
            }
        }
    }

    private void carryOne(LivingEntity body, int p, double dx, double dz, int age) {
        IntOpenHashSet on = carried[p];
        double top = standAt(body.getBlockX(), body.getBlockZ())
                + (age < shape.landAt(p) ? shape.lift(p, dx, dz, age) : shape.landing(p));
        double y = body.getY();
        boolean was = on.contains(body.getId());
        if (y > top + 0.3D || y < top - (was ? 3.0D : 1.5D)) {
            if (y < top - 3.0D) {
                on.remove(body.getId());
            }
            return;
        }
        on.add(body.getId());
        body.fallDistance = 0.0F;
        if (body instanceof ServerPlayer player) {
            if (player.connection != null) {
                ((ServerGamePacketListenerImplAccessor) player.connection).magical$setAboveGroundTickCount(0);
            }
            return;
        }
        body.setPos(body.getX(), top, body.getZ());
        Vec3 v = body.getDeltaMovement();
        body.setDeltaMovement(v.x, age < shape.landAt(p) ? Math.max(0.0D, shape.velocity(p, age)) : 0.0D, v.z);
        body.setOnGround(true);
    }

    /** The rule for the LIFT and DROP cells {@link MovingGround#planColumn} plans. */
    PrimordialTerrain.Custom custom() {
        return new PrimordialTerrain.Custom() {
            @Override
            public BlockState replace(ServerLevel level, BlockPos pos, BlockState standing, int arg) {
                if (MovingGround.what(arg) == MovingGround.LIFT) {
                    return MovingGround.movable(level, pos, standing) ? Blocks.AIR.defaultBlockState() : null;
                }
                int from = pos.getY() - shape.landing(MovingGround.pieceOf(arg));
                BlockState kept = lifted.get(BlockPos.asLong(pos.getX(), from, pos.getZ()));
                return kept == null ? null : landed.apply(kept, pos);
            }

            @Override
            public void applied(ServerLevel level, BlockPos pos, BlockState was, BlockState now, int arg) {
                if (MovingGround.what(arg) == MovingGround.LIFT) {
                    lifted.put(pos.asLong(), was);
                }
            }
        };
    }
}
