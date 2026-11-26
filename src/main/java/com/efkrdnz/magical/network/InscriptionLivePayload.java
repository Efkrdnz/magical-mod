package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.inscription.core.Design;
import com.efkrdnz.magical.inscription.core.StepEvent;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * What is alight in an inscribed item, and what happened in it this step. {@code over} when it
 * has stopped. The client compiles the circuit itself, so its nets have the same numbers.
 */
public record InscriptionLivePayload(Where where, UUID id, boolean over, long lit, List<Happened> events)
        implements CustomPacketPayload {
    /** On somebody, in a place of theirs; a thing of its own in the world; or a block. */
    public record Where(int entity, int place, BlockPos block) {
        private static final int LOOSE = -1;
        private static final int PLACED = -2;

        public static Where held(int holder, int place) {
            return new Where(holder, place, BlockPos.ZERO);
        }

        public static Where loose(int entity) {
            return new Where(entity, LOOSE, BlockPos.ZERO);
        }

        public static Where placed(BlockPos block) {
            return new Where(0, PLACED, block.immutable());
        }

        public boolean isHeld() {
            return place >= 0;
        }

        public boolean isPlaced() {
            return place == PLACED;
        }
    }

    /** {@code cells} and {@code leaves} are the way of a slot that has just left, and empty for anything else. */
    public record Happened(StepEvent.Type type, int cell, int level, List<Integer> cells, List<Integer> leaves) {
    }

    public static final Type<InscriptionLivePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "inscription_live"));

    public static final StreamCodec<RegistryFriendlyByteBuf, InscriptionLivePayload> STREAM_CODEC =
            StreamCodec.of((buf, payload) -> payload.write(buf), InscriptionLivePayload::read);

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(where.entity());
        buf.writeByte(where.place());
        buf.writeBlockPos(where.block());
        UUIDUtil.STREAM_CODEC.encode(buf, id);
        buf.writeBoolean(over);
        buf.writeLong(lit);
        buf.writeByte(events.size());
        for (Happened event : events) {
            buf.writeByte(event.type().ordinal());
            buf.writeByte(event.cell());
            buf.writeByte(event.level());
            writeAll(buf, event.cells());
            writeAll(buf, event.leaves());
        }
    }

    private static void writeAll(RegistryFriendlyByteBuf buf, List<Integer> numbers) {
        buf.writeByte(numbers.size());
        numbers.forEach(buf::writeVarInt);
    }

    private static InscriptionLivePayload read(RegistryFriendlyByteBuf buf) {
        Where where = new Where(buf.readVarInt(), buf.readByte(), buf.readBlockPos());
        UUID id = UUIDUtil.STREAM_CODEC.decode(buf);
        boolean over = buf.readBoolean();
        long lit = buf.readLong();
        List<Happened> events = new ArrayList<>();
        for (int left = counted(buf); left > 0; left--) {
            StepEvent.Type type = StepEvent.Type.values()[Math.floorMod(buf.readByte(), StepEvent.Type.values().length)];
            events.add(new Happened(type, buf.readUnsignedByte(), buf.readByte(), readAll(buf), readAll(buf)));
        }
        return new InscriptionLivePayload(where, id, over, lit, List.copyOf(events));
    }

    private static List<Integer> readAll(RegistryFriendlyByteBuf buf) {
        List<Integer> numbers = new ArrayList<>();
        for (int left = counted(buf); left > 0; left--) {
            numbers.add(buf.readVarInt());
        }
        return List.copyOf(numbers);
    }

    private static int counted(RegistryFriendlyByteBuf buf) {
        int count = buf.readUnsignedByte();
        if (count > Design.MAX_CELLS || count > buf.readableBytes()) {
            throw new DecoderException("More happened in an inscription than can: " + count);
        }
        return count;
    }

    @Override
    public Type<InscriptionLivePayload> type() {
        return TYPE;
    }
}
