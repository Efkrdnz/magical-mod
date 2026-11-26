package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.kinesis.puppet.StrandEnd;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Every string on the fingers of somebody, whenever there is another, or one fewer, or one of them has changed. */
public record StrandsPayload(int wielder, List<Row> rows) implements CustomPacketPayload {
    private static final int MOST = 32;

    /** Thrown and on its way, in something, or in nothing and about to come back. Sent by ordinal. */
    public enum State { FLYING, HOOKED, MISSED }

    /**
     * One of them.
     *
     * @param finger of the left hand, and from 5 on of the right one; {@code Strand.FINGERS} to a hand
     * @param draws  whether its wielder is brought to the end of it, and not the end of it to them
     */
    public record Row(int id, int finger, State state, StrandEnd end, float length, boolean draws) {
        private static final State[] STATES = State.values();
        private static final StreamCodec<RegistryFriendlyByteBuf, Row> CODEC = StreamCodec.of(
                (buf, row) -> {
                    buf.writeVarInt(row.id());
                    buf.writeByte(row.finger());
                    buf.writeByte(row.state().ordinal());
                    StrandEnd.CODEC.encode(buf, row.end());
                    buf.writeFloat(row.length());
                    buf.writeBoolean(row.draws());
                },
                buf -> new Row(buf.readVarInt(), buf.readByte(), STATES[Math.floorMod(buf.readByte(), STATES.length)], StrandEnd.CODEC.decode(buf), buf.readFloat(),
                        buf.readBoolean()));
    }

    public static final Type<StrandsPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "strands"));

    private static final StreamCodec<RegistryFriendlyByteBuf, List<Row>> ROWS = Row.CODEC.apply(ByteBufCodecs.list(MOST));

    public static final StreamCodec<RegistryFriendlyByteBuf, StrandsPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.wielder());
                ROWS.encode(buf, payload.rows());
            },
            buf -> new StrandsPayload(buf.readVarInt(), ROWS.decode(buf)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
