package com.efkrdnz.magical.client.soul;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.kinesis.ReapHandsRenderer;
import com.efkrdnz.magical.client.renderer.iris.IrisCompat;
import com.efkrdnz.magical.client.soul.ClientSpirits.Spirit;
import com.efkrdnz.magical.client.soul.SoulRenderer.Look;
import com.efkrdnz.magical.magic.kinesis.soul.LeavePose;
import com.efkrdnz.magical.magic.kinesis.soul.SoulMath;
import com.efkrdnz.magical.network.SpiritPayload.Stage;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/** Souls that are not entities of their own: players out of their bodies, and what crosses between a pair of hands. */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class SoulLayer {
    private static final float RISING = 10.0F;

    private SoulLayer() {}

    /** One soul, at a place in the world. */
    public static void draw(PoseStack pose, MultiBufferSource buffers, Vec3 camera, LivingEntity body, Vec3 at, Look look, float partial) {
        pose.pushPose();
        pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
        SoulRenderer.draw(pose, buffers, at.subtract(camera), body, look, partial);
        pose.popPose();
    }

    /** A player who is out is seen as what is out. */
    @SubscribeEvent
    public static void onPlayer(RenderPlayerEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (SoulRenderer.isDrawing() || minecraft.level == null || !(minecraft.level.getEntity(event.getRenderState().id) instanceof AbstractClientPlayer player)) {
            return;
        }
        Spirit spirit = ClientSpirits.of(player.getId());
        if (spirit == null || spirit.stage != Stage.OUT) {
            return;
        }
        event.setCanceled(true);
        float partial = event.getPartialTick();
        Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
        Vec3 feet = player.getPosition(partial).subtract(camera);
        float age = spirit.age + partial;
        float strain = strain(spirit, player, partial);
        Entity body = minecraft.level.getEntity(spirit.payload.body());
        SoulRenderer.draw(event.getPoseStack(), event.getMultiBufferSource(), feet, player,
                new Look(event.getRenderState().bodyRot, age, 0.2F, strain * 0.6F, SoulRenderer.blink(age), Mth.clamp(age / RISING, 0.2F, 1.0F),
                        body == null || age > 60.0F && strain < 0.05F ? null : SoulRenderer.chest(body, camera, partial)), partial);
    }

    private static float strain(Spirit spirit, Entity player, float partial) {
        Entity body = player.level().getEntity(spirit.payload.body());
        return body == null ? 0.0F : (float) Mth.clamp((body.getPosition(partial).distanceTo(player.getPosition(partial)) - SoulMath.TETHER * 0.7D)
                / (SoulMath.TORN - SoulMath.TETHER * 0.7D), 0.0D, 1.0D);
    }

    @SubscribeEvent
    public static void onStage(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || minecraft.level == null || IrisCompat.isRenderingShadowPass()) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        boolean drawn = ReapHandsRenderer.souls(event.getPoseStack(), buffers, camera, partial);
        for (Spirit spirit : ClientSpirits.all()) {
            drawn |= spirit(event.getPoseStack(), buffers, minecraft, camera, spirit, partial);
        }
        if (drawn) {
            buffers.endBatch();
        }
    }

    private static boolean spirit(PoseStack pose, MultiBufferSource buffers, Minecraft minecraft, Vec3 camera, Spirit spirit, float partial) {
        Entity entity = minecraft.level.getEntity(spirit.payload.player());
        if (!(entity instanceof LivingEntity player)) {
            return false;
        }
        boolean own = player == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
        float age = spirit.age + partial;
        if (spirit.stage == Stage.DRAWING) {
            // It starts to come while the hands haul.
            float out = Mth.clamp((age - 9.0F) / (LeavePose.TICKS - 9.0F), 0.0F, 1.0F);
            if (own || out <= 0.0F) {
                return false;
            }
            Vec3 ahead = Vec3.directionFromRotation(0.0F, player.getViewYRot(partial)).scale(0.75D * out * out);
            draw(pose, buffers, camera, player, player.getPosition(partial).add(ahead).add(0.0D, 0.22D * out * out, 0.0D),
                    new Look(player.getViewYRot(partial), age, 0.3F, 0.0F, 0.0F, 0.8F * out, SoulRenderer.chest(player, camera, partial)), partial);
            return true;
        }
        Entity body = minecraft.level.getEntity(spirit.payload.body());
        if (spirit.stage != Stage.OUT || body == null) {
            return false;
        }
        Vec3 end = own ? player.getEyePosition(partial).subtract(camera).add(0.0D, -0.55D, 0.0D).add(player.getViewVector(partial).scale(0.2D))
                : SoulRenderer.chest(player, camera, partial);
        SoulRenderer.cord(buffers, SoulRenderer.chest(body, camera, partial), end, strain(spirit, player, partial), age, own ? 0.85F : 1.0F);
        return true;
    }
}
