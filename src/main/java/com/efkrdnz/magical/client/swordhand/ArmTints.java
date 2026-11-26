package com.efkrdnz.magical.client.swordhand;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** The colour of the metal of a weapon, off its own picture. */
public final class ArmTints {
    private static final int STEEL = 0xD8DCE4;
    /** How bright the brightest of it is made: the texture it tints is grey. */
    private static final float BRIGHT = 255.0F;
    private static final Map<Item, Integer> TINTS = new HashMap<>();

    private ArmTints() {}

    public static int[] of(List<ItemStack> arms) {
        return arms.isEmpty() ? new int[] {STEEL} : arms.stream().mapToInt(ArmTints::of).toArray();
    }

    public static int of(ItemStack arm) {
        return arm.isEmpty() ? STEEL : TINTS.computeIfAbsent(arm.getItem(), item -> read(arm));
    }

    private static int read(ItemStack arm) {
        Minecraft minecraft = Minecraft.getInstance();
        ItemStackRenderState state = new ItemStackRenderState();
        minecraft.getItemModelResolver().updateForTopItem(state, arm, ItemDisplayContext.GUI, false, minecraft.level, null, 0);
        TextureAtlasSprite sprite = state.isEmpty() ? null : state.pickParticleIcon(RandomSource.create(0L));
        if (sprite == null) {
            return STEEL;
        }
        double[] sum = new double[4];
        for (int x = 0; x < sprite.contents().width(); x++) {
            for (int y = 0; y < sprite.contents().height(); y++) {
                int rgba = sprite.getPixelRGBA(0, x, y);
                if ((rgba >>> 24) < 128) {
                    continue;
                }
                double r = rgba >> 16 & 255;
                double g = rgba >> 8 & 255;
                double b = rgba & 255;
                // The metal is what is bright: leather and wood hardly count.
                double weight = Math.pow(Math.max(r, Math.max(g, b)) / 255.0D, 3.0D);
                sum[0] += r * weight;
                sum[1] += g * weight;
                sum[2] += b * weight;
                sum[3] += weight;
            }
        }
        double most = Math.max(sum[0], Math.max(sum[1], sum[2]));
        if (sum[3] <= 0.0D || most <= 0.0D) {
            return STEEL;
        }
        float[] out = new float[3];
        for (int i = 0; i < 3; i++) {
            // Its hue, and only some of it: they are one blade.
            out[i] = (float) (BRIGHT * (0.35D + 0.65D * sum[i] / most));
        }
        return (int) out[0] << 16 | (int) out[1] << 8 | (int) out[2];
    }
}
