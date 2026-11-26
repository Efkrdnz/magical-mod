package com.efkrdnz.magical.registry;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.block.AstralGateBlockEntity;
import com.efkrdnz.magical.block.NebulaVeilBlockEntity;
import com.efkrdnz.magical.block.SacrificialCoreBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class MagicalBlockEntities {
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MagicalMod.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AstralGateBlockEntity>> ASTRAL_GATE = BLOCK_ENTITIES.register(
            "astral_gate",
            () -> new BlockEntityType<>(AstralGateBlockEntity::new, MagicalBlocks.ASTRAL_GATE.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SacrificialCoreBlockEntity>> SACRIFICIAL_CORE = BLOCK_ENTITIES.register(
            "sacrificial_core",
            () -> new BlockEntityType<>(SacrificialCoreBlockEntity::new, MagicalBlocks.SACRIFICIAL_CORE.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<NebulaVeilBlockEntity>> NEBULA_VEIL = BLOCK_ENTITIES.register(
            "nebula_veil",
            () -> new BlockEntityType<>(NebulaVeilBlockEntity::new, MagicalBlocks.NEBULA_VEIL.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.efkrdnz.magical.inscription.InscribedSlabBlockEntity>> INSCRIBED_SLAB =
            BLOCK_ENTITIES.register("inscribed_slab",
                    () -> new BlockEntityType<>(com.efkrdnz.magical.inscription.InscribedSlabBlockEntity::new, MagicalBlocks.INSCRIBED_SLAB.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.efkrdnz.magical.machine.ManaCellBlockEntity>> MANA_CELL =
            BLOCK_ENTITIES.register("mana_cell",
                    () -> new BlockEntityType<>(com.efkrdnz.magical.machine.ManaCellBlockEntity::new, MagicalBlocks.MANA_CELL.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.efkrdnz.magical.machine.ManaKilnBlockEntity>> MANA_KILN =
            BLOCK_ENTITIES.register("mana_kiln",
                    () -> new BlockEntityType<>(com.efkrdnz.magical.machine.ManaKilnBlockEntity::new, MagicalBlocks.MANA_KILN.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.efkrdnz.magical.machine.LeyFontBlockEntity>> LEY_FONT =
            BLOCK_ENTITIES.register("ley_font",
                    () -> new BlockEntityType<>(com.efkrdnz.magical.machine.LeyFontBlockEntity::new, MagicalBlocks.LEY_FONT.get()));

    /** Both machines: a turret and a relay are one block entity with a kind. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.efkrdnz.magical.inscription.MachineBlockEntity>> MACHINE =
            BLOCK_ENTITIES.register("machine",
                    () -> new BlockEntityType<>(com.efkrdnz.magical.inscription.MachineBlockEntity::new,
                            MagicalBlocks.ARCANE_TURRET.get(), MagicalBlocks.ARCANE_RELAY.get()));

    private MagicalBlockEntities() {}

    public static void register(IEventBus modEventBus) {
        BLOCK_ENTITIES.register(modEventBus);
    }
}
