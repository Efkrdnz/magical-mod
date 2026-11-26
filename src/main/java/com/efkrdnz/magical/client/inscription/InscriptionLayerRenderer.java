package com.efkrdnz.magical.client.inscription;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** What is cut into an item, drawn as one more layer of it. */
final class InscriptionLayerRenderer implements SpecialModelRenderer<InscriptionLayer.Drawn> {
    static final InscriptionLayerRenderer INSTANCE = new InscriptionLayerRenderer();

    private InscriptionLayerRenderer() {
    }

    @Override
    public InscriptionLayer.Drawn extractArgument(ItemStack stack) {
        return null;
    }

    @Override
    public void render(InscriptionLayer.Drawn drawn, ItemDisplayContext context, PoseStack poses, MultiBufferSource buffers, int light,
            int overlay, boolean foil) {
        if (drawn != null) {
            float fine = context == ItemDisplayContext.GUI ? PlateLight.COARSE : PlateLight.FINE;
            PlateLight.draw(drawn.mesh(), drawn.frame(), drawn.inscription(), drawn.charge(), fine, poses, buffers, light);
        }
    }
}
