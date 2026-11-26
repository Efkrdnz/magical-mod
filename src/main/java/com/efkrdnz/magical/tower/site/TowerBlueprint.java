package com.efkrdnz.magical.tower.site;

import com.efkrdnz.magical.entity.TowerAuraEntity;
import com.efkrdnz.magical.magic.service.Bodies;
import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.SimpleBitStorage;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import org.slf4j.Logger;

/**
 * The overworld tower as the builder left it: every block of one box, its block entities and the
 * entities standing in it (the Tower Aura among them, with its radius, crown and height), read out of
 * the world it was built in by {@code /magical-debug tower export} and shipped in the mod as one
 * gzipped NBT file.
 *
 * <p>Not a {@code StructureTemplate}, on purpose. A template copies every block of itself, through
 * its processors, each time it is placed into one chunk's box, and the template manager keeps every
 * template it has loaded for good; a box of a hundred by four hundred by a hundred is four million
 * cells, so a tower placed as one template copied four million cells for each of its fifty chunks and
 * held them forever. Here the cells are one bit-packed array read in place, a few megabytes, and
 * {@link #placeInto} reads only the column of the chunk it is given.
 *
 * <p>File: {@code Format}, {@code DataVersion}, {@code Size} {w, h, d}, {@code Source} (the box's
 * lowest corner in the world it came from), {@code Spawn} (relative to that corner), {@code Palette}
 * (block states), {@code Bits} and {@code Blocks} (indices into the palette, index
 * {@code (y * d + z) * w + x}), {@code BlockEntities} ({@code I}, {@code Nbt}) and {@code Entities}
 * ({@code Nbt}, positions still those of the source world).
 */
public final class TowerBlueprint {
    /** Where the shipped tower lives on the classpath. */
    public static final String RESOURCE = "/data/magical/tower_site/tower.nbt";
    private static final int FORMAT = 1;
    private static final String AURA_ID = "magical:tower_aura";
    private static final Logger LOGGER = LogUtils.getLogger();

    private final int width;
    private final int height;
    private final int depth;
    private final BlockPos source;
    private final BlockPos spawn;
    private final BlockState[] palette;
    private final SimpleBitStorage blocks;
    private final Int2ObjectOpenHashMap<CompoundTag> blockEntities;
    private final List<CompoundTag> entities;
    @Nullable
    private TowerShape shape;

    private TowerBlueprint(int width, int height, int depth, BlockPos source, BlockPos spawn, BlockState[] palette,
            SimpleBitStorage blocks, Int2ObjectOpenHashMap<CompoundTag> blockEntities, List<CompoundTag> entities) {
        this.width = width;
        this.height = height;
        this.depth = depth;
        this.source = source;
        this.spawn = spawn;
        this.palette = palette;
        this.blocks = blocks;
        this.blockEntities = blockEntities;
        this.entities = List.copyOf(entities);
    }

    private static final Map<String, Optional<TowerBlueprint>> RESOURCES = new ConcurrentHashMap<>();

    /** The tower the mod ships, loaded once; empty when there is none or it cannot be read. */
    public static Optional<TowerBlueprint> shipped() {
        return resource(RESOURCE);
    }

    /** Any blueprint shipped on the classpath at {@code path}, loaded once; empty when there is none or it cannot be read. */
    public static Optional<TowerBlueprint> resource(String path) {
        return RESOURCES.computeIfAbsent(path, TowerBlueprint::read);
    }

    private static Optional<TowerBlueprint> read(String path) {
        try (InputStream in = TowerBlueprint.class.getResourceAsStream(path)) {
            if (in == null) {
                LOGGER.info("No blueprint is shipped at {}", path);
                return Optional.empty();
            }
            TowerBlueprint blueprint = load(NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap()));
            LOGGER.info("Blueprint {} loaded: {}x{}x{}, {} block states, {} block entities, {} entities", path,
                    blueprint.width, blueprint.height, blueprint.depth, blueprint.palette.length,
                    blueprint.blockEntities.size(), blueprint.entities.size());
            return Optional.of(blueprint);
        } catch (IOException | RuntimeException e) {
            LOGGER.error("The blueprint at {} could not be read", path, e);
            return Optional.empty();
        }
    }

    public TowerSite site() {
        return new TowerSite(width, height, depth, spawn.getX(), spawn.getY(), spawn.getZ());
    }

    /** The tower's inside, walls and door, measured off its own blocks the first time they are asked for. */
    public synchronized TowerShape shape() {
        if (shape == null) {
            shape = TowerShape.measure((x, y, z) -> !palette[blocks.get(index(x, y, z))].isAir(),
                    width, height, depth, spawn.getX() + 0.5D, spawn.getZ() + 0.5D);
            LOGGER.info("Overworld tower measured: {}", shape.describeGate());
        }
        return shape;
    }

    /**
     * The Tower Aura the builder left standing, measured from the box's lowest corner, or empty if
     * the blueprint carries none. Read off the saved entity rather than the live one, so the volume is
     * known before its chunk is loaded and stays where it was built even if the live aura is moved.
     */
    public Optional<AuraVolume> aura() {
        for (CompoundTag saved : entities) {
            if (!AURA_ID.equals(saved.getString("id"))) {
                continue;
            }
            ListTag pos = saved.getList("Pos", Tag.TAG_DOUBLE);
            float bottom = saved.contains("Radius") ? saved.getFloat("Radius") : 26.0F;
            float top = saved.contains("TopRadius") ? saved.getFloat("TopRadius") : bottom;
            float tall = saved.contains("Height") ? saved.getFloat("Height") : 320.0F;
            return Optional.of(new AuraVolume(pos.getDouble(0) - source.getX(), pos.getDouble(1) - source.getY(),
                    pos.getDouble(2) - source.getZ(), bottom, top, tall));
        }
        return Optional.empty();
    }

    private int index(int x, int y, int z) {
        return (y * depth + z) * width + x;
    }

    public void placeInto(WorldGenLevel level, BlockPos origin, BoundingBox clip) {
        placeInto(level, origin, clip, false);
    }

    /**
     * Writes the part of the blueprint that falls inside {@code clip}, with the box's lowest corner at
     * {@code origin}: its blocks, their block entities and every entity whose feet are in the clip's
     * columns. A cell that already holds the state is left alone, so the box's air costs nothing where
     * the ground was already open.
     *
     * <p>{@code turned} places it turned half a circle about the box's middle: a cell reads the cell
     * across from it, block states turn with {@code Rotation.CLOCKWISE_180}, and entities are carried
     * across and turned.
     */
    public void placeInto(WorldGenLevel level, BlockPos origin, BoundingBox clip, boolean turned) {
        int x0 = Math.max(clip.minX(), origin.getX());
        int y0 = Math.max(clip.minY(), origin.getY());
        int z0 = Math.max(clip.minZ(), origin.getZ());
        int x1 = Math.min(clip.maxX(), origin.getX() + width - 1);
        int y1 = Math.min(clip.maxY(), origin.getY() + height - 1);
        int z1 = Math.min(clip.maxZ(), origin.getZ() + depth - 1);
        if (x0 > x1 || y0 > y1 || z0 > z1) {
            return;
        }
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = y0; y <= y1; y++) {
            for (int z = z0; z <= z1; z++) {
                for (int x = x0; x <= x1; x++) {
                    int i = index(turn(x - origin.getX(), width, turned), y - origin.getY(), turn(z - origin.getZ(), depth, turned));
                    BlockState state = palette[blocks.get(i)];
                    if (turned) {
                        state = state.rotate(Rotation.CLOCKWISE_180);
                    }
                    at.set(x, y, z);
                    // Air in the floor layer is ground the builder never floored: the land keeps it.
                    if (y == origin.getY() && state.isAir() || level.getBlockState(at) == state) {
                        continue;
                    }
                    level.setBlock(at, state, 2);
                    CompoundTag data = blockEntities.get(i);
                    if (data != null) {
                        BlockEntity entity = level.getBlockEntity(at);
                        if (entity != null) {
                            entity.loadWithComponents(data.copy(), level.registryAccess());
                        }
                    }
                }
            }
        }
        placeEntities(level, origin, x0, z0, x1, z1, turned);
    }

    /** Which cell a box of {@code size} reads at {@code local}: the cell itself, or the one across its middle. */
    static int turn(int local, int size, boolean turned) {
        return turned ? size - 1 - local : local;
    }

    private void placeEntities(WorldGenLevel level, BlockPos origin, int x0, int z0, int x1, int z1, boolean turned) {
        for (CompoundTag saved : entities) {
            ListTag pos = saved.getList("Pos", Tag.TAG_DOUBLE);
            double lx = pos.getDouble(0) - source.getX();
            double lz = pos.getDouble(2) - source.getZ();
            double x = origin.getX() + (turned ? width - lx : lx);
            double y = pos.getDouble(1) - source.getY() + origin.getY();
            double z = origin.getZ() + (turned ? depth - lz : lz);
            int bx = Mth.floor(x);
            int bz = Mth.floor(z);
            if (bx < x0 || bx > x1 || bz < z0 || bz > z1) {
                continue;
            }
            CompoundTag tag = saved.copy();
            tag.put("Pos", doubles(x, y, z));
            if (tag.contains("TileX")) {
                tag.putInt("TileX", origin.getX() + turn(tag.getInt("TileX") - source.getX(), width, turned));
                tag.putInt("TileY", origin.getY() + tag.getInt("TileY") - source.getY());
                tag.putInt("TileZ", origin.getZ() + turn(tag.getInt("TileZ") - source.getZ(), depth, turned));
            }
            EntityType.create(tag, level.getLevel(), EntitySpawnReason.STRUCTURE).ifPresent(entity -> {
                float yaw = turned ? entity.rotate(Rotation.CLOCKWISE_180) : entity.getYRot();
                entity.moveTo(x, y, z, yaw, entity.getXRot());
                level.addFreshEntityWithPassengers(entity);
            });
        }
    }

    private static ListTag doubles(double... values) {
        ListTag list = new ListTag();
        for (double value : values) {
            list.add(DoubleTag.valueOf(value));
        }
        return list;
    }

    /**
     * Reads the box from {@code min} to {@code max} (inclusive) out of {@code level}: every block,
     * every block entity, and every entity whose feet are inside it except players, dropped items,
     * experience and a mind's figments. Layers of nothing but air at the top are left off. What was found is written to
     * {@code report}, one line each, for the builder to check.
     */
    public static TowerBlueprint capture(ServerLevel level, BlockPos min, BlockPos max, BlockPos spawnAt, List<String> report) {
        int w = max.getX() - min.getX() + 1;
        int d = max.getZ() - min.getZ() + 1;
        int top = topLayer(level, min, max);
        int h = top - min.getY() + 1;
        if (h < 1) {
            throw new IllegalArgumentException("There is nothing but air in that box");
        }
        Object2IntLinkedOpenHashMap<BlockState> ids = new Object2IntLinkedOpenHashMap<>();
        int[] cells = new int[w * h * d];
        Int2ObjectOpenHashMap<CompoundTag> blockEntities = new Int2ObjectOpenHashMap<>();
        Object2IntOpenHashMap<BlockState> floor = new Object2IntOpenHashMap<>();
        int solid = 0;
        int lowX = Integer.MAX_VALUE;
        int lowZ = Integer.MAX_VALUE;
        int highX = Integer.MIN_VALUE;
        int highZ = Integer.MIN_VALUE;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = 0; y < h; y++) {
            for (int z = 0; z < d; z++) {
                for (int x = 0; x < w; x++) {
                    at.set(min.getX() + x, min.getY() + y, min.getZ() + z);
                    BlockState state = level.getBlockState(at);
                    int id = ids.computeIfAbsent(state, s -> ids.size());
                    int i = (y * d + z) * w + x;
                    cells[i] = id;
                    if (y == 0) {
                        floor.addTo(state, 1);
                    }
                    if (!state.isAir()) {
                        solid++;
                        if (y > 0) {
                            lowX = Math.min(lowX, at.getX());
                            highX = Math.max(highX, at.getX());
                            lowZ = Math.min(lowZ, at.getZ());
                            highZ = Math.max(highZ, at.getZ());
                        }
                    }
                    if (state.hasBlockEntity()) {
                        BlockEntity entity = level.getBlockEntity(at);
                        if (entity != null) {
                            CompoundTag data = entity.saveWithId(level.registryAccess());
                            data.remove("x");
                            data.remove("y");
                            data.remove("z");
                            blockEntities.put(i, data);
                        }
                    }
                }
            }
        }
        BlockState[] palette = ids.keySet().toArray(BlockState[]::new);
        SimpleBitStorage blocks = new SimpleBitStorage(bits(palette.length), cells.length);
        for (int i = 0; i < cells.length; i++) {
            blocks.set(i, cells[i]);
        }
        List<CompoundTag> entities = captureEntities(level, min, new BlockPos(max.getX(), top, max.getZ()), report);
        BlockPos spawn = spawnAt.subtract(min);

        report.add("Box " + w + " x " + h + " x " + d + " from " + min.toShortString()
                + (top < max.getY() ? " (empty above y " + top + ")" : ""));
        report.add(solid + " solid blocks, " + palette.length + " block states, " + blockEntities.size() + " block entities");
        if (lowX != Integer.MAX_VALUE) {
            report.add("Above the floor the build spans x " + lowX + ".." + highX + ", z " + lowZ + ".." + highZ);
        }
        report.add("Floor layer (y " + min.getY() + "): " + histogram(floor));
        report.add("Spawn " + spawnAt.toShortString() + " is " + spawn.toShortString() + " from the lowest corner");
        return new TowerBlueprint(w, h, d, min, spawn, palette, blocks, blockEntities, entities);
    }

    private static int topLayer(ServerLevel level, BlockPos min, BlockPos max) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = max.getY(); y >= min.getY(); y--) {
            for (int z = min.getZ(); z <= max.getZ(); z++) {
                for (int x = min.getX(); x <= max.getX(); x++) {
                    if (!level.getBlockState(at.set(x, y, z)).isAir()) {
                        return y;
                    }
                }
            }
        }
        return min.getY() - 1;
    }

    private static List<CompoundTag> captureEntities(ServerLevel level, BlockPos min, BlockPos max, List<String> report) {
        AABB box = new AABB(min.getX(), min.getY(), min.getZ(), max.getX() + 1, max.getY() + 1, max.getZ() + 1);
        List<CompoundTag> found = new ArrayList<>();
        Map<String, Integer> kinds = new TreeMap<>();
        for (Entity entity : Bodies.around(level, null, box, e -> !(e instanceof Player)
                && !(e instanceof ItemEntity) && !(e instanceof ExperienceOrb) && !e.isPassenger())) {
            if (!box.contains(entity.position())) {
                continue;
            }
            CompoundTag tag = new CompoundTag();
            if (!entity.save(tag)) {
                continue;
            }
            tag.remove("UUID");
            found.add(tag);
            kinds.merge(EntityType.getKey(entity.getType()).toString(), 1, Integer::sum);
            if (entity instanceof TowerAuraEntity aura) {
                report.add("Tower Aura at " + String.format("%.2f %.2f %.2f", aura.getX(), aura.getY(), aura.getZ())
                        + ": Radius " + aura.radius() + ", TopRadius " + aura.topRadius() + ", Height " + aura.height());
            }
        }
        report.add(found.isEmpty() ? "No entities in the box" : "Entities: " + kinds);
        return found;
    }

    private static String histogram(Object2IntOpenHashMap<BlockState> counts) {
        StringBuilder out = new StringBuilder();
        counts.object2IntEntrySet().stream()
                .sorted(Comparator.comparingInt(e -> -e.getIntValue()))
                .limit(6)
                .forEach(e -> out.append(out.isEmpty() ? "" : ", ")
                        .append(BuiltInRegistries.BLOCK.getKey(e.getKey().getBlock()).getPath()).append(' ').append(e.getIntValue()));
        return out.toString();
    }

    private static int bits(int states) {
        return Math.max(1, Mth.ceillog2(states));
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Format", FORMAT);
        tag.putInt("DataVersion", SharedConstants.getCurrentVersion().getDataVersion().getVersion());
        tag.putIntArray("Size", new int[] {width, height, depth});
        tag.putIntArray("Source", new int[] {source.getX(), source.getY(), source.getZ()});
        tag.putIntArray("Spawn", new int[] {spawn.getX(), spawn.getY(), spawn.getZ()});
        ListTag states = new ListTag();
        for (BlockState state : palette) {
            states.add(NbtUtils.writeBlockState(state));
        }
        tag.put("Palette", states);
        tag.putInt("Bits", blocks.getBits());
        tag.putLongArray("Blocks", blocks.getRaw());
        ListTag withData = new ListTag();
        blockEntities.int2ObjectEntrySet().stream()
                .sorted(Comparator.comparingInt(Int2ObjectMap.Entry::getIntKey))
                .forEach(e -> {
                    CompoundTag entry = new CompoundTag();
                    entry.putInt("I", e.getIntKey());
                    entry.put("Nbt", e.getValue());
                    withData.add(entry);
                });
        tag.put("BlockEntities", withData);
        ListTag standing = new ListTag();
        for (CompoundTag entity : entities) {
            CompoundTag entry = new CompoundTag();
            entry.put("Nbt", entity);
            standing.add(entry);
        }
        tag.put("Entities", standing);
        return tag;
    }

    static TowerBlueprint load(CompoundTag tag) {
        if (tag.getInt("Format") != FORMAT) {
            throw new IllegalArgumentException("Unknown tower blueprint format " + tag.getInt("Format"));
        }
        int version = SharedConstants.getCurrentVersion().getDataVersion().getVersion();
        if (tag.getInt("DataVersion") != version) {
            LOGGER.warn("The overworld tower was exported at data version {} and is read at {}; blocks are not upgraded",
                    tag.getInt("DataVersion"), version);
        }
        int[] size = tag.getIntArray("Size");
        int[] source = tag.getIntArray("Source");
        int[] spawn = tag.getIntArray("Spawn");
        ListTag states = tag.getList("Palette", Tag.TAG_COMPOUND);
        BlockState[] palette = new BlockState[states.size()];
        for (int i = 0; i < palette.length; i++) {
            palette[i] = NbtUtils.readBlockState(BuiltInRegistries.BLOCK, states.getCompound(i));
        }
        int cells = size[0] * size[1] * size[2];
        SimpleBitStorage blocks = new SimpleBitStorage(tag.getInt("Bits"), cells, tag.getLongArray("Blocks"));
        for (int i = 0; i < cells; i++) {
            if (blocks.get(i) >= palette.length) {
                throw new IllegalArgumentException("Cell " + i + " names state " + blocks.get(i) + " of " + palette.length);
            }
        }
        Int2ObjectOpenHashMap<CompoundTag> blockEntities = new Int2ObjectOpenHashMap<>();
        ListTag withData = tag.getList("BlockEntities", Tag.TAG_COMPOUND);
        for (int i = 0; i < withData.size(); i++) {
            CompoundTag entry = withData.getCompound(i);
            blockEntities.put(entry.getInt("I"), entry.getCompound("Nbt"));
        }
        List<CompoundTag> entities = new ArrayList<>();
        ListTag standing = tag.getList("Entities", Tag.TAG_COMPOUND);
        for (int i = 0; i < standing.size(); i++) {
            entities.add(standing.getCompound(i).getCompound("Nbt"));
        }
        return new TowerBlueprint(size[0], size[1], size[2], new BlockPos(source[0], source[1], source[2]),
                new BlockPos(spawn[0], spawn[1], spawn[2]), palette, blocks, blockEntities, entities);
    }
}
