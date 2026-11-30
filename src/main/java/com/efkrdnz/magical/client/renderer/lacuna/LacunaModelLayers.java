package com.efkrdnz.magical.client.renderer.lacuna;

import com.efkrdnz.magical.MagicalMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Registers the Lacuna's model layer. */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class LacunaModelLayers {
    private LacunaModelLayers() {}

    @SubscribeEvent
    public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(LacunaModel.LAYER, LacunaModel::createLayer);
    }
}
