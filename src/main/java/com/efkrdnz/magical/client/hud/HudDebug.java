package com.efkrdnz.magical.client.hud;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.MagicalClientEvents;
import com.efkrdnz.magical.client.MagicalKeyMappings;
import com.mojang.blaze3d.platform.Window;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;

/**
 * Development hooks for looking at the HUD without a hand on the keyboard. All off unless their
 * property is present, so a normal run never touches them.
 *
 * <ul>
 *   <li>{@code -Dmagical.autoCommands=a;120:b;c} ({@code -PautoCommands=...}): sent as chat
 *       commands forty ticks after the player is in a world, or at the tick a {@code N:} prefix
 *       names; from tick eighty any screen the mod opened is closed every ten ticks - so a fresh
 *       world can be given a race, a class, skills and a forced HUD state before a capture.</li>
 *   <li>{@code -Dmagical.autoScreenshot=N[,M...]} ({@code -PautoScreenshot=...}): saves a
 *       screenshot N ticks after the player is in a world, and one more at each further tick
 *       listed.</li>
 *   <li>{@code -Dmagical.autoHold=cast_slot_2} ({@code -PautoHold=...}): presses that key mapping
 *       as a real key is pressed - one click, then held down - from sixty ticks before the first
 *       screenshot until it is taken, so a hold overlay (a radial, the space dials, the switcher,
 *       the blood strip) or a held skill (a Blood Rite) can be captured.</li>
 *   <li>{@code -Dmagical.autoClick=116:247,45;132:339,45} ({@code -PautoClick=...}): moves the
 *       pointer onto each point and presses the
 *       open screen at those GUI coordinates at those ticks, so a tab or a button can be walked
 *       through in one launch; a screen that implements {@link Captured} is never auto-closed.
 *       An entry may name an action instead of a point - {@code scroll-up}, {@code scroll-down},
 *       {@code click-left}, {@code click-right}, {@code click-middle} and the {@code release-} of
 *       each, {@code hold}, {@code release} - which is fed to
 *       the hold overlays rather than to a screen. That is the only way to photograph a hold
 *       overlay in more than one state: {@code -PautoHold} presses its key and lets go at the
 *       first screenshot, so on its own it can only ever show the overlay as it opens, never a
 *       different column focused or a different entry scrolled to.</li>
 *   <li>{@code -Dmagical.autoCamera=third_back} ({@code -PautoCamera=...}): switches to that
 *       perspective ({@code first}, {@code third_back} or {@code third_front}) as soon as the
 *       player is in a world, so an effect worn on the body - a shell, a vein, a rite - can be
 *       captured from outside it.</li>
 *   <li>{@code -Dmagical.autoExit=true} ({@code -PautoExit}): closes the game twenty ticks after
 *       the last screenshot, so a capture can run unattended.</li>
 * </ul>
 */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class HudDebug {
    /** A screen the auto-closer must leave alone, because a capture is of it. */
    public interface Captured {}

    private record Command(int tick, String text) {}

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int COMMANDS_AT_TICK = 40;
    private static final int CLOSE_SCREEN_AT_TICK = 80;
    private static final int HOLD_BEFORE_SCREENSHOT = 60;
    private static final int EXIT_AFTER_SCREENSHOT = 20;
    private static final int[] SCREENSHOT_TICKS = ticks(System.getProperty("magical.autoScreenshot", ""));
    private static final Command[] COMMANDS = commands(System.getProperty("magical.autoCommands", ""));
    private static final Command[] CLICKS = commands(System.getProperty("magical.autoClick", ""));
    private static final String AUTO_HOLD = System.getProperty("magical.autoHold", "");
    private static final String AUTO_CAMERA = System.getProperty("magical.autoCamera", "");
    private static final boolean AUTO_EXIT = Boolean.getBoolean("magical.autoExit");

    /**
     * True when {@code -PautoClick} works the held key itself.
     *
     * <p>The automatic press below stands down in that case. Both driving the same mapping would
     * mean the overlay opened sixty ticks before the first screenshot and shut at it, which is
     * exactly the single-state capture the named actions exist to get past.
     */
    private static final boolean MANUAL_HOLD = Arrays.stream(CLICKS)
            .anyMatch(click -> click.text().trim().equals("hold") || click.text().trim().equals("release"));

    private static final boolean[] SENT = new boolean[COMMANDS.length];
    private static final boolean[] CLICKED = new boolean[CLICKS.length];
    private static int ticksInWorld;
    private static int screenshotsTaken;
    private static boolean cameraSet;
    private static boolean holding;

    private HudDebug() {}

    /** {@code "52,112"} to sorted ticks; anything unparseable is ignored, an empty string is none. */
    private static int[] ticks(String property) {
        List<Integer> ticks = new ArrayList<>();
        for (String part : property.split(",")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            try {
                int tick = Integer.parseInt(trimmed);
                if (tick >= 0) {
                    ticks.add(tick);
                }
            } catch (NumberFormatException bad) {
                LOGGER.warn("HUD auto-screenshot: not a tick: {}", trimmed);
            }
        }
        int[] out = ticks.stream().mapToInt(Integer::intValue).toArray();
        Arrays.sort(out);
        return out;
    }

    /** {@code first}, {@code third_back} or {@code third_front}; anything else is logged and ignored. */
    private static void camera(Minecraft minecraft, String name) {
        CameraType type = switch (name.trim().toLowerCase(Locale.ROOT)) {
            case "first" -> CameraType.FIRST_PERSON;
            case "third_back" -> CameraType.THIRD_PERSON_BACK;
            case "third_front" -> CameraType.THIRD_PERSON_FRONT;
            default -> null;
        };
        if (type == null) {
            LOGGER.warn("HUD auto-camera: not a perspective: {}", name);
            return;
        }
        LOGGER.info("HUD auto-camera: {}", type);
        minecraft.options.setCameraType(type);
    }

    /** {@code "a;120:b"}: each command at the tick its prefix names, or the default tick without one. */
    private static Command[] commands(String property) {
        List<Command> commands = new ArrayList<>();
        for (String part : property.split(";")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            int colon = trimmed.indexOf(':');
            int tick = COMMANDS_AT_TICK;
            if (colon > 0 && trimmed.substring(0, colon).chars().allMatch(Character::isDigit)) {
                tick = Integer.parseInt(trimmed.substring(0, colon));
                trimmed = trimmed.substring(colon + 1).trim();
            }
            commands.add(new Command(tick, trimmed));
        }
        return commands.toArray(new Command[0]);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (SCREENSHOT_TICKS.length == 0 && COMMANDS.length == 0 && CLICKS.length == 0 && AUTO_CAMERA.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            ticksInWorld = 0;
            return;
        }
        ticksInWorld++;
        if (!cameraSet && !AUTO_CAMERA.isEmpty()) {
            cameraSet = true;
            camera(minecraft, AUTO_CAMERA);
        }
        for (int i = 0; i < COMMANDS.length; i++) {
            if (!SENT[i] && ticksInWorld >= COMMANDS[i].tick()) {
                SENT[i] = true;
                LOGGER.info("HUD auto-command: /{}", COMMANDS[i].text());
                minecraft.player.connection.sendCommand(COMMANDS[i].text());
            }
        }
        for (int i = 0; i < CLICKS.length; i++) {
            if (!CLICKED[i] && ticksInWorld >= CLICKS[i].tick()) {
                CLICKED[i] = true;
                click(minecraft, CLICKS[i].text());
            }
        }
        boolean allTaken = screenshotsTaken >= SCREENSHOT_TICKS.length;
        // The mod's onboarding opens a screen per unanswered choice; keep clearing them until the last capture.
        if (COMMANDS.length > 0 && ticksInWorld >= CLOSE_SCREEN_AT_TICK && ticksInWorld % 10 == 0 && !allTaken) {
            if (minecraft.screen instanceof Captured) {
                // A capture is of it, container or not: leave it alone.
            } else if (minecraft.screen instanceof AbstractContainerScreen<?>) {
                minecraft.player.closeContainer();
            } else if (minecraft.screen != null) {
                minecraft.setScreen(null);
            }
        }
        if (!AUTO_HOLD.isEmpty() && !MANUAL_HOLD && SCREENSHOT_TICKS.length > 0) {
            KeyMapping held = heldMapping();
            boolean hold = screenshotsTaken == 0 && ticksInWorld >= SCREENSHOT_TICKS[0] - HOLD_BEFORE_SCREENSHOT;
            if (held != null && hold) {
                if (!holding) {
                    // The click a real press gives, so the slot casts; the polling below only sees isDown.
                    holding = true;
                    KeyMapping.click(held.getKey());
                }
                held.setDown(true);
            } else if (held != null && holding) {
                holding = false;
                held.setDown(false);
            }
        }
        if (!allTaken && ticksInWorld >= SCREENSHOT_TICKS[screenshotsTaken]) {
            screenshotsTaken++;
            Screenshot.grab(minecraft.gameDirectory, minecraft.getMainRenderTarget(),
                    message -> LOGGER.info("HUD auto-screenshot: {}", message.getString()));
        }
        if (AUTO_EXIT && SCREENSHOT_TICKS.length > 0 && screenshotsTaken >= SCREENSHOT_TICKS.length
                && ticksInWorld >= SCREENSHOT_TICKS[SCREENSHOT_TICKS.length - 1] + EXIT_AFTER_SCREENSHOT) {
            LOGGER.info("HUD auto-exit: every screenshot is taken");
            minecraft.stop();
        }
    }

    /**
     * {@code "x,y"} in GUI coordinates: a left press and release on whatever screen is open, or one
     * of the named actions, which go to the hold overlays instead.
     */
    private static void click(Minecraft minecraft, String at) {
        if (action(minecraft, at.trim())) {
            return;
        }
        String[] parts = at.split(",");
        if (parts.length != 2 || minecraft.screen == null) {
            LOGGER.warn("HUD auto-click: nothing to press at {} (screen {})", at, minecraft.screen);
            return;
        }
        try {
            double x = Double.parseDouble(parts[0].trim());
            double y = Double.parseDouble(parts[1].trim());
            LOGGER.info("HUD auto-click: {} on {}", at, minecraft.screen.getClass().getSimpleName());
            // Move the real pointer there first. A click that leaves the cursor where it was is
            // not a click: the render pass reads its mouse position from GLFW, so every hover
            // state - a lit row, a tooltip - would still answer for wherever the mouse actually
            // sits, and a capture of one could never be taken.
            pointAt(minecraft, x, y);
            minecraft.screen.mouseClicked(x, y, 0);
            minecraft.screen.mouseReleased(x, y, 0);
        } catch (NumberFormatException bad) {
            LOGGER.warn("HUD auto-click: not a point: {}", at);
        }
    }

    /** Put the OS cursor on a point in GUI space, which is window pixels divided by the GUI scale. */
    private static void pointAt(Minecraft minecraft, double guiX, double guiY) {
        Window window = minecraft.getWindow();
        if (window.getGuiScaledWidth() <= 0 || window.getGuiScaledHeight() <= 0) {
            return;
        }
        double px = guiX * window.getScreenWidth() / window.getGuiScaledWidth();
        double py = guiY * window.getScreenHeight() / window.getGuiScaledHeight();
        // GLFW refuses to move the pointer of a window without input focus, and an unattended
        // capture runs unfocused - that is the whole reason pauseOnLostFocus is off - so ask for
        // focus first or the move is dropped without a word.
        GLFW.glfwFocusWindow(window.getWindow());
        GLFW.glfwSetCursorPos(window.getWindow(), px, py);
        minecraft.screen.mouseMoved(guiX, guiY);
    }

    /**
     * The named actions, fed to the same dispatch the real mouse events use.
     *
     * <p>A hold overlay reads a wheel and two buttons and nothing else, so these four words plus
     * the two that work its key are the whole vocabulary needed to walk one through its states.
     *
     * @return true if the entry was an action rather than a point
     */
    private static boolean action(Minecraft minecraft, String name) {
        switch (name) {
            case "scroll-up" -> MagicalClientEvents.Hud.dispatchScroll(1.0D);
            case "scroll-down" -> MagicalClientEvents.Hud.dispatchScroll(-1.0D);
            case "click-left" -> MagicalClientEvents.Hud.dispatchMouseButton(GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_PRESS);
            case "click-right" -> MagicalClientEvents.Hud.dispatchMouseButton(GLFW.GLFW_MOUSE_BUTTON_RIGHT, GLFW.GLFW_PRESS);
            case "click-middle" -> MagicalClientEvents.Hud.dispatchMouseButton(GLFW.GLFW_MOUSE_BUTTON_MIDDLE, GLFW.GLFW_PRESS);
            case "release-left" -> MagicalClientEvents.Hud.dispatchMouseButton(GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_RELEASE);
            case "release-right" -> MagicalClientEvents.Hud.dispatchMouseButton(GLFW.GLFW_MOUSE_BUTTON_RIGHT, GLFW.GLFW_RELEASE);
            case "release-middle" -> MagicalClientEvents.Hud.dispatchMouseButton(GLFW.GLFW_MOUSE_BUTTON_MIDDLE, GLFW.GLFW_RELEASE);
            case "hold", "release" -> {
                // An empty -PautoHold would match every mapping, because every name ends with the
                // empty string: ask for it by name or do nothing.
                KeyMapping mapping = AUTO_HOLD.isEmpty() ? null : heldMapping();
                if (mapping == null) {
                    LOGGER.warn("HUD auto-click: {} needs -PautoHold to name a key mapping", name);
                    return true;
                }
                boolean down = name.equals("hold");
                if (down && !holding) {
                    // The click a real press gives, so the slot casts; the polling only sees isDown.
                    KeyMapping.click(mapping.getKey());
                }
                holding = down;
                mapping.setDown(down);
            }
            default -> {
                return false;
            }
        }
        LOGGER.info("HUD auto-click: {}", name);
        return true;
    }

    private static KeyMapping heldMapping() {
        for (KeyMapping mapping : MagicalKeyMappings.CAST_SLOTS) {
            if (mapping.getName().endsWith(AUTO_HOLD)) {
                return mapping;
            }
        }
        if (MagicalKeyMappings.OPEN_WHEEL.getName().endsWith(AUTO_HOLD)) {
            return MagicalKeyMappings.OPEN_WHEEL;
        }
        // Vanilla's own by their short name (back, jump, sprint), so a capture can walk against a
        // pull; matched whole, because "key.forward".endsWith("ward") is not a request for it.
        for (KeyMapping mapping : Minecraft.getInstance().options.keyMappings) {
            if (mapping.getName().equals("key." + AUTO_HOLD)) {
                return mapping;
            }
        }
        return null;
    }
}
