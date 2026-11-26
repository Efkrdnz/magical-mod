package com.efkrdnz.magical.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SetSkillPerkPayload(ResourceLocation skill, ResourceLocation perk) implements CustomPacketPayload {
    public static final Type<SetSkillPerkPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("magical", "set_skill_perk"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SetSkillPerkPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> { buf.writeResourceLocation(payload.skill()); buf.writeResourceLocation(payload.perk()); },
            buf -> new SetSkillPerkPayload(buf.readResourceLocation(), buf.readResourceLocation()));
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
