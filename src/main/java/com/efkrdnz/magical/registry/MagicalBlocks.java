package com.efkrdnz.magical.registry;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.block.AstralGateBlock;
import com.efkrdnz.magical.block.AstralStepSlabBlock;
import com.efkrdnz.magical.block.NebulaVeilBlock;
import com.efkrdnz.magical.block.SacrificialCoreBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class MagicalBlocks {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MagicalMod.MODID);

    public static final DeferredBlock<com.efkrdnz.magical.boss.unwaking.UnwakingShrineBlock> UNWAKING_SHRINE = BLOCKS.registerBlock(
            "unwaking_shrine", com.efkrdnz.magical.boss.unwaking.UnwakingShrineBlock::new,
            BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "unwaking_shrine")))
                    .strength(4.0F, 1200.0F).sound(SoundType.STONE).lightLevel(state -> 3));

    public static final DeferredBlock<AstralStepSlabBlock> ASTRAL_STEP_SLAB = BLOCKS.registerBlock(
            "astral_step_slab",
            AstralStepSlabBlock::new,
            BlockBehaviour.Properties.of()
                    .setId(ResourceKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "astral_step_slab")))
                    .mapColor(MapColor.COLOR_BLUE)
                    .strength(1.5F, 6.0F)
                    .sound(SoundType.AMETHYST)
                    .lightLevel(state -> 7)
                    .noOcclusion()
                    .isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false));

    public static final DeferredBlock<AstralGateBlock> ASTRAL_GATE = BLOCKS.registerBlock(
            "astral_gate",
            AstralGateBlock::new,
            BlockBehaviour.Properties.of()
                    .setId(ResourceKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "astral_gate")))
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(50.0F, 1200.0F)
                    .sound(SoundType.AMETHYST)
                    .lightLevel(state -> 13)
                    .noOcclusion()
                    .noCollission()
                    .isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false));

    public static final DeferredBlock<SacrificialCoreBlock> SACRIFICIAL_CORE = BLOCKS.registerBlock(
            "sacrificial_core",
            SacrificialCoreBlock::new,
            BlockBehaviour.Properties.of()
                    .setId(ResourceKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "sacrificial_core")))
                    .mapColor(MapColor.NETHER)
                    .strength(50.0F, 1200.0F)
                    .sound(SoundType.AMETHYST)
                    .lightLevel(state -> 9)
                    .noOcclusion()
                    .noCollission()
                    .isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false));

    /** A solid cube that is a window onto a blue nebula: drawn by NebulaVeilRenderer, nothing in the chunk mesh. */
    public static final DeferredBlock<NebulaVeilBlock> NEBULA_VEIL = BLOCKS.registerBlock(
            "nebula_veil",
            NebulaVeilBlock::new,
            BlockBehaviour.Properties.of()
                    .setId(ResourceKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "nebula_veil")))
                    .mapColor(MapColor.COLOR_BLUE)
                    .strength(1.5F, 6.0F)
                    .sound(SoundType.AMETHYST)
                    .lightLevel(state -> 11));

    /**
     * Before's First Clay: what a block is once nothing has named it. Stone's hardness, and it drops
     * nothing (no loot table): it is placed matter, never building stone.
     */
    public static final DeferredBlock<Block> FIRST_CLAY = BLOCKS.registerBlock(
            "first_clay",
            Block::new,
            BlockBehaviour.Properties.of()
                    .setId(ResourceKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "first_clay")))
                    .mapColor(MapColor.QUARTZ)
                    .strength(1.5F, 6.0F)
                    .sound(SoundType.CALCITE));

    /** The Inscription Table's slab: a thin plate on any face that runs what is cut into it. */
    public static final DeferredBlock<com.efkrdnz.magical.inscription.InscribedSlabBlock> INSCRIBED_SLAB = BLOCKS.registerBlock(
            "inscribed_slab",
            com.efkrdnz.magical.inscription.InscribedSlabBlock::new,
            BlockBehaviour.Properties.of()
                    .setId(ResourceKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "inscribed_slab")))
                    .mapColor(MapColor.STONE)
                    .strength(1.0F, 6.0F)
                    .sound(SoundType.STONE)
                    .noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
                    .noLootTable());


    // ---------------------------------------------------------------- arcane machinery (2026-11-26-arcane-machinery-design.md)

    public static final DeferredBlock<com.efkrdnz.magical.machine.ManaConduitBlock> MANA_CONDUIT = BLOCKS.registerBlock(
            "mana_conduit",
            com.efkrdnz.magical.machine.ManaConduitBlock::new,
            BlockBehaviour.Properties.of()
                    .setId(ResourceKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "mana_conduit")))
                    .mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .strength(1.5F, 6.0F)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
                    .lightLevel(state -> 4));

    public static final DeferredBlock<com.efkrdnz.magical.machine.ManaCellBlock> MANA_CELL = BLOCKS.registerBlock(
            "mana_cell",
            com.efkrdnz.magical.machine.ManaCellBlock::new,
            BlockBehaviour.Properties.of()
                    .setId(ResourceKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "mana_cell")))
                    .mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.GLASS)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
                    .lightLevel(state -> 7));

    public static final DeferredBlock<com.efkrdnz.magical.machine.ManaKilnBlock> MANA_KILN = BLOCKS.registerBlock(
            "mana_kiln",
            com.efkrdnz.magical.machine.ManaKilnBlock::new,
            BlockBehaviour.Properties.of()
                    .setId(ResourceKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "mana_kiln")))
                    .mapColor(MapColor.STONE)
                    .strength(3.5F, 6.0F)
                    .sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> state.getValue(com.efkrdnz.magical.machine.ManaKilnBlock.LIT) ? 13 : 0));

    public static final DeferredBlock<com.efkrdnz.magical.machine.LeyFontBlock> LEY_FONT = BLOCKS.registerBlock(
            "ley_font",
            com.efkrdnz.magical.machine.LeyFontBlock::new,
            BlockBehaviour.Properties.of()
                    .setId(ResourceKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "ley_font")))
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.AMETHYST)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
                    .lightLevel(state -> 9));

    public static final DeferredBlock<com.efkrdnz.magical.inscription.MachineBlock> ARCANE_TURRET = BLOCKS.registerBlock(
            "arcane_turret",
            properties -> new com.efkrdnz.magical.inscription.MachineBlock(com.efkrdnz.magical.inscription.MachineKind.TURRET, properties),
            BlockBehaviour.Properties.of()
                    .setId(ResourceKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "arcane_turret")))
                    .mapColor(MapColor.METAL)
                    .strength(3.5F, 8.0F)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
                    .noOcclusion());

    public static final DeferredBlock<com.efkrdnz.magical.inscription.MachineBlock> ARCANE_RELAY = BLOCKS.registerBlock(
            "arcane_relay",
            properties -> new com.efkrdnz.magical.inscription.MachineBlock(com.efkrdnz.magical.inscription.MachineKind.RELAY, properties),
            BlockBehaviour.Properties.of()
                    .setId(ResourceKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "arcane_relay")))
                    .mapColor(MapColor.STONE)
                    .strength(1.0F, 6.0F)
                    .sound(SoundType.STONE)
                    .noOcclusion());

    /** Never placed and never an item: the model a turret's head is drawn from. */
    public static final DeferredBlock<Block> ARCANE_TURRET_HEAD = BLOCKS.registerBlock(
            "arcane_turret_head",
            Block::new,
            BlockBehaviour.Properties.of()
                    .setId(ResourceKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "arcane_turret_head")))
                    .noOcclusion()
                    .noLootTable());

    /** Where engraving is done: the Inscription Table's own block. */
    public static final DeferredBlock<com.efkrdnz.magical.inscription.InscriptionTableBlock> INSCRIPTION_TABLE = BLOCKS.registerBlock(
            "inscription_table",
            com.efkrdnz.magical.inscription.InscriptionTableBlock::new,
            BlockBehaviour.Properties.of()
                    .setId(ResourceKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "inscription_table")))
                    .mapColor(MapColor.WOOD)
                    .strength(2.5F, 6.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion());

    /** The Lacuna's floor: one flat disc right across its globe, unbreakable, giving no loot. */
    public static final DeferredBlock<Block> LACUNA_FLOOR = BLOCKS.registerBlock(
            "lacuna_floor",
            Block::new,
            BlockBehaviour.Properties.of()
                    .setId(ResourceKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "lacuna_floor")))
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()
                    .sound(SoundType.DEEPSLATE_TILES)
                    .lightLevel(state -> 10)
                    .isValidSpawn((state, level, pos, type) -> false));

    /** What holds the Lacuna's globe shut: invisible, unbreakable, giving no loot. */
    public static final DeferredBlock<com.efkrdnz.magical.block.LacunaShellBlock> LACUNA_SHELL = BLOCKS.registerBlock(
            "lacuna_shell",
            com.efkrdnz.magical.block.LacunaShellBlock::new,
            BlockBehaviour.Properties.of()
                    .setId(ResourceKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "lacuna_shell")))
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()
                    .noOcclusion()
                    .isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .isValidSpawn((state, level, pos, type) -> false)
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));

    private MagicalBlocks() {}

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
    }
}
