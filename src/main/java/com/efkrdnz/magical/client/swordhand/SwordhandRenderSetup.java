package com.efkrdnz.magical.client.swordhand;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.registry.MagicalEntities;
import com.google.common.reflect.TypeToken;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/** The Host is drawn with the hands, and a blade that has been caught is not in the hand it came from. */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class SwordhandRenderSetup {
    private SwordhandRenderSetup() {}

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MagicalEntities.SWORD_HOST.get(), NoopRenderer::new);
        event.registerEntityRenderer(MagicalEntities.LONG_CUT.get(), NoopRenderer::new);
        event.registerEntityRenderer(MagicalEntities.PINCUSHION.get(), NoopRenderer::new);
    }

    @SubscribeEvent
    public static void onModifiers(RegisterRenderStateModifiersEvent event) {
        event.registerEntityModifier(new TypeToken<LivingEntityRenderer<? extends LivingEntity, LivingEntityRenderState, ?>>() {}, SwordhandRenderSetup::empty);
    }

    private static void empty(LivingEntity body, LivingEntityRenderState state) {
        if (state instanceof ArmedEntityRenderState armed && ClientSwordhand.isEmptied(body)) {
            (armed.mainArm == HumanoidArm.RIGHT ? armed.rightHandItem : armed.leftHandItem).clear();
        }
    }
}
