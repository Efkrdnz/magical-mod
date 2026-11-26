package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.incantation.SetIncantationPayloadCaps;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * The Grimoire's sockets row as the player left it, for the staff in one hand. Capped on the wire at
 * {@link #MAX_SOCKETS} ids; the server re-checks the staff, its tier and every copy
 * ({@code StaffService.setSockets}).
 */
public record SetStaffSocketsPayload(boolean mainHand, List<String> ids) implements CustomPacketPayload {

    public static final int MAX_SOCKETS = 8;

    public static final Type<SetStaffSocketsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "set_staff_sockets"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SetStaffSocketsPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL,
                    SetStaffSocketsPayload::mainHand,
                    ByteBufCodecs.stringUtf8(SetIncantationPayloadCaps.MAX_ID_LENGTH).apply(ByteBufCodecs.list(MAX_SOCKETS)),
                    SetStaffSocketsPayload::ids,
                    SetStaffSocketsPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
