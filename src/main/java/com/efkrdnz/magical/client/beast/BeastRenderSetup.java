package com.efkrdnz.magical.client.beast;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.model.beast.ThunderhornWolfModel;
import com.efkrdnz.magical.client.renderer.beast.ThunderArcRenderer;
import com.efkrdnz.magical.client.renderer.beast.ThunderBoltRenderer;
import com.efkrdnz.magical.client.renderer.beast.ThunderhornWolfRenderer;
import com.efkrdnz.magical.registry.MagicalEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The floor beasts' models and renderers. */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class BeastRenderSetup {
    private BeastRenderSetup() {
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ThunderhornWolfModel.LAYER_LOCATION, ThunderhornWolfModel::createBodyLayer);
        event.registerLayerDefinition(com.efkrdnz.magical.client.model.beast.RimeplumeOwlModel.LAYER_LOCATION,
                com.efkrdnz.magical.client.model.beast.RimeplumeOwlModel::createBodyLayer);
        event.registerLayerDefinition(com.efkrdnz.magical.client.model.beast.IroncladBearModel.LAYER_LOCATION,
                com.efkrdnz.magical.client.model.beast.IroncladBearModel::createBodyLayer);
        event.registerLayerDefinition(com.efkrdnz.magical.client.model.beast.AshmaneLionModel.LAYER_LOCATION,
                com.efkrdnz.magical.client.model.beast.AshmaneLionModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MagicalEntities.THUNDERHORN_WOLF.get(), ThunderhornWolfRenderer::new);
        event.registerEntityRenderer(MagicalEntities.THUNDER_BOLT.get(), ThunderBoltRenderer::new);
        event.registerEntityRenderer(MagicalEntities.THUNDER_ARC.get(), ThunderArcRenderer::new);
        event.registerEntityRenderer(MagicalEntities.IRONCLAD_BEAR.get(), com.efkrdnz.magical.client.renderer.beast.IroncladBearRenderer::new);
        event.registerEntityRenderer(MagicalEntities.IRON_PLATE.get(), com.efkrdnz.magical.client.renderer.beast.IronPlateRenderer::new);
        event.registerEntityRenderer(MagicalEntities.STONE_RING.get(), com.efkrdnz.magical.client.renderer.beast.StoneRingRenderer::new);
        event.registerEntityRenderer(MagicalEntities.FAULT_LINE.get(), com.efkrdnz.magical.client.renderer.beast.FaultLineRenderer::new);
        event.registerEntityRenderer(MagicalEntities.ASHMANE_LION.get(), com.efkrdnz.magical.client.renderer.beast.AshmaneLionRenderer::new);
        event.registerEntityRenderer(MagicalEntities.LION_BEAM.get(), com.efkrdnz.magical.client.renderer.beast.LionBeamRenderer::new);
        event.registerEntityRenderer(MagicalEntities.EMBER.get(), com.efkrdnz.magical.client.renderer.beast.EmberRenderer::new);
        event.registerEntityRenderer(MagicalEntities.LION_FIRE.get(), com.efkrdnz.magical.client.renderer.beast.LionFireRenderer::new);
        event.registerEntityRenderer(MagicalEntities.RIMEPLUME_OWL.get(), com.efkrdnz.magical.client.renderer.beast.RimeplumeOwlRenderer::new);
        event.registerEntityRenderer(MagicalEntities.ICE_QUILL.get(), com.efkrdnz.magical.client.renderer.beast.IceQuillRenderer::new);
        event.registerEntityRenderer(MagicalEntities.FROST_SHELL.get(), com.efkrdnz.magical.client.renderer.beast.FrostShellRenderer::new);
        event.registerEntityRenderer(MagicalEntities.ICE_SPIKES.get(), com.efkrdnz.magical.client.renderer.beast.IceSpikesRenderer::new);
    }
}
