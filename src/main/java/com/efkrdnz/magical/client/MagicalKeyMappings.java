package com.efkrdnz.magical.client;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.kinesis.KinesisGestureInput;
import com.efkrdnz.magical.magic.MagicContent;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.IKeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import org.lwjgl.glfw.GLFW;

public final class MagicalKeyMappings {
    public static final String CATEGORY = "key.categories." + MagicalMod.MODID;
    public static final KeyMapping[] CAST_SLOTS = new KeyMapping[MagicContent.LOADOUT_SIZE];
    public static final KeyMapping OPEN_CODEX = create("open_codex", GLFW.GLFW_KEY_K);
    public static final KeyMapping OPEN_WHEEL = create("open_wheel", GLFW.GLFW_KEY_B);
    public static final KeyMapping REFILL_BARRIER = create("refill_barrier", GLFW.GLFW_KEY_R);
    /** The Grimoire, anywhere: the Library, the four incantations, and the held staff's sockets. */
    public static final KeyMapping OPEN_GRIMOIRE = create("open_grimoire", GLFW.GLFW_KEY_G);
    /** Works what is inscribed in hand, so a bow still draws and a shield still blocks. */
    public static final KeyMapping WORK_INSCRIPTION = create("work_inscription", GLFW.GLFW_KEY_N);
    /** The wheel of Holds. Live only while a Telekinesis hand is up, so it shares its button with nothing. */
    public static final KeyMapping HOLD_WHEEL = new KeyMapping("key.magical.hold_wheel", HandContext.INSTANCE, KeyModifier.NONE,
            InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_MIDDLE, CATEGORY);

    static {
        CAST_SLOTS[0] = create("cast_slot_1", GLFW.GLFW_KEY_Z);
        CAST_SLOTS[1] = create("cast_slot_2", GLFW.GLFW_KEY_X);
        CAST_SLOTS[2] = create("cast_slot_3", GLFW.GLFW_KEY_C);
        // V used to confirm a wheel selection. The wheel holds loadouts now and commits on release,
        // so the key is free and becomes the fourth cast slot.
        CAST_SLOTS[3] = create("cast_slot_4", GLFW.GLFW_KEY_V);
    }

    private MagicalKeyMappings() {}

    private enum HandContext implements IKeyConflictContext {
        INSTANCE;

        @Override
        public boolean isActive() {
            return KinesisGestureInput.holding();
        }

        @Override
        public boolean conflicts(IKeyConflictContext other) {
            return other == this;
        }
    }

    private static KeyMapping create(String name, int keyCode) {
        return new KeyMapping("key.magical." + name, KeyConflictContext.IN_GAME, KeyModifier.NONE, InputConstants.Type.KEYSYM, keyCode, CATEGORY);
    }
}
