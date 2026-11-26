package com.efkrdnz.magical.magic.primordial.shape;

import com.efkrdnz.magical.magic.primordial.PrimordialCell;
import com.efkrdnz.magical.magic.primordial.PrimordialEdits;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Ground that tears loose and moves as one body: Sunder's slab, Genesis's islands. Pure, and read by
 * everything that has to agree about it - the server's plan of edits and its carrying of bodies, each
 * client's copy and drawing of the moving mass, and the client that carries its own player.
 *
 * <p>Places are offsets {@code (dx, dz)} from the aim, in world axes. A piece is lifted out of the
 * ground at {@link #liftAt} (its blocks taken away under the clients' drawing of it), moves by
 * {@link #lift}, and at {@link #landAt} is written back {@link #landing} blocks above where it stood
 * (negative: below).
 */
public interface MovingGround {
    /** What a law's custom cell does: take a block up with its piece, or put it down where the piece lands. */
    int LIFT = 1;
    int DROP = 2;

    static int custom(int what, int piece) {
        return what | piece << 4;
    }

    static int what(int arg) {
        return arg & 0xF;
    }

    static int pieceOf(int arg) {
        return arg >> 4;
    }

    /**
     * Whether a block goes up with its piece: everything solid or standing, but no fluid, nothing that
     * holds a block entity, nothing unbreakable and no portal. The server takes exactly these and every
     * client draws exactly these.
     */
    static boolean movable(BlockGetter level, BlockPos pos, BlockState state) {
        return !state.isAir() && !(state.getBlock() instanceof LiquidBlock) && !state.hasBlockEntity()
                && state.getDestroySpeed(level, pos) >= 0.0F && !state.is(BlockTags.PORTALS);
    }

    /** The height of the ground at a column: the first free block above it. */
    @FunctionalInterface
    interface Heights {
        int top(int x, int z);
    }

    int pieces();

    /** The piece a column belongs to, or -1. */
    int pieceAt(double dx, double dz);

    int liftAt(int piece);

    int landAt(int piece);

    /**
     * How many ticks before its lift a piece's blocks start being taken out of the ground. Every
     * client draws its copy standing in place over them from then on - the same blocks in the same
     * place, so nothing shows - which spreads the removal over this many ticks more than the lift
     * itself and keeps a slow server's backlog under the drawing instead of beside it. Must be well
     * under {@link #lead}, which is when a client copies the piece.
     */
    default int prelift() {
        return 0;
    }

    /** The tick a piece's blocks start being taken out from under its drawing. */
    default int removeFrom(int piece) {
        return liftAt(piece) - prelift();
    }

    /** How far from its own middle a piece reaches: the bounds a client scans to copy it. */
    default double reach(int piece) {
        return pieceReach();
    }

    /** How far up from where it stood a piece is written back when it lands; negative is down. */
    int landing(int piece);

    /** How long before its lift a client copies a piece to draw it. */
    int lead();

    /** How far every piece reaches from the aim, horizontally. */
    double extent();

    /** How far up a piece's middle is at {@code t} (before its lift 0, from its landing {@link #landing}). */
    double dy(int piece, double t);

    /** The piece's lean: how much the ground rises per block along x, and along z. */
    double tiltX(int piece, double t);

    double tiltZ(int piece, double t);

    double centreX(int piece);

    double centreZ(int piece);

    /** How far from its middle a piece's farthest column is. */
    double pieceReach();

    /** The highest block of a column a piece takes. */
    int topOf(Heights heights, int x, int z, int oy);

    /** The lowest block of a column a piece takes, given the highest. */
    int bottomOf(int top, int oy, double dx, double dz);

    /** How far up a piece is at a place on it, its lean included. */
    default double lift(int piece, double dx, double dz, double t) {
        return dy(piece, t) + tiltX(piece, t) * (dx - centreX(piece)) + tiltZ(piece, t) * (dz - centreZ(piece));
    }

    /** How fast a piece's middle is rising at {@code t}, blocks a tick. */
    default double velocity(int piece, double t) {
        return dy(piece, t + 1.0D) - dy(piece, t);
    }

    default boolean airborne(int piece, double t) {
        return t >= liftAt(piece) && t < landAt(piece);
    }

    /**
     * Every block of one column of a piece: taken up from {@link #removeFrom} to a few ticks after its
     * lift (the middle first, the rim last) and put down where it lands, a little later toward the rim.
     */
    default void planColumn(PrimordialEdits.Builder edits, int piece, double dx, double dz, int x, int z, int bottom, int top) {
        double far = Math.min(1.0D, Math.hypot(dx - centreX(piece), dz - centreZ(piece)) / Math.max(1.0D, reach(piece)));
        int from = removeFrom(piece);
        int lifted = from + (int) Math.round((liftAt(piece) + 6 - from) * far);
        int landed = landAt(piece) + (int) Math.round(3.0D * far);
        int shift = landing(piece);
        int up = PrimordialCell.of(PrimordialCell.CUSTOM, custom(LIFT, piece));
        int down = PrimordialCell.of(PrimordialCell.CUSTOM, custom(DROP, piece));
        for (int y = bottom; y <= top; y++) {
            edits.add(BlockPos.asLong(x, y, z), lifted, up);
            edits.add(BlockPos.asLong(x, y + shift, z), landed, down);
        }
    }
}
