package com.efkrdnz.magical.magic;

import com.efkrdnz.magical.registry.MagicalAttachments;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/** What the Rend hands' slit opens on: kept on death, with the registry its items need ({@code MagicalAttachments.SPACE_RIFT}). */
public final class SpaceArsenalStorage extends SimpleContainer {
    public static final int SLOT_COUNT = 54;
    public static final int SLOT_CAPACITY = 999;
    private static final String DATA_KEY = "MagicalSpaceRift";
    private static final String ITEMS_KEY = "Items";

    public SpaceArsenalStorage() {
        super(SLOT_COUNT);
    }

    /** The one container a player has. What an old save kept outside it is taken in here, once. */
    public static SpaceArsenalStorage of(ServerPlayer owner) {
        SpaceArsenalStorage storage = owner.getData(MagicalAttachments.SPACE_RIFT);
        CompoundTag old = owner.getPersistentData();
        if (old.contains(DATA_KEY, Tag.TAG_COMPOUND)) {
            storage.take(old.getCompound(DATA_KEY), owner.registryAccess());
            old.remove(DATA_KEY);
        }
        return storage;
    }

    /** The wielder's other container, the one their public slit opens on for anybody. */
    public static SpaceArsenalStorage shared(ServerPlayer owner) {
        return owner.getData(MagicalAttachments.SPACE_RIFT_SHARED);
    }

    @Override
    public int getMaxStackSize() {
        return SLOT_CAPACITY;
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return SLOT_CAPACITY;
    }

    @Override
    public void setItem(int index, ItemStack stack) {
        if (!stack.isEmpty() && stack.getCount() > SLOT_CAPACITY) {
            stack = stack.copyWithCount(SLOT_CAPACITY);
        }
        super.setItem(index, stack);
    }

    public static SpaceArsenalStorage load(CompoundTag tag, HolderLookup.Provider lookup) {
        SpaceArsenalStorage storage = new SpaceArsenalStorage();
        storage.take(tag, lookup);
        return storage;
    }

    /** One of its own, for a respawn. */
    public SpaceArsenalStorage copy() {
        SpaceArsenalStorage copy = new SpaceArsenalStorage();
        for (int slot = 0; slot < getContainerSize(); slot++) {
            copy.getItems().set(slot, getItem(slot).copy());
        }
        return copy;
    }

    /** Puts it away, what stacks on what is like it and the rest where there is room; what did not fit. */
    public ItemStack store(ItemStack stack) {
        ItemStack left = stack.copy();
        if (left.isStackable()) {
            for (int slot = 0; slot < getContainerSize() && !left.isEmpty(); slot++) {
                ItemStack there = getItem(slot);
                if (!there.isEmpty() && ItemStack.isSameItemSameComponents(there, left)) {
                    there.grow(left.split(Math.max(0, SLOT_CAPACITY - there.getCount())).getCount());
                }
            }
        }
        for (int slot = 0; slot < getContainerSize() && !left.isEmpty(); slot++) {
            if (getItem(slot).isEmpty()) {
                getItems().set(slot, left.split(left.isStackable() ? SLOT_CAPACITY : 1));
            }
        }
        setChanged();
        return left;
    }

    private void take(CompoundTag root, HolderLookup.Provider lookup) {
        ListTag items = root.getList(ITEMS_KEY, Tag.TAG_COMPOUND);
        for (int i = 0; i < items.size(); i++) {
            CompoundTag slotTag = items.getCompound(i);
            int slot = slotTag.getInt("Slot");
            if (slot < 0 || slot >= getContainerSize() || !slotTag.contains("Stack", Tag.TAG_COMPOUND)) {
                continue;
            }
            ItemStack stack = ItemStack.parseOptional(lookup, slotTag.getCompound("Stack"));
            if (!stack.isEmpty()) {
                stack.setCount(Mth.clamp(slotTag.getInt("Count999"), 1, SLOT_CAPACITY));
                put(slot, stack);
            }
        }
    }

    /** Into that slot, or the first that is free. */
    private void put(int slot, ItemStack stack) {
        int at = slot;
        for (int i = 0; i < getContainerSize() && !getItem(at).isEmpty(); i++) {
            at = (slot + i + 1) % getContainerSize();
        }
        if (getItem(at).isEmpty()) {
            getItems().set(at, stack);
        }
    }

    public CompoundTag save(HolderLookup.Provider lookup) {
        ListTag items = new ListTag();
        for (int slot = 0; slot < getContainerSize(); slot++) {
            ItemStack stack = getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            CompoundTag slotTag = new CompoundTag();
            slotTag.putInt("Slot", slot);
            slotTag.putInt("Count999", Mth.clamp(stack.getCount(), 1, SLOT_CAPACITY));
            slotTag.put("Stack", stack.copyWithCount(Math.min(stack.getCount(), 99)).saveOptional(lookup));
            items.add(slotTag);
        }
        CompoundTag root = new CompoundTag();
        root.put(ITEMS_KEY, items);
        return root;
    }
}
