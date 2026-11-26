package com.efkrdnz.magical.magic.apex;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

/** Permanent catastrophe-placed matter: real blocks that never become free building materials. */
public final class ApexMatter extends SavedData {
    private static final String NAME = "magical_apex_matter";
    public static final int CAP = 200_000;

    private final LinkedHashMap<Long, BlockState> cells = new LinkedHashMap<>();

    private ApexMatter() {}

    public static ApexMatter get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(ApexMatter::new, ApexMatter::load), NAME);
    }

    public void add(BlockPos pos, BlockState state) {
        long key = pos.asLong();
        cells.remove(key);
        cells.put(key, state);
        while (cells.size() > CAP) {
            cells.remove(cells.keySet().iterator().next());
        }
        setDirty();
    }

    public boolean contains(BlockPos pos) {
        return cells.containsKey(pos.asLong());
    }

    public boolean remove(BlockPos pos) {
        if (cells.remove(pos.asLong()) != null) {
            setDirty();
            return true;
        }
        return false;
    }

    public int size() {
        return cells.size();
    }

    private static ApexMatter load(CompoundTag tag, HolderLookup.Provider provider) {
        ApexMatter matter = new ApexMatter();
        HolderLookup<Block> blocks = provider.lookupOrThrow(Registries.BLOCK);
        ListTag list = tag.getList("Cells", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag cell = list.getCompound(i);
            matter.cells.put(cell.getLong("Pos"), NbtUtils.readBlockState(blocks, cell.getCompound("State")));
        }
        return matter;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (Map.Entry<Long, BlockState> entry : cells.entrySet()) {
            CompoundTag cell = new CompoundTag();
            cell.putLong("Pos", entry.getKey());
            cell.put("State", NbtUtils.writeBlockState(entry.getValue()));
            list.add(cell);
        }
        tag.put("Cells", list);
        return tag;
    }
}
