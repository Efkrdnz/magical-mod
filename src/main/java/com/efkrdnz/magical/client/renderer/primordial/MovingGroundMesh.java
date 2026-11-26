package com.efkrdnz.magical.client.renderer.primordial;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.shape.MovingGround;
import com.mojang.blaze3d.buffers.BufferUsage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.Iterator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.CompiledShaderProgram;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Matrix4f;

/**
 * Ground that moves as one body (Sunder's slab, Genesis's islands - a {@link MovingGround}), drawn
 * moving. A block mass cannot be rewritten every tick, so each client copies a piece out of its own
 * world {@link MovingGround#lead} ticks before it tears loose, bakes it
 * into one vertex buffer a few thousand blocks a tick - every face that would be open air once the
 * piece stands alone, the raw underside included - and draws that buffer moving while the server takes
 * the real blocks out from under it. When it lands the drawing is held until this client has seen the
 * blocks written back, so nothing blinks.
 *
 * <p>{@link #standAt} is the copy's own ground, which {@code MovingGroundClient} carries the player on.
 */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class MovingGroundMesh {
    /** Blocks baked a client tick, so a big slab never stalls a frame - more when its lift is close. */
    private static final int BAKE_PER_TICK = 6000;
    /** The bake is done this many ticks before the lift, or the server takes the ground before it is drawn. */
    private static final int BAKE_MARGIN = 3;
    /**
     * How long a landed piece is held at most, waiting for the ground. The server keeps a cast alive
     * until its ground is written (and writes the rest if it ends early), so this is only a backstop;
     * at 80 a busy server left islands to vanish in mid-air before their blocks came back.
     */
    private static final int HOLD = 1200;
    /** How far up a copy stands while the ground under it is still being taken out. */
    private static final double PRE_RAISE = 0.02D;
    /** A drawn piece is widened this much about its middle, so its sides never fight the real ones under it. */
    private static final float INFLATE = 1.004F;
    private static final Int2ObjectOpenHashMap<Cast> CASTS = new Int2ObjectOpenHashMap<>();

    private MovingGroundMesh() {}

    /** One cast this client is drawing moving ground for. */
    static final class Cast {
        final PrimordialEntity entity;
        final MovingGround shape;
        final Piece[] pieces;
        int ox;
        int oy;
        int oz;

        Cast(PrimordialEntity entity, MovingGround shape) {
            this.entity = entity;
            this.shape = shape;
            this.pieces = new Piece[shape.pieces()];
            BlockPos at = entity.blockPosition();
            ox = at.getX();
            oy = at.getY();
            oz = at.getZ();
        }
    }

    /** One piece: its copy, its bake and its buffer. */
    static final class Piece {
        final Long2ObjectOpenHashMap<BlockState> blocks = new Long2ObjectOpenHashMap<>();
        final Long2ObjectOpenHashMap<Integer> stand = new Long2ObjectOpenHashMap<>();
        final LongArrayList order = new LongArrayList();
        int baked;
        ByteBufferBuilder bytes;
        BufferBuilder builder;
        VertexBuffer buffer;
        boolean empty;
        boolean released;

        void close() {
            if (bytes != null) {
                bytes.close();
                bytes = null;
            }
            if (buffer != null) {
                buffer.close();
                buffer = null;
            }
            released = true;
        }
    }

    // ---- the tick: copy, bake, let go ------------------------------------------------------------

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            clear();
            return;
        }
        for (PrimordialEntity entity : PrimordialCasts.live()) {
            if (entity.level() == level && !CASTS.containsKey(entity.getId())) {
                MovingGround ground = entity.movingGround();
                if (ground != null) {
                    CASTS.put(entity.getId(), new Cast(entity, ground));
                }
            }
        }
        Iterator<Cast> it = CASTS.values().iterator();
        while (it.hasNext()) {
            Cast cast = it.next();
            if (cast.entity.isRemoved() || cast.entity.level() != level) {
                for (Piece piece : cast.pieces) {
                    if (piece != null) {
                        piece.close();
                    }
                }
                it.remove();
                continue;
            }
            advance(level, minecraft.getBlockRenderer(), cast);
        }
    }

    private static void advance(ClientLevel level, BlockRenderDispatcher blocks, Cast cast) {
        int t = cast.entity.age();
        MovingGround shape = cast.shape;
        for (int p = 0; p < shape.pieces(); p++) {
            Piece piece = cast.pieces[p];
            // Copied before the server starts taking the ground away, never after: a late copy is of a hole.
            if (piece == null && t >= shape.liftAt(p) - shape.lead() && t < shape.removeFrom(p)) {
                piece = cast.pieces[p] = copy(level, cast, p);
            }
            if (piece == null || piece.released) {
                continue;
            }
            if (piece.buffer == null && !piece.empty) {
                bake(level, blocks, cast, piece, shape.removeFrom(p) - BAKE_MARGIN - t);
            }
            int land = shape.landAt(p);
            boolean groundBack = cast.entity.groundClock() >= land + 4;
            if (t >= land + HOLD || t >= land + 2 && groundBack) {
                piece.close();
            }
        }
    }

    /** Copies a piece out of this client's own world, exactly as the server will take it. */
    private static Piece copy(ClientLevel level, Cast cast, int p) {
        Piece piece = new Piece();
        MovingGround shape = cast.shape;
        // Only the piece's own footprint: scanning the whole cast for every island was a frame's worth
        // of edge noise each time one was copied.
        // pieceAt takes whole-block offsets from the aim's block, here as in the server's plan.
        double r = shape.reach(p) + 1.0D;
        int x0 = (int) Math.floor(shape.centreX(p) - r);
        int x1 = (int) Math.ceil(shape.centreX(p) + r);
        int z0 = (int) Math.floor(shape.centreZ(p) - r);
        int z1 = (int) Math.ceil(shape.centreZ(p) + r);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dx = x0; dx <= x1; dx++) {
            for (int dz = z0; dz <= z1; dz++) {
                if (shape.pieceAt(dx, dz) != p) {
                    continue;
                }
                int x = cast.ox + dx;
                int z = cast.oz + dz;
                int top = shape.topOf((cx, cz) -> level.getHeight(Heightmap.Types.WORLD_SURFACE, cx, cz), x, z, cast.oy);
                int bottom = shape.bottomOf(top, cast.oy, dx, dz);
                int standing = Math.min(level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), top + 1);
                piece.stand.put(BlockPos.asLong(x, 0, z), Integer.valueOf(standing));
                for (int y = bottom; y <= top; y++) {
                    at.set(x, y, z);
                    BlockState state = level.getBlockState(at);
                    if (MovingGround.movable(level, at, state)) {
                        long key = at.asLong();
                        piece.blocks.put(key, state);
                        piece.order.add(key);
                    }
                }
            }
        }
        piece.empty = piece.order.isEmpty();
        return piece;
    }

    /** Bakes the next share of a piece, sized to finish {@code ticksLeft} from now; uploads it when the last block is in. */
    private static void bake(ClientLevel level, BlockRenderDispatcher blocks, Cast cast, Piece piece, int ticksLeft) {
        if (piece.builder == null) {
            piece.bytes = new ByteBufferBuilder(1 << 20);
            piece.builder = new BufferBuilder(piece.bytes, VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
        }
        Island island = new Island(level, piece.blocks);
        PoseStack pose = new PoseStack();
        RandomSource random = RandomSource.create();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        int remaining = piece.order.size() - piece.baked;
        int share = Math.max(BAKE_PER_TICK, (remaining + Math.max(1, ticksLeft) - 1) / Math.max(1, ticksLeft));
        int end = Math.min(piece.order.size(), piece.baked + share);
        for (int i = piece.baked; i < end; i++) {
            long key = piece.order.getLong(i);
            at.set(key);
            BlockState state = piece.blocks.get(key);
            var model = blocks.getBlockModel(state);
            random.setSeed(state.getSeed(at));
            for (RenderType type : model.getRenderTypes(state, random, ModelData.EMPTY)) {
                pose.pushPose();
                pose.translate(at.getX() - cast.ox, at.getY() - cast.oy, at.getZ() - cast.oz);
                blocks.renderBatched(state, at, island, pose, piece.builder, true, random, ModelData.EMPTY, type);
                pose.popPose();
            }
        }
        piece.baked = end;
        if (end < piece.order.size()) {
            return;
        }
        MeshData mesh = piece.builder.build();
        piece.builder = null;
        if (mesh == null) {
            piece.empty = true;
        } else {
            piece.buffer = new VertexBuffer(BufferUsage.STATIC_WRITE);
            piece.buffer.bind();
            piece.buffer.upload(mesh);
            VertexBuffer.unbind();
        }
        piece.bytes.close();
        piece.bytes = null;
    }

    // ---- the draw --------------------------------------------------------------------------------

    @SubscribeEvent
    public static void draw(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS || CASTS.isEmpty()) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        RenderType type = RenderType.cutoutMipped();
        type.setupRenderState();
        CompiledShaderProgram shader = RenderSystem.getShader();
        if (shader != null) {
            for (Cast cast : CASTS.values()) {
                float t = cast.entity.age() + partial;
                for (int p = 0; p < cast.pieces.length; p++) {
                    Piece piece = cast.pieces[p];
                    if (piece == null || piece.buffer == null || piece.released || t < cast.shape.removeFrom(p)) {
                        continue;
                    }
                    Matrix4f view = new Matrix4f(event.getModelViewMatrix())
                            .translate((float) (cast.ox - camera.x), (float) (cast.oy - camera.y), (float) (cast.oz - camera.z))
                            .mul(placement(cast, p, t));
                    shader.setDefaultUniforms(VertexFormat.Mode.QUADS, view, event.getProjectionMatrix(), Minecraft.getInstance().getWindow());
                    if (shader.MODEL_OFFSET != null) {
                        shader.MODEL_OFFSET.set(0.0F, 0.0F, 0.0F);
                    }
                    shader.apply();
                    piece.buffer.bind();
                    piece.buffer.draw();
                    shader.clear();
                }
            }
            VertexBuffer.unbind();
        }
        type.clearRenderState();
    }

    /**
     * Where a piece is drawn at {@code t}, in the frame of its copy (block offsets from the aim's block):
     * raised by its lift, leaned and rolled by the same linear rise the server carries bodies on, and
     * widened a hair about its middle.
     */
    static Matrix4f placement(Cast cast, int p, float t) {
        MovingGround shape = cast.shape;
        double dy = t < shape.landAt(p) ? shape.dy(p, t) : shape.landing(p);
        if (t < shape.liftAt(p)) {
            // Standing in place over the ground still being taken out: a hair up, so its tops always
            // win over the real ones instead of flickering against them.
            dy += PRE_RAISE;
        }
        double kx = shape.tiltX(p, t);
        double kz = shape.tiltZ(p, t);
        // The aim itself is a fraction off its block; the rise is measured from the aim, as the server does.
        double offX = cast.ox - cast.entity.getX();
        double offZ = cast.oz - cast.entity.getZ();
        double c = dy - kx * shape.centreX(p) - kz * shape.centreZ(p) + kx * offX + kz * offZ;
        float midX = (float) (shape.centreX(p) - offX);
        float midZ = (float) (shape.centreZ(p) - offZ);
        return new Matrix4f()
                .m00(INFLATE).m30(midX * (1.0F - INFLATE))
                .m22(INFLATE).m32(midZ * (1.0F - INFLATE))
                .m01((float) kx).m21((float) kz).m31((float) c);
    }

    /**
     * The first free block over what stood on a piece's column when it was copied, or NaN where this
     * client has no copy of that column.
     */
    public static double standAt(int castId, int p, int x, int z) {
        Cast cast = CASTS.get(castId);
        Piece piece = cast == null || p >= cast.pieces.length ? null : cast.pieces[p];
        Integer stand = piece == null ? null : piece.stand.get(BlockPos.asLong(x, 0, z));
        return stand == null ? Double.NaN : stand;
    }

    /** Whether this client is still drawing a piece: copied and not yet let go because its ground is back. */
    public static boolean holding(int castId, int p) {
        Cast cast = CASTS.get(castId);
        Piece piece = cast == null || p >= cast.pieces.length ? null : cast.pieces[p];
        return piece != null && !piece.released;
    }

    /** The moving ground this client drew a cast from, or null. */
    public static MovingGround groundOf(int castId) {
        Cast cast = CASTS.get(castId);
        return cast == null ? null : cast.shape;
    }

    private static void clear() {
        for (Cast cast : CASTS.values()) {
            for (Piece piece : cast.pieces) {
                if (piece != null) {
                    piece.close();
                }
            }
        }
        CASTS.clear();
    }

    /**
     * A piece standing alone: its own copy and nothing round it, so every face that will be open air
     * once it rises is baked. Light and tint are the world's, but sky light is never let fall below
     * {@link #SKY_FLOOR}, or the underside - baked from under the ground - would be pitch black.
     */
    private static final class Island implements BlockAndTintGetter {
        private static final int SKY_FLOOR = 12;
        private final ClientLevel level;
        private final Long2ObjectOpenHashMap<BlockState> blocks;

        Island(ClientLevel level, Long2ObjectOpenHashMap<BlockState> blocks) {
            this.level = level;
            this.blocks = blocks;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            BlockState state = blocks.get(pos.asLong());
            return state == null ? Blocks.AIR.defaultBlockState() : state;
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return getBlockState(pos).getFluidState();
        }

        @Override
        public BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public float getShade(Direction direction, boolean shade) {
            return level.getShade(direction, shade);
        }

        @Override
        public LevelLightEngine getLightEngine() {
            return level.getLightEngine();
        }

        @Override
        public int getBlockTint(BlockPos pos, ColorResolver resolver) {
            return level.getBlockTint(pos, resolver);
        }

        @Override
        public int getBrightness(LightLayer layer, BlockPos pos) {
            int real = level.getBrightness(layer, pos);
            return layer == LightLayer.SKY ? Math.max(real, SKY_FLOOR) : real;
        }

        @Override
        public int getRawBrightness(BlockPos pos, int amount) {
            return Math.max(getBrightness(LightLayer.SKY, pos) - amount, getBrightness(LightLayer.BLOCK, pos));
        }

        @Override
        public int getHeight() {
            return level.getHeight();
        }

        @Override
        public int getMinY() {
            return level.getMinY();
        }
    }
}
