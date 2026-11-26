package com.efkrdnz.magical.client.screen;

import com.efkrdnz.magical.item.EffectSpawnKind;
import com.efkrdnz.magical.item.EffectSpawnerItem;
import com.efkrdnz.magical.network.OpenEffectSpawnerPayload;
import com.efkrdnz.magical.network.PlaceEffectPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * The effect spawner's screen, plain vanilla in the manner of the command block's: a title, one
 * labelled number box per NBT property with its range beside the label, and Place / Cancel. A value
 * out of range turns red and holds Place back; Enter places. The server clamps again regardless.
 */
public final class EffectSpawnerScreen extends Screen {
    private static final int FIELD_W = 150;
    private static final int ROW = 38;
    private static final int LABEL = 0xA0A0A0;
    private static final int VALID = 0xE0E0E0;
    private static final int INVALID = 0xFF5555;

    private final EffectSpawnKind kind;
    private final BlockPos pos;
    /** The last valid value of each box, so a resize (which runs init again) keeps what was typed. */
    private final float[] values;
    private final List<EditBox> boxes = new ArrayList<>();
    private Button place;
    private int top;

    private EffectSpawnerScreen(EffectSpawnKind kind, BlockPos pos, float[] values) {
        super(Component.translatable("screen.magical.effect_spawner.title", Component.translatable("entity.magical." + kind.path())));
        this.kind = kind;
        this.pos = pos;
        this.values = values;
    }

    public static void open(OpenEffectSpawnerPayload payload) {
        EffectSpawnKind kind = EffectSpawnKind.byOrdinal(payload.kind());
        if (kind != null) {
            Minecraft.getInstance().setScreen(new EffectSpawnerScreen(kind, payload.pos(), kind.sanitize(payload.values())));
        }
    }

    @Override
    protected void init() {
        boxes.clear();
        int count = kind.fields().size();
        top = height / 2 - (count * ROW + 40) / 2;
        int x = width / 2 - FIELD_W / 2;
        for (int i = 0; i < count; i++) {
            EffectSpawnKind.Field field = kind.fields().get(i);
            EditBox box = new EditBox(font, x, top + 30 + i * ROW, FIELD_W, 20, Component.translatable(field.langKey()));
            box.setMaxLength(12);
            box.setFilter(text -> text.matches("[0-9.]*"));
            box.setValue(EffectSpawnerItem.format(values[i]));
            box.setResponder(text -> refresh());
            boxes.add(addRenderableWidget(box));
        }
        int buttons = top + 30 + count * ROW + 4;
        place = addRenderableWidget(Button.builder(Component.translatable("screen.magical.effect_spawner.place"), button -> submit())
                .bounds(width / 2 - 102, buttons, 100, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose())
                .bounds(width / 2 + 2, buttons, 100, 20).build());
        setInitialFocus(boxes.get(0));
        refresh();
    }

    /** The box's number, or NaN while it is empty, unparseable or out of range. */
    private float parsed(int i) {
        EffectSpawnKind.Field field = kind.fields().get(i);
        try {
            float value = Float.parseFloat(boxes.get(i).getValue());
            return value >= field.min() && value <= field.max() ? value : Float.NaN;
        } catch (NumberFormatException notANumber) {
            return Float.NaN;
        }
    }

    private void refresh() {
        boolean ready = true;
        for (int i = 0; i < boxes.size(); i++) {
            float value = parsed(i);
            boolean valid = !Float.isNaN(value);
            if (valid) {
                values[i] = value;
            }
            boxes.get(i).setTextColor(valid ? VALID : INVALID);
            ready &= valid;
        }
        if (place != null) {
            place.active = ready;
        }
    }

    private void submit() {
        if (place == null || !place.active) {
            return;
        }
        PacketDistributor.sendToServer(new PlaceEffectPayload(kind.ordinal(), pos, values.clone()));
        onClose();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            submit();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, top, 0xFFFFFF);
        graphics.drawCenteredString(font, Component.translatable("screen.magical.effect_spawner.at", pos.getX(), pos.getY(), pos.getZ()),
                width / 2, top + 12, LABEL);
        int x = width / 2 - FIELD_W / 2;
        for (int i = 0; i < boxes.size(); i++) {
            EffectSpawnKind.Field field = kind.fields().get(i);
            Component label = Component.translatable(field.langKey())
                    .append(" (" + EffectSpawnerItem.format(field.min()) + " - " + EffectSpawnerItem.format(field.max()) + ")");
            graphics.drawString(font, label, x, boxes.get(i).getY() - 10, LABEL);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
