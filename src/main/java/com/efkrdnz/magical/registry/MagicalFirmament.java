package com.efkrdnz.magical.registry;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.block.firmament.FirmamentPlantBlock;
import com.efkrdnz.magical.block.firmament.LumenFrondBlock;
import com.efkrdnz.magical.block.firmament.RiftLightBlock;
import com.efkrdnz.magical.block.firmament.UpfallBlock;
import com.efkrdnz.magical.block.firmament.VeilVineBlock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The blocks of Floor 1, the Torn Firmament: the stone and crystal of the tear, its sea of light,
 * its upfalls and its flora. The bulk of its land is vanilla stone; these are the signature pieces.
 * Assets come from {@code scripts/firmament_blocks.py}.
 */
public final class MagicalFirmament {
    // Declared before the block fields: static initialisers run in source order.
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MagicalMod.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MagicalMod.MODID);
    private static final List<DeferredItem<BlockItem>> ITEMS_IN_ORDER = new ArrayList<>();
    private static final List<String> PATHS = new ArrayList<>();

    public static final DeferredBlock<Block> STARMOSS = block("starmoss", Block::new,
            props(MapColor.COLOR_LIGHT_BLUE, SoundType.MOSS).strength(0.6F));
    public static final DeferredBlock<Block> RIFT_VEINED_STONE = block("rift_veined_stone", Block::new,
            props(MapColor.COLOR_CYAN, SoundType.STONE).strength(1.8F, 6.0F).requiresCorrectToolForDrops()
                    .lightLevel(state -> 7).emissiveRendering((state, level, pos) -> true));
    public static final DeferredBlock<Block> RIFT_VEINED_DEEPSLATE = block("rift_veined_deepslate", Block::new,
            props(MapColor.COLOR_CYAN, SoundType.DEEPSLATE).strength(3.0F, 6.0F).requiresCorrectToolForDrops()
                    .lightLevel(state -> 7).emissiveRendering((state, level, pos) -> true));
    public static final DeferredBlock<Block> TORN_CRUST = block("torn_crust", Block::new,
            props(MapColor.TERRACOTTA_PURPLE, SoundType.TUFF).strength(1.6F, 6.0F).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> SEAM_STONE = block("seam_stone", Block::new,
            props(MapColor.COLOR_GRAY, SoundType.STONE).strength(1.6F, 6.0F).requiresCorrectToolForDrops());
    public static final DeferredBlock<TransparentBlock> RIFT_CRYSTAL = block("rift_crystal", TransparentBlock::new,
            props(MapColor.COLOR_PURPLE, SoundType.AMETHYST).strength(1.5F).requiresCorrectToolForDrops()
                    .noOcclusion().lightLevel(state -> 10)
                    .isValidSpawn((state, level, pos, type) -> false)
                    .isRedstoneConductor((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false));
    /** The sea of light. Nothing breaks it, and nothing stands on it. */
    public static final DeferredBlock<RiftLightBlock> RIFT_LIGHT = block("rift_light", RiftLightBlock::new,
            props(MapColor.DIAMOND, SoundType.AMETHYST).strength(-1.0F, 3600000.0F).noLootTable().noCollission()
                    .lightLevel(state -> 15).emissiveRendering((state, level, pos) -> true)
                    .isValidSpawn((state, level, pos, type) -> false));
    /** Water falling the wrong way. It lifts whatever enters it, and nothing breaks it. */
    public static final DeferredBlock<UpfallBlock> UPFALL = block("upfall", UpfallBlock::new,
            props(MapColor.WATER, SoundType.EMPTY).strength(-1.0F, 3600000.0F).noLootTable().noCollission()
                    .noOcclusion().lightLevel(state -> 8).pushReaction(PushReaction.BLOCK)
                    .isValidSpawn((state, level, pos, type) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false));
    public static final DeferredBlock<FirmamentPlantBlock> GLIMMER_GRASS = block("glimmer_grass", FirmamentPlantBlock::new,
            plant(MapColor.COLOR_LIGHT_BLUE, SoundType.GRASS).lightLevel(state -> 4).replaceable());
    public static final DeferredBlock<LumenFrondBlock> LUMEN_FROND = block("lumen_frond", LumenFrondBlock::new,
            plant(MapColor.COLOR_MAGENTA, SoundType.GRASS).lightLevel(state -> 9));
    public static final DeferredBlock<FirmamentPlantBlock> CRYSTAL_SHRUB = block("crystal_shrub", FirmamentPlantBlock::new,
            plant(MapColor.COLOR_PURPLE, SoundType.AMETHYST_CLUSTER).lightLevel(state -> 6));
    public static final DeferredBlock<VeilVineBlock> VEIL_VINE = block("veil_vine", VeilVineBlock::new,
            plant(MapColor.COLOR_CYAN, SoundType.CAVE_VINES).lightLevel(state -> 6));

    private MagicalFirmament() {}

    private static BlockBehaviour.Properties props(MapColor colour, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(colour).sound(sound);
    }

    private static BlockBehaviour.Properties plant(MapColor colour, SoundType sound) {
        return props(colour, sound).noCollission().instabreak().noOcclusion().pushReaction(PushReaction.DESTROY)
                .offsetType(BlockBehaviour.OffsetType.XZ);
    }

    private static <B extends Block> DeferredBlock<B> block(String path, Function<BlockBehaviour.Properties, B> factory,
            BlockBehaviour.Properties properties) {
        DeferredBlock<B> block = BLOCKS.registerBlock(path, factory, properties);
        ITEMS_IN_ORDER.add(ITEMS.registerSimpleBlockItem(block));
        PATHS.add(path);
        return block;
    }

    public static List<DeferredItem<BlockItem>> items() {
        return Collections.unmodifiableList(ITEMS_IN_ORDER);
    }

    public static List<String> paths() {
        return Collections.unmodifiableList(PATHS);
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
    }
}
