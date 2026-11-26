package com.efkrdnz.magical.tower.floor.firmament;

import com.efkrdnz.magical.registry.MagicalFirmament;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * The block for each {@link Mat}. Built on first use, so no static field reads a registry holder
 * before the registries are filled.
 */
public final class FirmamentPalette {
    private static volatile Map<Mat, BlockState> states;

    private FirmamentPalette() {}

    public static BlockState state(Mat mat) {
        Map<Mat, BlockState> map = states;
        if (map == null) {
            map = build();
            states = map;
        }
        return map.get(mat);
    }

    private static Map<Mat, BlockState> build() {
        Map<Mat, BlockState> map = new EnumMap<>(Mat.class);
        map.put(Mat.AIR, Blocks.AIR.defaultBlockState());
        map.put(Mat.STARMOSS, MagicalFirmament.STARMOSS.get().defaultBlockState());
        map.put(Mat.CALCITE, Blocks.CALCITE.defaultBlockState());
        map.put(Mat.TUFF, Blocks.TUFF.defaultBlockState());
        map.put(Mat.DRIPSTONE, Blocks.DRIPSTONE_BLOCK.defaultBlockState());
        map.put(Mat.SMOOTH_BASALT, Blocks.SMOOTH_BASALT.defaultBlockState());
        map.put(Mat.DEEPSLATE, Blocks.DEEPSLATE.defaultBlockState());
        map.put(Mat.COBBLED_DEEPSLATE, Blocks.COBBLED_DEEPSLATE.defaultBlockState());
        map.put(Mat.AMETHYST, Blocks.AMETHYST_BLOCK.defaultBlockState());
        map.put(Mat.BLACKSTONE, Blocks.BLACKSTONE.defaultBlockState());
        map.put(Mat.VEINED_STONE, MagicalFirmament.RIFT_VEINED_STONE.get().defaultBlockState());
        map.put(Mat.VEINED_DEEPSLATE, MagicalFirmament.RIFT_VEINED_DEEPSLATE.get().defaultBlockState());
        map.put(Mat.TORN_CRUST, MagicalFirmament.TORN_CRUST.get().defaultBlockState());
        map.put(Mat.SEAM_STONE, MagicalFirmament.SEAM_STONE.get().defaultBlockState());
        map.put(Mat.RIFT_CRYSTAL, MagicalFirmament.RIFT_CRYSTAL.get().defaultBlockState());
        map.put(Mat.RIFT_LIGHT, MagicalFirmament.RIFT_LIGHT.get().defaultBlockState());
        map.put(Mat.WATER, Blocks.WATER.defaultBlockState());
        map.put(Mat.UPFALL, MagicalFirmament.UPFALL.get().defaultBlockState());
        map.put(Mat.GLIMMER_GRASS, MagicalFirmament.GLIMMER_GRASS.get().defaultBlockState());
        map.put(Mat.FROND_LOWER, MagicalFirmament.LUMEN_FROND.get().defaultBlockState()
                .setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
        map.put(Mat.FROND_UPPER, MagicalFirmament.LUMEN_FROND.get().defaultBlockState()
                .setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
        map.put(Mat.CRYSTAL_SHRUB, MagicalFirmament.CRYSTAL_SHRUB.get().defaultBlockState());
        map.put(Mat.VEIL_VINE, MagicalFirmament.VEIL_VINE.get().defaultBlockState());
        return map;
    }
}
