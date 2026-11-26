package com.efkrdnz.magical.machine;

import com.efkrdnz.magical.machine.core.ManaFuel;
import com.efkrdnz.magical.registry.MagicalBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * A stack of one fuel, and the mana still in the one it is burning. It lets that out a little a tick into
 * the cells it reaches, and waits when they are full. Hoppers fill it; nothing takes from it but a hand.
 */
public final class ManaKilnBlockEntity extends BlockEntity implements ManaNode {
    private static final int LIGHT_EVERY = 10;

    private ItemStack fuel = ItemStack.EMPTY;
    private int left;
    private final IItemHandler handler = new Hopper();

    public ManaKilnBlockEntity(BlockPos pos, BlockState state) {
        super(MagicalBlockEntities.MANA_KILN.get(), pos, state);
    }

    public static boolean isFuel(ItemStack stack) {
        return !stack.isEmpty() && ManaFuel.burns(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
    }

    private static int manaIn(ItemStack stack) {
        return ManaFuel.of(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
    }

    public ItemStack fuel() {
        return fuel;
    }

    /** The mana still in the one it is burning. */
    public int left() {
        return left;
    }

    public IItemHandler handler() {
        return handler;
    }

    /** @return how many it took from the stack: none when it holds another fuel */
    public int load(ItemStack stack, boolean keep) {
        if (!isFuel(stack) || !fuel.isEmpty() && !ItemStack.isSameItemSameComponents(fuel, stack)) {
            return 0;
        }
        int moved = Math.min(stack.getMaxStackSize() - fuel.getCount(), stack.getCount());
        if (moved <= 0) {
            return 0;
        }
        if (fuel.isEmpty()) {
            fuel = stack.copyWithCount(moved);
        } else {
            fuel.grow(moved);
        }
        if (!keep) {
            stack.shrink(moved);
        }
        setChanged();
        return moved;
    }

    /** Everything not yet burning comes out. */
    public ItemStack unload() {
        ItemStack out = fuel;
        fuel = ItemStack.EMPTY;
        setChanged();
        return out;
    }

    void serverTick() {
        if (level == null) {
            return;
        }
        if (left <= 0 && !fuel.isEmpty() && !ManaNetwork.cells(level, worldPosition).isEmpty()) {
            left = manaIn(fuel);
            fuel.shrink(1);
            setChanged();
        }
        boolean burning = false;
        if (left > 0) {
            int given = ManaNetwork.give(level, worldPosition, Math.min(ManaFuel.RELEASE_A_TICK, left));
            left -= given;
            burning = given > 0;
            if (burning) {
                setChanged();
            }
        }
        BlockState state = getBlockState();
        if (state.getValue(ManaKilnBlock.LIT) != burning && level.getGameTime() % LIGHT_EVERY == 0L) {
            level.setBlock(worldPosition, state.setValue(ManaKilnBlock.LIT, burning), 3);
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        ManaNetwork.changed();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        ManaNetwork.changed();
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        fuel = tag.contains("Fuel") ? ItemStack.parse(registries, tag.getCompound("Fuel")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
        left = Math.max(0, tag.getInt("Left"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!fuel.isEmpty()) {
            tag.put("Fuel", fuel.save(registries));
        }
        tag.putInt("Left", left);
    }

    /** One slot that takes fuel and gives nothing back. */
    private final class Hopper implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return fuel;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!isItemValid(slot, stack)) {
                return stack;
            }
            int moved = Math.min(stack.getCount(), stack.getMaxStackSize() - fuel.getCount());
            if (moved <= 0) {
                return stack;
            }
            if (!simulate) {
                load(stack.copyWithCount(moved), false);
            }
            return stack.copyWithCount(stack.getCount() - moved);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isFuel(stack) && (fuel.isEmpty() || ItemStack.isSameItemSameComponents(fuel, stack));
        }
    }
}
