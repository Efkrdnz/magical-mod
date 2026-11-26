package com.efkrdnz.magical.client.soul;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.registry.MagicalEntities;
import com.google.common.reflect.TypeToken;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/** The renderers of what Reap puts in the world, and how a body with nobody in it hangs. */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class SoulRenderSetup {
    private static final float HUNG = 52.0F;

    private SoulRenderSetup() {}

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MagicalEntities.PULLED_SOUL.get(), PulledSoulRenderer::new);
        event.registerEntityRenderer(MagicalEntities.SOUL_GOLEM.get(), SoulGolemRenderer::new);
        event.registerEntityRenderer(MagicalEntities.BOULDER.get(), com.efkrdnz.magical.client.puppet.BoulderRenderer::new);
        // Drawn with the strings, by StrandRenderer.
        event.registerEntityRenderer(MagicalEntities.CRADLE.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(MagicalEntities.GREAT_PUPPET.get(), com.efkrdnz.magical.client.puppet.GreatPuppetRenderer::new);
    }

    @SubscribeEvent
    public static void onModifiers(RegisterRenderStateModifiersEvent event) {
        event.registerEntityModifier(new TypeToken<LivingEntityRenderer<? extends LivingEntity, LivingEntityRenderState, ?>>() {}, SoulRenderSetup::hang);
    }

    private static void hang(LivingEntity body, LivingEntityRenderState state) {
        if (!SoulRenderer.isDrawing() && ClientSouls.isEmptied(body.getId())) {
            state.xRot = HUNG;
            state.yRot = 6.0F;
            state.walkAnimationSpeed = 0.0F;
            state.ageInTicks = 0.0F;
        }
    }
}
