package com.efkrdnz.magical.client.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand.Phase;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;

/**
 * The Telekinesis wheel, up while its button is down: the Holds of a hand that holds something, the
 * stances of empty ones ({@link WheelPage}). The mouse points at one (and the view stands still, so what
 * is held does too), the scroll steps through them, and letting go takes it. The world is dimmed under
 * it, since there is no plate. Gold is what will be taken; grey cannot do anything now.
 */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class KinesisHoldWheel {
    private static final int SCRIM = 0x8C0B0714;
    private static final int GOLD = 0xFFFFD36B;
    private static final int INK = 0xFFF2EDFF;
    private static final int MUTED = 0xFFA79FC0;
    private static final int POINTER = 0xFFE9E2FF;
    private static final int DIM_ICON = 0x78FFFFFF;
    private static final int MARGIN = 8;
    /** What vanilla's own sensitivity curve turns into no turn at all. */
    private static final double NO_TURN = -1.0D / 3.0D;

    private static boolean open;
    private static boolean overStances;
    private static int selected;
    private static double startX;
    private static double startY;

    private KinesisHoldWheel() {}

    public static boolean active() {
        return open;
    }

    /** The wheel of what the hand is now; null with no hand up. */
    private static WheelPage page() {
        ClientKinesisHands.Shown hand = ClientKinesisHands.own();
        if (hand == null) {
            return null;
        }
        int rung = hand.payload.rung();
        return hand.phase() == Phase.AIR ? StancePage.of(rung) : HoldPage.of(rung);
    }

    static void open() {
        WheelPage page = page();
        // A wheel nobody can see must not hold the view.
        if (page == null || page.size() == 0 || Minecraft.getInstance().options.hideGui) {
            return;
        }
        open = true;
        overStances = page instanceof StancePage;
        selected = page.current();
        centreMouse(Minecraft.getInstance());
    }

    static void step(int by) {
        WheelPage page = page();
        if (page != null && page.size() > 0) {
            selected = Math.floorMod(selected + by, page.size());
            centreMouse(Minecraft.getInstance());
        }
    }

    /** Let go: take what is selected. */
    static void commit() {
        if (open && sameKind(page())) {
            choose(selected);
        }
        open = false;
    }

    /** A wheel that has become the other one under its choice is not taken from. */
    private static boolean sameKind(WheelPage page) {
        return page != null && page instanceof StancePage == overStances;
    }

    static void cancel() {
        open = false;
    }

    private static void choose(int i) {
        WheelPage page = page();
        if (page != null && i >= 0 && i < page.size()) {
            page.choose(i);
        }
    }

    /** A number key: the {@code i}th of the wheel. */
    static void chooseAt(int i) {
        WheelPage page = page();
        if (page != null && i < page.size()) {
            page.choose(i);
            selected = i;
        }
    }

    private static void centreMouse(Minecraft minecraft) {
        startX = minecraft.mouseHandler.xpos();
        startY = minecraft.mouseHandler.ypos();
    }

    @SubscribeEvent
    public static void onTurn(CalculatePlayerTurnEvent event) {
        if (active()) {
            event.setMouseSensitivity(NO_TURN);
            event.setCinematicCameraEnabled(false);
        }
    }

    public static void render(GuiGraphics graphics, Minecraft minecraft) {
        if (!active()) {
            return;
        }
        WheelPage page = KinesisGestureInput.holding() ? page() : null;
        if (page == null || page.size() == 0 || !sameKind(page)) {
            cancel();
            return;
        }
        selected = Math.min(selected, page.size() - 1);
        HoldWheelLayout layout = HoldWheelLayout.of(graphics.guiWidth(), graphics.guiHeight());
        int[] pointer = point(minecraft, layout, page.size());
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), SCRIM);
        for (int i = 0; i < page.size(); i++) {
            icon(graphics, minecraft.font, layout.spot(i, page.size()), page, i);
        }
        graphics.fill(pointer[0] - 1, pointer[1] - 1, pointer[0] + 2, pointer[1] + 2, POINTER);
        words(graphics, minecraft.font, layout, page);
    }

    /** Moves the selection to what the mouse points at, and answers where the pointer is drawn. */
    private static int[] point(Minecraft minecraft, HoldWheelLayout layout, int size) {
        double scale = minecraft.getWindow().getGuiScale();
        double dx = (minecraft.mouseHandler.xpos() - startX) / scale;
        double dy = (minecraft.mouseHandler.ypos() - startY) / scale;
        double out = Math.hypot(dx, dy);
        if (out > layout.radius()) {
            // The mouse is kept on the ring, so a step back points somewhere else at once.
            double over = 1.0D - layout.radius() / out;
            startX += dx * over * scale;
            startY += dy * over * scale;
            dx -= dx * over;
            dy -= dy * over;
        }
        int pointed = HoldWheelLayout.pointed(dx, dy, size);
        if (pointed >= 0) {
            selected = pointed;
        }
        return new int[] {layout.centreX() + (int) Math.round(dx), layout.centreY() + (int) Math.round(dy)};
    }

    private static void icon(GuiGraphics graphics, Font font, int[] at, WheelPage page, int i) {
        boolean chosen = i == selected;
        boolean works = page.works(i);
        int size = chosen ? HoldWheelLayout.SELECTED : HoldWheelLayout.ICON;
        int color = works ? chosen ? GOLD : 0xFFFFFFFF : DIM_ICON;
        graphics.blitSprite(RenderType::guiTextured, page.icon(i), at[0] - size / 2, at[1] - size / 2, size, size, color);
        if (!chosen) {
            Component name = page.name(i);
            graphics.drawString(font, name, at[0] - font.width(name) / 2, at[1] + size / 2 + 2, works ? INK : MUTED, true);
        }
    }

    private static void words(GuiGraphics graphics, Font font, HoldWheelLayout layout, WheelPage page) {
        int y = layout.textTop();
        line(graphics, font, layout, page.name(selected), y, GOLD);
        List<WheelPage.Line> lines = page.lines(selected);
        for (int i = 0; i < lines.size(); i++) {
            line(graphics, font, layout, lines.get(i).text(), y + HoldWheelLayout.LINE * (i + 1), lines.get(i).usable() ? INK : MUTED);
        }
    }

    private static void line(GuiGraphics graphics, Font font, HoldWheelLayout layout, Component text, int y, int color) {
        String cut = font.plainSubstrByWidth(text.getString(), layout.centreX() * 2 - MARGIN * 2);
        graphics.drawString(font, cut, layout.centreX() - font.width(cut) / 2, y, color, true);
    }
}
