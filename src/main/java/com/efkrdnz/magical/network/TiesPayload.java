package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.kinesis.puppet.StrandEnd;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Every string somebody has left tied: hung from above, or knotted between two things. */
public record TiesPayload(int wielder, List<Row> rows) implements CustomPacketPayload {
    private static final int MOST = 24;

    /** Sent by ordinal. */
    public enum Kind { HANG, SENTRY, BOULDER, KNOT }

    /**
     * One of them, from {@code from} (what it hangs from, or the one end of a knot) to {@code to}.
     *
     * @param inAir whether what it hangs from is a hand in the air, and no ceiling
     */
    public record Row(int id, Kind kind, StrandEnd from, StrandEnd to, float length, boolean inAir) {
        private static final Kind[] KINDS = Kind.values();
        private static final StreamCodec<RegistryFriendlyByteBuf, Row> CODEC = StreamCodec.of(
                (buf, row) -> {
                    buf.writeVarInt(row.id());
                    buf.writeByte(row.kind().ordinal());
                    StrandEnd.CODEC.encode(buf, row.from());
                    StrandEnd.CODEC.encode(buf, row.to());
                    buf.writeFloat(row.length());
                    buf.writeBoolean(row.inAir());
                },
                buf -> new Row(buf.readVarInt(), KINDS[Math.floorMod(buf.readByte(), KINDS.length)], StrandEnd.CODEC.decode(buf), StrandEnd.CODEC.decode(buf),
                        buf.readFloat(), buf.readBoolean()));
    }

    public static final Type<TiesPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "puppet_ties"));

    private static final StreamCodec<RegistryFriendlyByteBuf, List<Row>> ROWS = Row.CODEC.apply(ByteBufCodecs.list(MOST));

    public static final StreamCodec<RegistryFriendlyByteBuf, TiesPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.wielder());
                ROWS.encode(buf, payload.rows());
            },
            buf -> new TiesPayload(buf.readVarInt(), ROWS.decode(buf)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
