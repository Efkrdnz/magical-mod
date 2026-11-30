package com.efkrdnz.magical.client.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.ClientMagicState;
import com.efkrdnz.magical.client.MagicalKeyMappings;
import com.efkrdnz.magical.client.rend.ClientRend;
import com.efkrdnz.magical.client.soul.ClientSouls;
import com.efkrdnz.magical.entity.SpaceSubspaceEntity;
import com.efkrdnz.magical.magic.kinesis.HandStance;
import com.efkrdnz.magical.magic.kinesis.KinesisGesture;
import com.efkrdnz.magical.magic.kinesis.KinesisLadder;
import com.efkrdnz.magical.magic.physics.SpaceDomains;
import com.efkrdnz.magical.network.KinesisGesturePayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * The mouse, while a Telekinesis key is down and the hand is up: it is the hand's own then, so the
 * block in front is not mined and the hotbar does not turn. The two buttons are the powers of the Hold
 * chosen, the scroll is how far off the hand is, and the wheel button (the middle one unless rebound)
 * brings up {@link KinesisHoldWheel}. With no key down a button is ours only with nothing in the main
 * hand, while the palm on its side holds a caught projectile or the hands stand in Brawl ({@link
 * BrawlInput}). The server decides what a gesture is worth.
 */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class KinesisGestureInput {
    private static boolean leftDown;
    private static boolean rightDown;
    private static boolean wheelByKey;
    /** The buttons whose press was a blow of the ready hands: their release is ours too, for hands that are in the air. */
    private static boolean leftStruck;
    private static boolean rightStruck;
    /** The middle button went to a chop: its release is ours too. */
    private static boolean chopped;

    private KinesisGestureInput() {}

    public static boolean handleScroll(double delta) {
        if (delta == 0.0D) {
            return false;
        }
        if ((ClientRend.ripping() || ClientSouls.holding()) && Minecraft.getInstance().screen == null) {
            send(delta > 0.0D ? KinesisGesture.FARTHER : KinesisGesture.NEARER);
            return true;
        }
        if (!holding()) {
            if (cyclesModes()) {
                send(delta > 0.0D ? KinesisGesture.MODE_PREV : KinesisGesture.MODE_NEXT);
                return true;
            }
            if (squeezes() || cups()) {
                send(delta > 0.0D ? KinesisGesture.FARTHER : KinesisGesture.NEARER);
                return true;
            }
            return false;
        }
        if (KinesisHoldWheel.active()) {
            KinesisHoldWheel.step(delta > 0.0D ? -1 : 1);
        } else {
            send(delta > 0.0D ? KinesisGesture.FARTHER : KinesisGesture.NEARER);
        }
        return true;
    }

    public static boolean handleMouseButton(int button, int action) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_MIDDLE && !holding()) {
            if (action == GLFW.GLFW_PRESS && chops()) {
                chopped = true;
                send(KinesisGesture.CHOP);
                return true;
            }
            if (action == GLFW.GLFW_RELEASE && chopped) {
                chopped = false;
                return true;
            }
        }
        if (MagicalKeyMappings.HOLD_WHEEL.matchesMouse(button)) {
            return wheel(action);
        }
        boolean left = button == GLFW.GLFW_MOUSE_BUTTON_LEFT;
        if (!left && button != GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            return false;
        }
        if (action == GLFW.GLFW_RELEASE) {
            // Only a press of ours has a release of ours: the rest of the game keeps its own.
            return lift(left) | letUp(left);
        }
        if (action == GLFW.GLFW_PRESS && !holding() && (ClientReadyHands.throwable(left) || BrawlInput.strikes(left))) {
            if (left) {
                leftStruck = true;
            } else {
                rightStruck = true;
            }
            send(left ? KinesisGesture.LEFT : KinesisGesture.RIGHT);
            return true;
        }
        if (action != GLFW.GLFW_PRESS || !holding()) {
            return false;
        }
        if (KinesisHoldWheel.active()) {
            return true;
        }
        if (left) {
            leftDown = true;
        } else {
            rightDown = true;
        }
        send(left ? KinesisGesture.LEFT : KinesisGesture.RIGHT);
        return true;
    }

    private static boolean wheel(int action) {
        if (action == GLFW.GLFW_PRESS && holding()) {
            KinesisHoldWheel.open();
            return true;
        }
        if (action == GLFW.GLFW_RELEASE && KinesisHoldWheel.active()) {
            KinesisHoldWheel.commit();
            return true;
        }
        return false;
    }

    /** Sneaking with the hands out in a stance of several modes and nothing in ours: the wheel walks the modes. */
    private static boolean cyclesModes() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientReadyHands.Shown own = ClientReadyHands.own();
        if (own == null || !own.payload.out() || own.mode() == null || minecraft.screen != null
                || !minecraft.player.isShiftKeyDown() || !minecraft.player.getMainHandItem().isEmpty()) {
            return false;
        }
        for (KeyMapping cast : MagicalKeyMappings.CAST_SLOTS) {
            if (cast.isDown()) {
                return false;
            }
        }
        return true;
    }

    /** Rend in its Crack mode with nothing in ours: the middle button is a chop. */
    private static boolean chops() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientReadyHands.Shown own = ClientReadyHands.own();
        if (own == null || !own.payload.out() || own.mode() != com.efkrdnz.magical.magic.kinesis.StanceMode.CRACK
                || minecraft.screen != null || minecraft.player.isSpectator() || !minecraft.player.getMainHandItem().isEmpty()) {
            return false;
        }
        for (KeyMapping cast : MagicalKeyMappings.CAST_SLOTS) {
            if (cast.isDown()) {
                return false;
            }
        }
        return true;
    }

    /** Rend in its Squeeze mode inside a domain of our own, with nothing in ours: the wheel is the wall of it. */
    private static boolean squeezes() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientReadyHands.Shown own = ClientReadyHands.own();
        if (own == null || !own.payload.out() || own.mode() != com.efkrdnz.magical.magic.kinesis.StanceMode.SQUEEZE
                || minecraft.screen != null || !minecraft.player.getMainHandItem().isEmpty()) {
            return false;
        }
        for (KeyMapping cast : MagicalKeyMappings.CAST_SLOTS) {
            if (cast.isDown()) {
                return false;
            }
        }
        for (SpaceSubspaceEntity domain : SpaceDomains.in(minecraft.level)) {
            if (domain.ownedBy(minecraft.player) && domain.containsEntity(minecraft.player)) {
                return true;
            }
        }
        return false;
    }

    /** The hands of Sound, of swords or of strings out, and a button of theirs down or their wielder sneaking with nothing in their own: the wheel is how they are cupped, what is in them, or how much of it is let out. */
    private static boolean cups() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientReadyHands.Shown own = ClientReadyHands.own();
        if (own == null || !own.payload.out() || own.stance() != HandStance.RESOUND && own.stance() != HandStance.SWORDHAND && own.stance() != HandStance.PUPPETEER || minecraft.screen != null) {
            return false;
        }
        if (leftStruck || rightStruck) {
            return true;
        }
        for (KeyMapping cast : MagicalKeyMappings.CAST_SLOTS) {
            if (cast.isDown()) {
                return false;
            }
        }
        return minecraft.player.isShiftKeyDown() && minecraft.player.getMainHandItem().isEmpty();
    }

    private static boolean lift(boolean left) {
        if (!(left ? leftDown : rightDown)) {
            return false;
        }
        if (left) {
            leftDown = false;
        } else {
            rightDown = false;
        }
        send(left ? KinesisGesture.LEFT_UP : KinesisGesture.RIGHT_UP);
        return true;
    }

    private static boolean letUp(boolean left) {
        if (!(left ? leftStruck : rightStruck)) {
            return false;
        }
        if (left) {
            leftStruck = false;
        } else {
            rightStruck = false;
        }
        send(left ? KinesisGesture.LEFT_UP : KinesisGesture.RIGHT_UP);
        return true;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (Minecraft.getInstance().player == null) {
            leftDown = false;
            rightDown = false;
            leftStruck = false;
            rightStruck = false;
            chopped = false;
            wheelByKey = false;
            KinesisHoldWheel.cancel();
            return;
        }
        if (Minecraft.getInstance().screen != null) {
            // A screen has the mouse now, and the release with it.
            letUp(true);
            letUp(false);
        }
        if (!holding()) {
            lift(true);
            lift(false);
            KinesisHoldWheel.cancel();
            wheelByKey = false;
            return;
        }
        if (Minecraft.getInstance().options.hideGui) {
            KinesisHoldWheel.cancel();
        }
        pollWheelKey();
    }

    /** The wheel bound to the keyboard: the mouse handler never hears of it. */
    private static void pollWheelKey() {
        if (MagicalKeyMappings.HOLD_WHEEL.getKey().getType() == InputConstants.Type.MOUSE) {
            return;
        }
        boolean down = MagicalKeyMappings.HOLD_WHEEL.isDown();
        if (down && !wheelByKey) {
            KinesisHoldWheel.open();
        } else if (!down && wheelByKey) {
            KinesisHoldWheel.commit();
        }
        wheelByKey = down;
    }

    /** A number key while the hand is up picks off the wheel without opening it; true if it was ours. */
    public static boolean claimsNumbers() {
        return holding();
    }

    public static void chooseNumber(int i) {
        KinesisHoldWheel.chooseAt(i);
    }

    private static void send(KinesisGesture gesture) {
        PacketDistributor.sendToServer(new KinesisGesturePayload(gesture.ordinal()));
    }

    /** A hand of ours is up and the key that holds it is still down. */
    public static boolean holding() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null || ClientKinesisHands.own() == null) {
            return false;
        }
        for (int slot = 0; slot < MagicalKeyMappings.CAST_SLOTS.length; slot++) {
            ResourceLocation skill = ClientMagicState.get().equippedSkill(slot);
            if (skill != null && KinesisLadder.isLadder(skill.getPath()) && MagicalKeyMappings.CAST_SLOTS[slot].isDown()) {
                return true;
            }
        }
        return false;
    }
}
