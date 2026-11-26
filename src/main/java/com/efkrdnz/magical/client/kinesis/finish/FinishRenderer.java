package com.efkrdnz.magical.client.kinesis.finish;

import com.efkrdnz.magical.client.kinesis.GhostHandRenderer;
import com.efkrdnz.magical.client.kinesis.GhostHandRenderer.Frame;
import com.efkrdnz.magical.client.kinesis.ReadyHandsRenderer;
import com.efkrdnz.magical.client.kinesis.ReadyHandsRenderer.Home;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.finish.FinishHands;
import com.efkrdnz.magical.magic.kinesis.finish.Fingers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Draws the finishers: the bodies and their pieces among the entities, the hands with every other ghost hand. */
public final class FinishRenderer {
    private static final int RED = 0xFF8A80;

    private FinishRenderer() {}

    public static void bodies(RenderLevelStageEvent event, Minecraft minecraft) {
        if (ClientFinishers.scenes().isEmpty() && ClientFinishers.debris().isEmpty()) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        Vec3 camera = event.getCamera().getPosition();
        for (FinishScene scene : ClientFinishers.scenes()) {
            scene.draw(minecraft.level, event.getPoseStack(), buffers, camera, partial);
        }
        for (Debris piece : ClientFinishers.debris()) {
            piece.draw(minecraft.level, event.getPoseStack(), buffers, camera, partial);
        }
        buffers.endBatch();
    }

    /** True when anything was drawn. */
    public static boolean hands(Frame frame, Minecraft minecraft, float partial) {
        boolean isDrawn = false;
        for (FinishScene scene : ClientFinishers.scenes()) {
            Entity wielder = minecraft.level.getEntity(scene.wielder());
            if (wielder == null || scene.hands() == 0) {
                continue;
            }
            for (int side : new int[] {HandPair.LEFT, HandPair.RIGHT}) {
                if ((scene.hands() & side) != 0) {
                    hand(frame, minecraft, scene, wielder, side, partial);
                    isDrawn = true;
                }
            }
        }
        return isDrawn;
    }

    private static void hand(Frame frame, Minecraft minecraft, FinishScene scene, Entity wielder, int side, float partial) {
        boolean isRight = side == HandPair.RIGHT;
        Home home = ReadyHandsRenderer.home(minecraft, wielder, isRight, partial);
        FinishHands.Hand hand = scene.hand(side, partial, home.at(), home.size());
        float age = wielder.tickCount + partial;
        if (hand == null) {
            GhostHandRenderer.draw(frame, home.at(), home.palm(), home.fingers(), home.size(), Fingers.curl(home.curl()), isRight, 1.0F, age, 0xFFFFFF);
            return;
        }
        double weight = scene.presence(partial);
        Vec3 palm = home.palm().lerp(hand.palm(), weight);
        Vec3 fingers = home.fingers().lerp(hand.fingers(), weight);
        GhostHandRenderer.draw(frame, hand.at(), palm.lengthSqr() < 1.0E-4D ? hand.palm() : palm.normalize(), fingers, (float) hand.size(), hand.joints(),
                isRight, 1.0F, age, blend(weight));
    }

    private static int blend(double weight) {
        int green = (int) (255 - (255 - (RED >> 8 & 255)) * weight);
        int blue = (int) (255 - (255 - (RED & 255)) * weight);
        return 0xFF0000 | green << 8 | blue;
    }
}
