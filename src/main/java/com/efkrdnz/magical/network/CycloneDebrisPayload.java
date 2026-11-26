package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.apex.Cyclone;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * The pieces a Cyclone tore since its last send, appended to what each tracking client already
 * draws. Five ints a piece: the state id, the tick it was torn, its seed, and its radius and height
 * on the wall as float bits. The client draws each at {@link Cyclone#debrisPos} until it lands.
 */
public record CycloneDebrisPayload(int entityId, int[] packed) implements CustomPacketPayload {
    public static final int STRIDE = 5;
    public static final Type<CycloneDebrisPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "cyclone_debris"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CycloneDebrisPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.entityId());
                buf.writeVarIntArray(payload.packed());
            },
            buf -> new CycloneDebrisPayload(buf.readVarInt(), buf.readVarIntArray()));

    public static CycloneDebrisPayload of(int entityId, List<Cyclone.Debris> pieces) {
        int[] packed = new int[pieces.size() * STRIDE];
        for (int i = 0; i < pieces.size(); i++) {
            Cyclone.Debris d = pieces.get(i);
            packed[i * STRIDE] = d.stateId();
            packed[i * STRIDE + 1] = d.birth();
            packed[i * STRIDE + 2] = d.seed();
            packed[i * STRIDE + 3] = Float.floatToIntBits(d.r0());
            packed[i * STRIDE + 4] = Float.floatToIntBits(d.h0());
        }
        return new CycloneDebrisPayload(entityId, packed);
    }

    public List<Cyclone.Debris> pieces() {
        List<Cyclone.Debris> out = new ArrayList<>(packed.length / STRIDE);
        for (int i = 0; i + STRIDE <= packed.length; i += STRIDE) {
            out.add(new Cyclone.Debris(packed[i], packed[i + 1], packed[i + 2],
                    Float.intBitsToFloat(packed[i + 3]), Float.intBitsToFloat(packed[i + 4])));
        }
        return out;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
