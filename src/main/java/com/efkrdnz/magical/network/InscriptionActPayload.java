package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** The Inscription key went down or up, or the attack key was pressed with something inscribed in hand. */
public record InscriptionActPayload(Act act) implements CustomPacketPayload {
    public enum Act { DOWN, DOWN_SNEAKING, UP, SWING }

    public static final Type<InscriptionActPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "inscription_act"));

    public static final StreamCodec<RegistryFriendlyByteBuf, InscriptionActPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeByte(payload.act().ordinal()),
            buf -> new InscriptionActPayload(Act.values()[Math.floorMod(buf.readByte(), Act.values().length)]));

    @Override
    public Type<InscriptionActPayload> type() {
        return TYPE;
    }
}
