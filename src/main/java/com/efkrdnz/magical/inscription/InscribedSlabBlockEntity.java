package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.inscription.core.Charge;
import com.efkrdnz.magical.inscription.core.Engine;
import com.efkrdnz.magical.inscription.core.Trigger;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.registry.MagicalBlockEntities;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What was placed, whose it is, and what runs in it. */
public final class InscribedSlabBlockEntity extends BlockEntity {
    private static final Set<InscribedSlabBlockEntity> LOADED = Collections.newSetFromMap(new WeakHashMap<>());
    private static final int BUTTON_TICKS = 20;
    private static final double OVER = 0.3D;
    private static final double FRONT = 0.3D;

    private ItemStack stack = ItemStack.EMPTY;
    private UUID owner;
    private long buttonUntil;
    private Working working;

    public InscribedSlabBlockEntity(BlockPos pos, BlockState state) {
        super(MagicalBlockEntities.INSCRIBED_SLAB.get(), pos, state);
    }

    /** How many this owner has standing in the part of the level that is loaded. */
    static long placedBy(ServerLevel level, UUID owner) {
        return LOADED.stream().filter(slab -> slab.level == level && !slab.isRemoved() && owner.equals(slab.owner)).count();
    }

    public ItemStack stack() {
        return stack;
    }

    public Direction facing() {
        return getBlockState().getOptionalValue(InscribedSlabBlock.FACING).orElse(Direction.UP);
    }

    /** Just clear of its face. */
    public Vec3 front() {
        Vec3 way = facing().getUnitVec3();
        return Vec3.atCenterOf(worldPosition).add(way.scale(-0.5D + InscribedSlabBlock.THICK / 16.0D + FRONT));
    }

    void place(ItemStack placed, LivingEntity placer) {
        stack = placed;
        owner = placer == null ? null : placer.getUUID();
        changed();
    }

    /** Somebody works it by hand. */
    void work(Trigger wanted) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        if (wanted == Trigger.SWITCH) {
            Charge charge = ChargeCodec.of(stack);
            ChargeCodec.set(stack, charge.switched(!charge.switched()));
            changed();
        } else {
            buttonUntil = server.getGameTime() + BUTTON_TICKS;
        }
        InscriptionFx.sound(server, front(), MagicalSounds.INSCRIPTION_SWITCH.get(), 0.6F, wanted == Trigger.SWITCH ? 0.95F : 1.2F);
    }

    // ---------------------------------------------------------------- running

    void serverTick() {
        if (!(level instanceof ServerLevel server) || server.getGameTime() % Engine.TICKS_A_STEP != 0L || !Inscription.has(stack)) {
            return;
        }
        ServerPlayer placer = LooseSite.owner(server, owner, front());
        if (placer == null) {
            stop(server);
            return;
        }
        Site site = new LooseSite(placer, server, front(), facing().getUnitVec3(), null, null, worldPosition);
        Charge before = ChargeCodec.of(stack);
        if (working == null || !working.still(stack)) {
            working = Working.begin(stack);
        }
        int triggers = InscriptionInputs.loose(site, working.run, ChargeCodec.of(stack), null, 0);
        triggers |= server.getGameTime() < buttonUntil ? Trigger.BUTTON.bit() : 0;
        triggers |= working.run.has(Trigger.STEPPED) && isStepped(server) ? Trigger.STEPPED.bit() : 0;
        working.step(stack, triggers, site);
        if (!ChargeCodec.of(stack).equals(before)) {
            changed();
        }
        if (server.getGameTime() % LooseSite.TELL_EVERY == 0L && working.alight()) {
            site.send(working.now(site));
        }
    }

    /** Whoever it runs for has gone: its current with them, and what is in it stays. */
    private void stop(ServerLevel server) {
        if (working != null) {
            working.over(new LooseSite(null, server, front(), Vec3.ZERO, null, null, worldPosition));
            working = null;
        }
    }

    private boolean isStepped(ServerLevel server) {
        Vec3 way = facing().getUnitVec3();
        AABB plate = getBlockState().getShape(server, worldPosition).bounds().move(worldPosition);
        AABB over = plate.expandTowards(way.scale(OVER)).deflate(0.02D);
        return !Bodies.of(server, LivingEntity.class, over, body -> body.isAlive() && !body.isSpectator()).isEmpty();
    }

    // ---------------------------------------------------------------- kept and sent

    private void changed() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel) {
            LOADED.add(this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        // Only a server level's are in it, and a client's slab must not touch a set the server thread reads.
        if (level instanceof ServerLevel) {
            LOADED.remove(this);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        stack = tag.contains("Item") ? ItemStack.parse(registries, tag.getCompound("Item")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!stack.isEmpty()) {
            tag.put("Item", stack.save(registries));
        }
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (!stack.isEmpty()) {
            tag.put("Item", stack.save(registries));
        }
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
