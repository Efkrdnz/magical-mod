package com.efkrdnz.magical.client.machine;

import com.efkrdnz.magical.machine.ManaCellBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** The mana in a cell: a column inside the glass that rises as it fills. */
public final class ManaCellRenderer implements BlockEntityRenderer<ManaCellBlockEntity> {
    private static final float INSET_LOW = 4.2F / 16.0F;
    private static final float INSET_HIGH = 11.8F / 16.0F;
    private static final float FLOOR = 2.2F / 16.0F;
    private static final float BRIM = 13.8F / 16.0F;

    public ManaCellRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(ManaCellBlockEntity cell, float partial, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        float fill = cell.store().fill();
        if (fill <= 0.0F) {
            return;
        }
        float top = FLOOR + (BRIM - FLOOR) * fill;
        ManaFlowDraw.column(ManaFlowDraw.buffer(buffers), poses.last().pose(), INSET_LOW, INSET_LOW, INSET_HIGH, INSET_HIGH, FLOOR, top,
                ManaFlowDraw.MANA, 0.85F);
    }
}
