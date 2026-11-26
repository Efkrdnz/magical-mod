package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.inscription.DrawingCodec;
import com.efkrdnz.magical.inscription.core.Drawing;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client to server: cut this drawing into the item of that kind in that slot. The server looks at all of it again. */
public record EngravePayload(int slot, ResourceLocation item, Drawing drawing) implements CustomPacketPayload {
    public static final Type<EngravePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "engrave"));

    public static final StreamCodec<RegistryFriendlyByteBuf, EngravePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, EngravePayload::slot,
            ResourceLocation.STREAM_CODEC, EngravePayload::item,
            DrawingCodec.STREAM, EngravePayload::drawing,
            EngravePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
