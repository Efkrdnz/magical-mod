package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server to client: whether it was cut, and the lang key of what is said about it. */
public record EngraveResultPayload(boolean cut, String key) implements CustomPacketPayload {
    public static final Type<EngraveResultPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "engrave_result"));

    public static final StreamCodec<RegistryFriendlyByteBuf, EngraveResultPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, EngraveResultPayload::cut,
            ByteBufCodecs.stringUtf8(96), EngraveResultPayload::key,
            EngraveResultPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
