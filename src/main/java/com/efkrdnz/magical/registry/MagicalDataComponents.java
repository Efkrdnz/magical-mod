package com.efkrdnz.magical.registry;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.forge.ForgedWeapon;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class MagicalDataComponents {
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MagicalMod.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ForgedWeapon>> FORGED_WEAPON =
            COMPONENTS.registerComponentType("forged_weapon", b -> b.persistent(ForgedWeapon.CODEC)
                    .networkSynchronized(ForgedWeapon.STREAM_CODEC).cacheEncoding());

    /** The modifier verses a staff is imbued with, one per socket; their copies live in the staff. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<java.util.List<ResourceLocation>>> STAFF_SOCKETS =
            COMPONENTS.registerComponentType("staff_sockets", b -> b.persistent(ResourceLocation.CODEC.listOf())
                    .networkSynchronized(ResourceLocation.STREAM_CODEC.apply(net.minecraft.network.codec.ByteBufCodecs.list())));

    /** The verse a {@code magical:verse} item carries. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResourceLocation>> VERSE =
            COMPONENTS.registerComponentType("verse", b -> b.persistent(ResourceLocation.CODEC)
                    .networkSynchronized(ResourceLocation.STREAM_CODEC));

    /** What is cut into an item at the Inscription Table. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.efkrdnz.magical.inscription.Inscription>> INSCRIPTION =
            COMPONENTS.registerComponentType("inscription", b -> b.persistent(com.efkrdnz.magical.inscription.Inscription.CODEC)
                    .networkSynchronized(com.efkrdnz.magical.inscription.Inscription.STREAM_CODEC).cacheEncoding());

    /** What is in an inscribed item: its slots, its switches and its scorched cells. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.efkrdnz.magical.inscription.core.Charge>> INSCRIPTION_CHARGE =
            COMPONENTS.registerComponentType("inscription_charge", b -> b.persistent(com.efkrdnz.magical.inscription.ChargeCodec.CODEC)
                    .networkSynchronized(com.efkrdnz.magical.inscription.ChargeCodec.STREAM).cacheEncoding());

    /** What a sword that stands for something it was drawn out of is of; never on an item anybody has. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.efkrdnz.magical.magic.skill.kinesis.steel.DrawnSword>> DRAWN_SWORD =
            COMPONENTS.registerComponentType("drawn_sword", b -> b.persistent(com.efkrdnz.magical.magic.skill.kinesis.steel.DrawnSword.CODEC)
                    .networkSynchronized(com.efkrdnz.magical.magic.skill.kinesis.steel.DrawnSword.STREAM_CODEC).cacheEncoding());

    /** The mana a Mana Cell had in it when it was broken. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> STORED_MANA =
            COMPONENTS.registerComponentType("stored_mana", b -> b.persistent(com.mojang.serialization.Codec.intRange(0, 1_000_000))
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT));

    private MagicalDataComponents() {}

    public static void register(IEventBus modEventBus) {
        COMPONENTS.register(modEventBus);
    }
}
