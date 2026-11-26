package com.efkrdnz.magical.machine;

import com.efkrdnz.magical.machine.core.ManaStore;
import com.efkrdnz.magical.registry.MagicalBlockEntities;
import com.efkrdnz.magical.registry.MagicalDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** What a Mana Cell holds. Told to clients now and then, not every time it moves. */
public final class ManaCellBlockEntity extends BlockEntity implements ManaNode {
    public static final int CAPACITY = 4000;
    private static final int TELL_EVERY = 10;

    private final ManaStore store = new ManaStore(CAPACITY);
    private boolean moved;
    private int told = -1;

    public ManaCellBlockEntity(BlockPos pos, BlockState state) {
        super(MagicalBlockEntities.MANA_CELL.get(), pos, state);
    }

    public ManaStore store() {
        return store;
    }

    public int give(int amount) {
        int taken = store.give(amount);
        moved |= taken > 0;
        return taken;
    }

    public int take(int amount) {
        int given = store.take(amount);
        moved |= given > 0;
        return given;
    }

    void serverTick() {
        if (level == null || !moved || level.getGameTime() % TELL_EVERY != 0L) {
            return;
        }
        moved = false;
        setChanged();
        int comparator = store.comparator();
        if (comparator != told) {
            told = comparator;
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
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
        store.set(tag.getInt("Mana"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Mana", store.held());
    }

    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput input) {
        super.applyImplicitComponents(input);
        store.set(input.getOrDefault(MagicalDataComponents.STORED_MANA.get(), 0));
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (store.held() > 0) {
            builder.set(MagicalDataComponents.STORED_MANA.get(), store.held());
        }
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("Mana");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Mana", store.held());
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
