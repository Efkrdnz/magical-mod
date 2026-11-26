package com.efkrdnz.magical.tower.site;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.registry.MagicalWorldgen;
import com.efkrdnz.magical.tower.site.TowerShape.Zone;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The overworld tower as a place with rules, in the one world the server is running: none of its
 * blocks may change, nobody gets in except by the door, and no magic is used on it or in it.
 *
 * <p>The tower is found, never assumed: at server start the structure start the worldgen left in
 * chunk 0, 0 is read back and the tower's corner taken off one of its slices. A world made before the
 * tower shipped, or with structures off, has no start there and no tower, and nothing in it is
 * guarded. Every question here is answered for a server level only; a client level is never guarded,
 * so a client keeps predicting what the server will then refuse and put back.
 */
public final class TowerGuard {
    /**
     * The tower in the running world: its corner, its box, its shape, where a player is put back out,
     * and the space its aura encloses (null for a blueprint that carries no aura). {@code scope} is null
     * for the real tower; a game test sets it to its own bounds, so its aura reaches nothing outside them.
     */
    record Region(BlockPos origin, BoundingBox box, TowerShape shape, BlockPos door, @Nullable AuraVolume aura, @Nullable AABB scope) {}

    /** The farthest a body's own size lets it touch the aura from. */
    static final double TOUCH_REACH = 2.0D;

    @Nullable
    private static volatile Region region;
    private static volatile boolean suspended;

    private TowerGuard() {}

    /** Reads the tower back out of the overworld, or finds there is none. */
    static void load(MinecraftServer server) {
        region = null;
        Optional<TowerBlueprint> shipped = TowerBlueprint.shipped();
        if (shipped.isEmpty()) {
            return;
        }
        ServerLevel level = server.overworld();
        Structure tower = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(MagicalWorldgen.TOWER_STRUCTURE);
        if (tower == null) {
            return;
        }
        ChunkAccess chunk = level.getChunk(0, 0, ChunkStatus.STRUCTURE_STARTS, true);
        StructureStart start = chunk == null ? null : chunk.getStartForStructure(tower);
        if (start == null || !start.isValid()) {
            MagicalMod.LOGGER.info("No overworld tower stands in this world; nothing is guarded");
            return;
        }
        BlockPos origin = null;
        for (StructurePiece piece : start.getPieces()) {
            if (piece instanceof TowerSlicePiece slice) {
                origin = slice.origin();
                break;
            }
        }
        if (origin == null) {
            return;
        }
        TowerBlueprint blueprint = shipped.get();
        TowerSite site = blueprint.site();
        BoundingBox box = new BoundingBox(origin.getX(), origin.getY(), origin.getZ(),
                origin.getX() + site.width() - 1, origin.getY() + site.height() - 1, origin.getZ() + site.depth() - 1);
        BlockPos door = origin.offset(site.spawnX(), site.spawnY(), site.spawnZ());
        BlockPos corner = origin;
        AuraVolume aura = blueprint.aura().map(a -> a.moved(corner.getX(), corner.getY(), corner.getZ())).orElse(null);
        region = new Region(origin, box, blueprint.shape(), door, aura, null);
        MagicalMod.LOGGER.info("Overworld tower guarded: {}, aura {}", box, aura);
    }

    /**
     * Game tests only: an aura standing where a test does, with a tower box no block can be in, that
     * answers only for what is inside {@code scope} - the test's own bounds - because the tests around
     * it run at the same time and a catastrophe's reach would otherwise find it from a neighbouring
     * cell. {@code null} takes it away.
     */
    static void testAura(@Nullable AuraVolume aura, @Nullable AABB scope) {
        region = aura == null ? null : new Region(BlockPos.ZERO, new BoundingBox(0, -4096, 0, 0, -4096, 0),
                TowerBlueprint.shipped().orElseThrow().shape(), BlockPos.ZERO, aura, scope);
    }

    static void clear() {
        region = null;
        suspended = false;
    }

    @Nullable
    static Region region() {
        return region;
    }

    /** {@code /magical-debug tower guard off}: lifts every rule until it is put back or the server stops. */
    static void suspend(boolean off) {
        suspended = off;
    }

    static boolean suspended() {
        return suspended;
    }

    @Nullable
    private static Region active(Level level) {
        Region at = region;
        if (at == null || suspended || level.isClientSide() || level.dimension() != Level.OVERWORLD) {
            return null;
        }
        return at;
    }

    /** Whether a block position is part of the tower's box in this level: no block there may change. */
    public static boolean protects(Level level, BlockPos pos) {
        Region at = active(level);
        return at != null && at.box().isInside(pos);
    }

    /**
     * Whether writing {@code next} at {@code pos} would change the tower: any other block, or water let
     * into a block that was dry. A state of the same block - a door opened, a lamp lit - is not a
     * change to the tower and goes through.
     */
    public static boolean refusesChange(Level level, BlockPos pos, BlockState next) {
        if (!protects(level, pos)) {
            return false;
        }
        BlockState now = level.getBlockState(pos);
        if (now.getBlock() != next.getBlock()) {
            return true;
        }
        return now.hasProperty(BlockStateProperties.WATERLOGGED) && next.hasProperty(BlockStateProperties.WATERLOGGED)
                && !now.getValue(BlockStateProperties.WATERLOGGED).equals(next.getValue(BlockStateProperties.WATERLOGGED));
    }

    /** Where an entity is with respect to the tower: outside it whenever no tower is guarded. */
    public static Zone zoneOf(Entity entity) {
        return zoneAt(entity.level(), entity.getX(), entity.getY(), entity.getZ());
    }

    /** Where a point is with respect to the tower: outside it whenever no tower is guarded. */
    public static Zone zoneAt(Level level, double x, double y, double z) {
        Region at = active(level);
        if (at == null || !at.box().isInside(Mth.floor(x), Mth.floor(y), Mth.floor(z))) {
            return Zone.OUTSIDE;
        }
        return at.shape().zone(x - at.origin().getX(), y - at.origin().getY(), z - at.origin().getZ());
    }

    /** Whether an entity stands anywhere on the tower - inside, in its doorway or on its walls - where no magic is used. */
    public static boolean forbidsMagic(Entity entity) {
        return zoneOf(entity) != Zone.OUTSIDE;
    }

    /** Whether this level has an aura at all: the cheap question asked before any other. */
    public static boolean hasAura(Level level) {
        Region at = active(level);
        return at != null && at.aura() != null;
    }

    /**
     * The aura's volume as seen from {@code from}, or null where no tower is guarded, it carries no
     * aura, or {@code from} lies outside a test aura's scope.
     */
    @Nullable
    public static AuraVolume auraAt(Level level, Vec3 from) {
        Region at = active(level);
        if (at == null || at.aura() == null || at.scope() != null && !at.scope().contains(from)) {
            return null;
        }
        return at.aura();
    }

    /**
     * Whether an entity touches the aura: its middle within half its size of the shell. Half its size
     * is capped at {@link #TOUCH_REACH}, because a body's box is often only the envelope its drawing is
     * culled by - a judgement beam's is 34 by 70 - and a body that would touch from farther than that
     * is a field or a zone, judged where its effect lands (the damage and status refusals) or, for a
     * domain or a catastrophe, by its real reach.
     */
    public static boolean touchesAura(Entity entity) {
        AuraVolume aura = auraAt(entity.level(), entity.position());
        double half = Math.min(TOUCH_REACH, Math.max(entity.getBbWidth(), entity.getBbHeight()) * 0.5D);
        return aura != null && aura.contains(entity.getX(), entity.getY() + entity.getBbHeight() * 0.5D, entity.getZ(), half);
    }

    /** Whether a point is inside the aura. */
    public static boolean inAura(Level level, Vec3 point) {
        AuraVolume aura = auraAt(level, point);
        return aura != null && aura.contains(point.x, point.y, point.z, 0.0D);
    }

    /**
     * Where a ray of magic from {@code from} to {@code to} meets the aura, or {@code to} if it never
     * does: every beam, ray and line that lands without a body to carry it ends here, so nothing
     * aimed from outside reaches in. A ray that starts inside it ends where it starts.
     */
    public static Vec3 clip(Level level, Vec3 from, Vec3 to) {
        AuraVolume aura = auraAt(level, from);
        if (aura == null) {
            return to;
        }
        double t = aura.entry(from.x, from.y, from.z, to.x, to.y, to.z);
        return t < 0.0D ? to : from.lerp(to, t);
    }

    /** {@link #forbidsMagic}, said to the player when it refuses them: every refused cast says why. */
    public static boolean allowsMagic(ServerPlayer player) {
        return allowsHands(player) && com.efkrdnz.magical.magic.skill.kinesis.soul.SpiritService.allowsMagic(player);
    }

    /** Magic the ghost hands do, which a spirit still has; says why not. */
    public static boolean allowsHands(ServerPlayer player) {
        if (!forbidsMagic(player)) {
            return true;
        }
        player.displayClientMessage(Component.translatable("message.magical.tower.no_magic"), true);
        return false;
    }
}
