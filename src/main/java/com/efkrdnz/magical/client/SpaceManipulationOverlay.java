package com.efkrdnz.magical.client;

import com.efkrdnz.magical.client.hud.MagicalClientConfig;
import com.efkrdnz.magical.client.screen.CodexLayout.Rect;
import com.efkrdnz.magical.magic.SpaceRuleCategory;
import com.efkrdnz.magical.magic.SpaceRuleCodec;
import com.efkrdnz.magical.magic.SpaceRuleOperation;
import com.efkrdnz.magical.magic.SpaceTargetGroup;
import com.efkrdnz.magical.network.MagicalNetwork;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/**
 * The Manipulate Space rule selector: three scrolling lists, floating over the world.
 *
 * <p>This used to be three radial wheels. A wheel is a poor fit for what is being chosen here: the
 * three lists are twelve, three-to-six and five entries long, so the segments came out three
 * different sizes on three rings and half the labels sat sideways. Worse, a rule is a
 * <em>sentence</em> - category, operation, target, in that order - and a ring has no reading order
 * at all. Columns do, and the three selected rows sitting on one line <em>are</em> the sentence, so
 * nothing has to restate it.
 *
 * <p>There is no panel, no plate and no frame. Two earlier passes had them - the first with
 * gradients, corner ticks, a preset strip, three hues, rails, scrollbars and a physics formula, the
 * second with all that stripped onto a flat box - and both read as furniture around the three words
 * that actually matter. What is left dims the world and puts text on it. Every string is drawn with
 * vanilla's drop shadow, which is what makes that safe: a shadow is what lets text sit on daylight
 * sand without a box under it.
 *
 * <p>The input contract is unchanged, because other code depends on it: scroll turns the focused
 * column, left and right mouse walk the focus, the number row loads and saves presets
 * ({@code MagicalHotbarGuard}), and releasing the skill key applies the rule. There is no cancel.
 *
 * <p>Focus is said four ways, none of which is a box: the focused column's heading lights up, a
 * mark slides under it from wherever the focus just was, a caret points at its selected row, and
 * that row is the only pure white text on screen.
 *
 * <p>Three things make it feel answered rather than merely obeyed. The chosen word in each column
 * is drawn larger than the rest, as large as its column allows, so the three of them across the
 * middle read as one sentence and each list reads as a reel rather than a table. A scroll glides
 * the column a little past the new row and settles back onto it. And the focus mark travels
 * between headings instead of cutting, so a click has somewhere to have come from.
 *
 * <p>Geometry is all in {@link SpaceManipulationLayout}, where a test can reach it. The radial
 * wheels this replaced live on in {@link RuleWheelPainter}, which the Writ overlay still draws.
 */
public final class SpaceManipulationOverlay {

    /** One colour for the whole thing: the Authority of Space's own light. */
    private static final int ACCENT = 0x88DFFF;

    /** The world is dimmed rather than covered; this is the only fill that is not a glyph. */
    private static final int SCRIM = 0xA6060B14;

    private static final int TEXT_BRIGHT = 0xFFFFFF;
    private static final int TEXT_NEAR = 0xC9D8E6;
    private static final int TEXT_MUTED = 0x8494A6;
    private static final int TEXT_FAINT = 0x55626F;
    /** What a row fades toward as it leaves the middle: the dimmed world behind it. */
    private static final int FADE_INK = 0x2B333D;

    /** How long a column takes to settle after a move; reduced motion cuts straight there. */
    private static final float GLIDE_TICKS = 3.5F;
    private static final float GLIDE_TICKS_REDUCED = 0.0F;

    private static final int PRESET_STATUS_TICKS = 45;

    private static boolean active;
    private static int activeWheel;
    private static int selectedCategory;
    private static int selectedOperation;
    private static int selectedTarget;
    private static Component presetStatus;
    private static int presetStatusUntil;

    /** Signed rows moved on each column's last change, and the tick it happened, for the glide. */
    private static final int[] MOVE_STEPS = new int[SpaceManipulationLayout.COL_COUNT];
    private static final float[] MOVED_AT = new float[SpaceManipulationLayout.COL_COUNT];

    /** Where the focus mark is travelling from, and when it set off. */
    private static int focusFrom;
    private static float focusAt;

    private SpaceManipulationOverlay() {}

    public static void begin() {
        active = true;
        activeWheel = 0;
        selectedCategory = 0;
        selectedOperation = 0;
        selectedTarget = 0;
        Arrays.fill(MOVE_STEPS, 0);
        Arrays.fill(MOVED_AT, 0.0F);
        focusFrom = 0;
        focusAt = 0.0F;
    }

    public static void finish() {
        if (active) {
            SpaceRuleCategory category = SpaceRuleCategory.values()[selectedCategory];
            SpaceRuleOperation operation = operations().get(selectedOperation);
            SpaceTargetGroup target = SpaceTargetGroup.values()[selectedTarget];
            MagicalNetwork.sendSpaceRule(category.ordinal(), operation.ordinal(), target.ordinal());
        }
        active = false;
    }

    public static boolean active() {
        return active;
    }

    /**
     * Saves the current three-column selection into a numbered slot, or loads it back.
     *
     * <p>Bound to the number row while the selector is open: tap to load, sneak-tap to save. Slots
     * are client-side and shared across worlds, because a rule you like is a preference rather
     * than progress.
     *
     * @return true if the key was consumed
     */
    public static boolean handlePresetSlot(int slot, boolean save) {
        if (!active || slot < 0 || slot >= SpaceManipulationPresets.slotCount()) {
            return false;
        }
        if (save) {
            int encoded = encodeCurrentRule();
            SpaceManipulationPresets.set(slot, encoded);
            showPresetStatus(Component.translatable("space.magical.preset_saved", slot + 1, ruleLabel(encoded)));
            return true;
        }
        if (!SpaceManipulationPresets.has(slot)) {
            showPresetStatus(Component.translatable("space.magical.preset_empty", slot + 1));
            return true;
        }
        applyEncodedRule(SpaceManipulationPresets.get(slot));
        showPresetStatus(Component.translatable("space.magical.preset_loaded", slot + 1, ruleLabel(encodeCurrentRule())));
        return true;
    }

    private static int encodeCurrentRule() {
        List<SpaceRuleOperation> available = operations();
        SpaceRuleCategory category = SpaceRuleCategory.values()[selectedCategory];
        SpaceRuleOperation operation = available.get(Mth.clamp(selectedOperation, 0, available.size() - 1));
        SpaceTargetGroup target = SpaceTargetGroup.values()[selectedTarget];
        return SpaceRuleCodec.encode(category, operation, target);
    }

    /**
     * Restores a packed rule into the columns. The operation list depends on the category, so the
     * category is applied first and the operation is looked up inside the resulting list rather
     * than by raw ordinal.
     *
     * <p>A preset arrives whole rather than a row at a time, so nothing glides: the columns are
     * stamped with no movement and land where they are.
     */
    private static void applyEncodedRule(int encoded) {
        selectedCategory = SpaceRuleCodec.category(encoded).ordinal();
        int index = operations().indexOf(SpaceRuleCodec.operation(encoded));
        selectedOperation = Math.max(0, index);
        selectedTarget = SpaceRuleCodec.target(encoded).ordinal();
        Arrays.fill(MOVE_STEPS, 0);
    }

    private static Component ruleLabel(int encoded) {
        return Component.translatable(SpaceRuleCodec.category(encoded).translationKey())
                .append(" / ")
                .append(Component.translatable(SpaceRuleCodec.operation(encoded).translationKey()))
                .append(" / ")
                .append(Component.translatable(SpaceRuleCodec.target(encoded).translationKey()));
    }

    private static void showPresetStatus(Component message) {
        presetStatus = message;
        Minecraft minecraft = Minecraft.getInstance();
        presetStatusUntil = minecraft.player == null ? 0 : minecraft.player.tickCount + PRESET_STATUS_TICKS;
    }

    // ---- input ----------------------------------------------------------------------------------

    public static boolean handleScroll(double scrollDeltaY) {
        if (!active || scrollDeltaY == 0.0D) {
            return false;
        }
        int direction = scrollDeltaY > 0.0D ? -1 : 1;
        if (activeWheel == SpaceManipulationLayout.COL_RULE) {
            selectedCategory = Math.floorMod(selectedCategory + direction, SpaceRuleCategory.values().length);
            // The operation list belongs to the category, so it cannot survive the category
            // changing: it jumps to the head of the new list rather than gliding to it.
            selectedOperation = 0;
            MOVE_STEPS[SpaceManipulationLayout.COL_OPERATION] = 0;
        } else if (activeWheel == SpaceManipulationLayout.COL_OPERATION) {
            selectedOperation = Math.floorMod(selectedOperation + direction, operations().size());
        } else {
            selectedTarget = Math.floorMod(selectedTarget + direction, SpaceTargetGroup.values().length);
        }
        stampMove(activeWheel, direction);
        return true;
    }

    public static boolean handleMouseButton(int button, int action) {
        if (!active || action != GLFW.GLFW_PRESS) {
            return false;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            stampFocus(Math.floorMod(activeWheel - 1, SpaceManipulationLayout.COL_COUNT));
            return true;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            stampFocus(Math.floorMod(activeWheel + 1, SpaceManipulationLayout.COL_COUNT));
            return true;
        }
        return false;
    }

    /**
     * Moves the focus and remembers where it came from, so the mark can travel rather than jump.
     *
     * <p>Wrapping from the last column to the first is a real journey across the whole block, not a
     * teleport: the mark slides back the long way, which is what actually happened.
     */
    private static void stampFocus(int column) {
        focusFrom = activeWheel;
        focusAt = now();
        activeWheel = column;
    }

    private static void stampMove(int column, int steps) {
        MOVE_STEPS[column] = steps;
        MOVED_AT[column] = now();
    }

    /** The clock every hold overlay uses: whole ticks plus the fraction of the one being drawn. */
    private static float now() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return 0.0F;
        }
        return minecraft.player.tickCount + minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
    }

    // ---- painting -------------------------------------------------------------------------------

    public static void render(GuiGraphics guiGraphics, Minecraft minecraft) {
        if (!active) {
            return;
        }
        int guiWidth = guiGraphics.guiWidth();
        int guiHeight = guiGraphics.guiHeight();
        guiGraphics.fill(0, 0, guiWidth, guiHeight, SCRIM);

        Rect block = SpaceManipulationLayout.panel(guiWidth, guiHeight);
        int left = block.x();
        int top = block.y();

        Font font = minecraft.font;
        float age = now();

        drawColumn(guiGraphics, font, left, top, guiWidth, guiHeight, SpaceManipulationLayout.COL_RULE,
                categoryLabels(), selectedCategory, Component.translatable("space.magical.wheel.category"), age);
        drawColumn(guiGraphics, font, left, top, guiWidth, guiHeight, SpaceManipulationLayout.COL_OPERATION,
                operationLabels(), selectedOperation, Component.translatable("space.magical.wheel.operation"), age);
        drawColumn(guiGraphics, font, left, top, guiWidth, guiHeight, SpaceManipulationLayout.COL_TARGET,
                targetLabels(), selectedTarget, Component.translatable("space.magical.wheel.target"), age);

        drawFocusMark(guiGraphics, font, left, top, guiWidth, age);

        Rect hint = SpaceManipulationLayout.hint(guiWidth, guiHeight);
        boolean fresh = presetStatus != null && minecraft.player != null && minecraft.player.tickCount <= presetStatusUntil;
        guiGraphics.drawCenteredString(font, fresh ? presetStatus : Component.translatable("space.magical.column_hint"),
                left + SpaceManipulationLayout.panelWidth(guiWidth) / 2, top + hint.y(),
                fresh ? TEXT_NEAR : TEXT_FAINT);
    }

    /**
     * The mark under the focused heading, part way along its journey from the last one.
     *
     * <p>It is drawn once for all three columns rather than per column, because it belongs to the
     * focus rather than to any one heading - between two columns it is over the gap, which is not a
     * place any column could have drawn it.
     */
    private static void drawFocusMark(GuiGraphics guiGraphics, Font font, int left, int top, int guiWidth, float age) {
        float travel = SpaceManipulationLayout.easeOut(
                (age - focusAt) / SpaceManipulationLayout.FOCUS_SLIDE_TICKS);
        Rect from = SpaceManipulationLayout.headingRule(guiWidth, focusFrom, markWidth(font, focusFrom));
        Rect to = SpaceManipulationLayout.headingRule(guiWidth, activeWheel, markWidth(font, activeWheel));
        int x = Math.round(Mth.lerp(travel, from.x(), to.x()));
        int width = Math.round(Mth.lerp(travel, from.w(), to.w()));
        int y = top + SpaceManipulationLayout.HEAD_RULE_Y;
        guiGraphics.fill(left + x, y, left + x + width, y + SpaceManipulationLayout.HEAD_RULE_H, 0xFF000000 | ACCENT);
    }

    /** The mark is as wide as the heading it sits under, so it reads as belonging to that word. */
    private static int markWidth(Font font, int column) {
        return font.width(headingKey(column).getString().toUpperCase(Locale.ROOT)) + 4;
    }

    private static Component headingKey(int column) {
        return switch (column) {
            case SpaceManipulationLayout.COL_RULE -> Component.translatable("space.magical.wheel.category");
            case SpaceManipulationLayout.COL_OPERATION -> Component.translatable("space.magical.wheel.operation");
            default -> Component.translatable("space.magical.wheel.target");
        };
    }

    /**
     * One column: a heading and a window of rows, every label centred on the column.
     *
     * <p>The rows are drawn inside a scissor so a glide can slide them without smearing over the
     * heading or the hint, and one extra row is drawn above and below the window so a move has
     * something to slide in from.
     */
    private static void drawColumn(GuiGraphics guiGraphics, Font font, int left, int top, int guiWidth, int guiHeight,
            int column, List<Component> labels, int selected, Component heading, float age) {
        boolean focused = column == activeWheel;
        int size = labels.size();
        int rows = SpaceManipulationLayout.rows(guiHeight);
        int columnWidth = SpaceManipulationLayout.columnWidth(guiWidth);
        int centreX = left + SpaceManipulationLayout.columnX(guiWidth, column) + columnWidth / 2;

        Rect head = SpaceManipulationLayout.heading(guiWidth, column);
        guiGraphics.drawCenteredString(font, heading.getString().toUpperCase(Locale.ROOT),
                centreX, top + head.y(), focused ? ACCENT : TEXT_FAINT);

        float glide = MagicalClientConfig.current().reducedMotion() ? GLIDE_TICKS_REDUCED : GLIDE_TICKS;
        float slide = SpaceManipulationLayout.slideOffset(MOVE_STEPS[column], age - MOVED_AT[column], glide);
        Rect index = SpaceManipulationLayout.selection(guiWidth, guiHeight, column);
        float indexCentre = top + index.y() + index.h() / 2.0F;
        float halfSpan = rows * SpaceManipulationLayout.ROW_STRIDE / 2.0F;
        int textWidth = SpaceManipulationLayout.textWidth(guiWidth);

        // Clipped to the window rather than to the whole strip: a list that exactly fills its
        // window has the glide's spare row land just outside it, which is the only place it can go
        // without showing a second copy of an entry already on screen.
        Rect window = SpaceManipulationLayout.window(guiWidth, guiHeight, column, size);
        int visible = SpaceManipulationLayout.visibleRows(size, rows);
        int windowTop = SpaceManipulationLayout.windowTop(guiHeight, visible);
        int indexRow = SpaceManipulationLayout.indexRow(guiHeight);
        guiGraphics.enableScissor(left + window.x() - SpaceManipulationLayout.PAD, top + window.y(),
                left + window.right() + SpaceManipulationLayout.PAD, top + window.bottom());
        for (int visibleRow = windowTop - 1; visibleRow <= windowTop + visible; visibleRow++) {
            int entry = SpaceManipulationLayout.entryAt(size, selected, indexRow, visibleRow);
            if (entry < 0) {
                continue;
            }
            Rect row = SpaceManipulationLayout.row(guiWidth, guiHeight, column, visibleRow);
            int rowY = Math.round(top + row.y() + slide);
            float falloff = SpaceManipulationLayout.rowFalloff(rowY + row.h() / 2.0F, indexCentre, halfSpan);
            boolean lit = entry == selected;

            // Fades in RGB rather than in alpha: a low alpha over bright daylight terrain reads as
            // the terrain showing through, not as dimmed text.
            int ink;
            if (lit) {
                ink = focused ? TEXT_BRIGHT : TEXT_NEAR;
            } else {
                float strength = (0.28F + 0.72F * falloff) * (focused ? 1.0F : 0.55F);
                ink = mix(FADE_INK, TEXT_MUTED, strength);
            }
            String label = font.plainSubstrByWidth(labels.get(entry).getString(), textWidth);
            int labelWidth = font.width(label);

            if (lit) {
                // The chosen word is the only thing on screen drawn at another size. It grows as
                // far as its own column allows and no further, so the longest operation label in
                // the game still cannot reach the column beside it.
                float scale = SpaceManipulationLayout.selectedScale(labelWidth, columnWidth);
                guiGraphics.pose().pushPose();
                guiGraphics.pose().translate(centreX, rowY + SpaceManipulationLayout.ROW_H / 2.0F, 0.0F);
                guiGraphics.pose().scale(scale, scale, 1.0F);
                guiGraphics.drawString(font, label, -labelWidth / 2, -4, ink, true);
                guiGraphics.pose().popPose();
                if (focused) {
                    // The caret rides the selected row rather than the index line, so through a
                    // glide it travels with the word instead of hanging where the word used to be.
                    int caretX = Math.round(centreX - labelWidth * scale / 2.0F
                            - SpaceManipulationLayout.CARET_GAP - SpaceManipulationLayout.CARET_W);
                    int caretY = rowY + (SpaceManipulationLayout.ROW_H - SpaceManipulationLayout.CARET_H) / 2;
                    guiGraphics.fill(caretX, caretY, caretX + SpaceManipulationLayout.CARET_W,
                            caretY + SpaceManipulationLayout.CARET_H, 0xFF000000 | ACCENT);
                }
            } else {
                guiGraphics.drawCenteredString(font, label, centreX, rowY + 3, ink);
            }
        }
        guiGraphics.disableScissor();
    }

    // ---- content --------------------------------------------------------------------------------

    private static List<SpaceRuleOperation> operations() {
        return SpaceRuleOperation.forCategory(SpaceRuleCategory.values()[selectedCategory]);
    }

    private static List<Component> categoryLabels() {
        return Arrays.stream(SpaceRuleCategory.values()).<Component>map(category -> Component.translatable(category.translationKey())).toList();
    }

    private static List<Component> operationLabels() {
        return operations().stream().<Component>map(operation -> Component.translatable(operation.translationKey())).toList();
    }

    private static List<Component> targetLabels() {
        return Arrays.stream(SpaceTargetGroup.values()).<Component>map(target -> Component.translatable(target.translationKey())).toList();
    }

    /** Mixes {@code to} into {@code from} by {@code amount}, both 24-bit RGB. */
    private static int mix(int from, int to, float amount) {
        float t = Mth.clamp(amount, 0.0F, 1.0F);
        int out = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int a = (from >> shift) & 0xFF;
            int b = (to >> shift) & 0xFF;
            out |= Math.round(a + (b - a) * t) << shift;
        }
        return out;
    }
}
