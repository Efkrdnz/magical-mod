package com.efkrdnz.magical.client.screen;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.ClientMagicState;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.SpaceWalkerService;
import com.efkrdnz.magical.magic.SpaceWaypoint;
import com.efkrdnz.magical.magic.menu.SpaceWalkerMenu;
import com.efkrdnz.magical.network.MagicalNetwork;
import com.efkrdnz.magical.network.SpaceWalkerActionPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import org.lwjgl.glfw.GLFW;

/**
 * Space Walker's fold screen, drawn as a star chart: a tab per dimension the server lets a fold
 * reach (sealed ones shown locked), a coordinate fold on the left and the saved folds on the right,
 * over a slowly drifting field of stars. The frame, buttons and icons are GUI sprites drawn by
 * {@code scripts/space-walker-gui.py}; the server decides everything, the screen only asks.
 */
public final class SpaceWalkerScreen extends AbstractContainerScreen<SpaceWalkerMenu> implements com.efkrdnz.magical.client.hud.HudDebug.Captured {
    private static final int WIDTH = 400;
    private static final int HEIGHT = 226;
    private static final int VISIBLE_CARDS = 4;
    private static final int CARD_HEIGHT = 24;
    private static final int CARD_STRIDE = 27;
    private static final int STAR_COUNT = 64;

    private static final int CYAN = 0xFF88DFFF;
    private static final int TEXT = 0xFFEAF9FF;
    private static final int DIM = 0xFF8CA9B8;
    private static final int FAINT = 0xFF5F7A8C;
    private static final int BAD = 0xFFFF7A7A;

    private static final ResourceLocation PANEL = sprite("panel");
    private static final ResourceLocation INSET = sprite("inset");
    private static final ResourceLocation BUTTON = sprite("button");
    private static final ResourceLocation BUTTON_HOVER = sprite("button_hover");
    private static final ResourceLocation BUTTON_DISABLED = sprite("button_disabled");
    private static final ResourceLocation BUTTON_DANGER = sprite("button_danger");
    private static final ResourceLocation TAB = sprite("tab");
    private static final ResourceLocation TAB_SELECTED = sprite("tab_selected");
    private static final ResourceLocation TAB_LOCKED = sprite("tab_locked");
    private static final ResourceLocation CARD = sprite("card");
    private static final ResourceLocation CARD_HOVER = sprite("card_hover");
    private static final ResourceLocation ICON_FOLD = sprite("icon_fold");
    private static final ResourceLocation ICON_PORTAL = sprite("icon_portal");
    private static final ResourceLocation ICON_DELETE = sprite("icon_delete");
    private static final ResourceLocation ICON_HERE = sprite("icon_here");
    private static final ResourceLocation ICON_LOCK = sprite("icon_lock");
    private static final ResourceLocation ICON_PLUS = sprite("icon_plus");
    private static final ResourceLocation ICON_MINUS = sprite("icon_minus");

    // layout, relative to the panel's corner
    private static final Rect LEFT = new Rect(10, 42, 184, 174);
    private static final Rect RIGHT = new Rect(202, 42, 188, 174);
    private static final Rect TABS = new Rect(10, 22, 380, 14);
    private static final Rect TAB_BACK = new Rect(10, 22, 12, 14);
    private static final Rect TAB_NEXT = new Rect(378, 22, 12, 14);
    private static final Rect HERE = new Rect(146, 60, 40, 16);
    private static final Rect FOLD = new Rect(18, 156, 80, 20);
    private static final Rect PORTAL = new Rect(106, 156, 80, 20);
    private static final Rect NAME = new Rect(208, 182, 108, 16);
    private static final Rect SAVE = new Rect(320, 180, 62, 20);
    private static final Rect TRACK = new Rect(378, 62, 4, VISIBLE_CARDS * CARD_STRIDE - (CARD_STRIDE - CARD_HEIGHT));

    private final EditBox[] coords = new EditBox[3];
    private EditBox nameBox;
    private int selected;
    private int tabScroll;
    private int scroll;
    private int armedDelete = -1;
    private Component tooltip;

    public SpaceWalkerScreen(SpaceWalkerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = WIDTH;
        imageHeight = HEIGHT;
    }

    private static ResourceLocation sprite(String name) {
        return ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "space_walker/" + name);
    }

    @Override
    protected void init() {
        super.init();
        // a resize rebuilds the widgets: keep what was typed
        String[] previous = new String[3];
        for (int i = 0; i < 3; i++) {
            previous[i] = coords[i] == null ? null : coords[i].getValue();
        }
        String previousName = nameBox == null ? "Waypoint" : nameBox.getValue();
        int[] here = playerBlock();
        String[] labels = {"screen.magical.space_walker_x", "screen.magical.space_walker_y", "screen.magical.space_walker_z"};
        for (int i = 0; i < 3; i++) {
            EditBox box = new EditBox(font, leftPos + 58, topPos + rowY(i) + 4, 60, 10, Component.translatable(labels[i]));
            box.setBordered(false);
            box.setMaxLength(9);
            box.setFilter(value -> value.matches("-?\\d*"));
            box.setValue(previous[i] != null ? previous[i] : Integer.toString(here[i]));
            box.setTextColor(TEXT);
            box.setResponder(value -> box.setTextColor(parse(value) == null ? BAD : TEXT));
            coords[i] = box;
            addRenderableWidget(box);
        }
        nameBox = new EditBox(font, leftPos + NAME.x + 4, topPos + NAME.y + 4, NAME.w - 8, 10, Component.translatable("screen.magical.space_walker_name"));
        nameBox.setBordered(false);
        nameBox.setMaxLength(SpaceWaypoint.MAX_NAME_LENGTH);
        nameBox.setValue(previousName);
        nameBox.setTextColor(TEXT);
        addRenderableWidget(nameBox);
        if (previous[0] == null) {
            selected = Math.max(0, open().indexOf(currentDimension()));
        }
    }

    private static int rowY(int row) {
        return 60 + row * 22;
    }

    // ---- drawing ----

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        tooltip = null;
        int mx = mouseX - leftPos;
        int my = mouseY - topPos;
        g.pose().pushPose();
        g.pose().translate(leftPos, topPos, 0.0F);
        sprite(g, PANEL, new Rect(0, 0, WIDTH, HEIGHT));
        drawStars(g, partialTick);
        g.drawString(font, title, 12, 9, CYAN, false);
        Component subtitle = Component.translatable("screen.magical.space_walker_subtitle");
        g.drawString(font, subtitle, WIDTH - 12 - font.width(subtitle), 9, FAINT, false);
        drawTabs(g, mx, my);
        sprite(g, INSET, LEFT);
        sprite(g, INSET, RIGHT);
        drawCoordinateFold(g, mx, my);
        drawWaypoints(g, mx, my);
        g.pose().popPose();
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        // the title is drawn with the frame; there is no inventory to label
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        if (tooltip != null) {
            g.renderTooltip(font, tooltip, mouseX, mouseY);
        }
    }

    /** A field of stars that drifts east and twinkles, the same field every time the screen opens. */
    private void drawStars(GuiGraphics g, float partialTick) {
        float time = (minecraft != null && minecraft.level != null ? minecraft.level.getGameTime() : 0L) + partialTick;
        int spanX = WIDTH - 8;
        int spanY = HEIGHT - 8;
        for (int i = 0; i < STAR_COUNT; i++) {
            int hash = Mth.murmurHash3Mixer(i * 0x9E3779B9 + 17);
            int bx = Math.floorMod(hash, spanX);
            int by = Math.floorMod(hash >> 9, spanY);
            float speed = 0.02F + Math.floorMod(hash >> 17, 10) * 0.006F;
            int x = 4 + Math.floorMod((int) (bx + time * speed), spanX);
            float twinkle = 0.5F + 0.5F * Mth.sin(time * 0.08F + i * 1.7F);
            boolean bright = Math.floorMod(hash >> 23, 7) == 0;
            int alpha = (int) ((bright ? 90 : 40) + (bright ? 140 : 90) * twinkle);
            int colour = (alpha << 24) | (bright ? 0xDDF6FF : 0x9FC8E0);
            int size = bright ? 2 : 1;
            g.fill(x, 4 + by, x + size, 4 + by + size, colour);
        }
    }

    private void drawTabs(GuiGraphics g, int mx, int my) {
        List<TabSlot> slots = tabSlots();
        if (tabScroll > 0) {
            arrow(g, TAB_BACK, "<", mx, my);
        }
        if (hasMoreTabs(slots)) {
            arrow(g, TAB_NEXT, ">", mx, my);
        }
        List<String> all = allDimensions();
        for (TabSlot slot : slots) {
            Rect rect = new Rect(slot.x, TABS.y, slot.w, TABS.h);
            String id = all.get(slot.index);
            boolean chosen = !slot.sealed && slot.index == selected;
            sprite(g, slot.sealed ? TAB_LOCKED : chosen ? TAB_SELECTED : TAB, rect);
            int textX = rect.x + 6;
            if (slot.sealed) {
                g.blitSprite(RenderType::guiTextured, ICON_LOCK, rect.x + 3, rect.y + 1, 12, 12);
                textX += 12;
            }
            int colour = slot.sealed ? FAINT : chosen ? TEXT : rect.contains(mx, my) ? CYAN : DIM;
            g.drawString(font, prettyDimension(id), textX, rect.y + 3, colour, false);
            if (rect.contains(mx, my)) {
                tooltip = slot.sealed
                        ? Component.translatable("screen.magical.space_walker_sealed_tip")
                        : Component.literal(id);
            }
        }
    }

    private void drawCoordinateFold(GuiGraphics g, int mx, int my) {
        g.drawString(font, Component.translatable("screen.magical.space_walker_direct"), LEFT.x + 8, LEFT.y + 6, CYAN, false);
        String[] axes = {"X", "Y", "Z"};
        for (int i = 0; i < 3; i++) {
            int y = rowY(i);
            g.drawString(font, axes[i], 20, y + 4, DIM, false);
            iconButton(g, new Rect(36, y, 16, 16), ICON_MINUS, true, false, mx, my, "screen.magical.space_walker_step_tip");
            sprite(g, INSET, new Rect(54, y, 68, 16));
            iconButton(g, new Rect(124, y, 16, 16), ICON_PLUS, true, false, mx, my, "screen.magical.space_walker_step_tip");
        }
        boolean hereHover = HERE.contains(mx, my);
        sprite(g, hereHover ? BUTTON_HOVER : BUTTON, HERE);
        g.blitSprite(RenderType::guiTextured, ICON_HERE, HERE.x + 2, HERE.y + 2, 12, 12);
        g.drawString(font, Component.translatable("screen.magical.space_walker_here"), HERE.x + 15, HERE.y + 4, TEXT, false);
        if (hereHover) {
            tooltip = Component.translatable("screen.magical.space_walker_here_tip");
        }

        int[] target = parsedCoordinates();
        Component readout;
        int readoutColour = DIM;
        if (target == null) {
            readout = Component.translatable("screen.magical.space_walker_bad_coords");
            readoutColour = BAD;
        } else if (selectedDimension().equals(currentDimension()) && minecraft != null && minecraft.player != null) {
            double distance = Math.sqrt(minecraft.player.distanceToSqr(target[0] + 0.5D, target[1], target[2] + 0.5D));
            readout = Component.translatable("screen.magical.space_walker_distance", Math.round(distance));
        } else {
            readout = Component.translatable("screen.magical.space_walker_across", prettyDimension(selectedDimension()));
        }
        g.drawString(font, readout, 18, 128, readoutColour, false);
        g.drawString(font, Component.translatable("screen.magical.space_walker_cost",
                SpaceWalkerService.BASE_MANA, SpaceWalkerService.BASE_MANA + SpaceWalkerService.PORTAL_EXTRA_MANA,
                String.format(Locale.ROOT, "%.1f", SpaceWalkerService.BASE_COOLDOWN / 20.0F)), 18, 140, FAINT, false);
        boolean valid = target != null && !open().isEmpty();
        textButton(g, FOLD, ICON_FOLD, Component.translatable("screen.magical.space_walker_fold"), valid, mx, my);
        textButton(g, PORTAL, ICON_PORTAL, Component.translatable("screen.magical.space_walker_portal"), valid, mx, my);
        g.drawWordWrap(font, Component.translatable("screen.magical.space_walker_hint"), 18, 184, LEFT.w - 16, FAINT);
    }

    private void drawWaypoints(GuiGraphics g, int mx, int my) {
        List<SpaceWaypoint> waypoints = ClientMagicState.get().spaceWaypoints();
        g.drawString(font, Component.translatable("screen.magical.space_walker_waypoints"), RIGHT.x + 8, RIGHT.y + 6, CYAN, false);
        String count = waypoints.size() + "/" + PlayerMagicState.MAX_SPACE_WAYPOINTS;
        g.drawString(font, count, RIGHT.x + RIGHT.w - 8 - font.width(count), RIGHT.y + 6, FAINT, false);
        scroll = Mth.clamp(scroll, 0, Math.max(0, waypoints.size() - VISIBLE_CARDS));
        if (waypoints.isEmpty()) {
            g.drawWordWrap(font, Component.translatable("screen.magical.space_walker_no_waypoints"), RIGHT.x + 8, 70, RIGHT.w - 16, FAINT);
        }
        for (int row = 0; row < VISIBLE_CARDS; row++) {
            int index = scroll + row;
            if (index >= waypoints.size()) {
                break;
            }
            SpaceWaypoint waypoint = waypoints.get(index);
            Rect card = cardRect(row);
            boolean sealed = menu.sealedDimensions().contains(waypoint.dimension());
            sprite(g, card.contains(mx, my) ? CARD_HOVER : CARD, card);
            g.fill(card.x + 1, card.y + 1, card.x + 4, card.y + card.h - 1, 0xFF000000 | dimensionColour(waypoint.dimension()));
            g.drawString(font, font.plainSubstrByWidth(waypoint.name(), card.w - 72), card.x + 8, card.y + 4, TEXT, false);
            // the stripe says which dimension; the line has room for all three numbers only on its own
            String where = waypoint.x() + ", " + waypoint.y() + ", " + waypoint.z();
            g.drawString(font, font.plainSubstrByWidth(where, card.w - 70), card.x + 8, card.y + 14, sealed ? FAINT : DIM, false);
            if (card.contains(mx, my)) {
                tooltip = Component.translatable("screen.magical.space_walker_card_tip", prettyDimension(waypoint.dimension()));
            }
            iconButton(g, cardButton(card, 0), sealed ? ICON_LOCK : ICON_FOLD, !sealed, false, mx, my,
                    sealed ? "screen.magical.space_walker_sealed_tip" : "screen.magical.space_walker_fold_tip");
            iconButton(g, cardButton(card, 1), sealed ? ICON_LOCK : ICON_PORTAL, !sealed, false, mx, my,
                    sealed ? "screen.magical.space_walker_sealed_tip" : "screen.magical.space_walker_portal_tip");
            boolean armed = armedDelete == index;
            iconButton(g, cardButton(card, 2), ICON_DELETE, true, armed, mx, my,
                    armed ? "screen.magical.space_walker_delete_confirm" : "screen.magical.space_walker_delete_tip");
        }
        if (waypoints.size() > VISIBLE_CARDS) {
            g.fill(TRACK.x, TRACK.y, TRACK.x + TRACK.w, TRACK.y + TRACK.h, 0x66000000);
            int thumb = Math.max(12, TRACK.h * VISIBLE_CARDS / waypoints.size());
            int travel = TRACK.h - thumb;
            int top = TRACK.y + travel * scroll / Math.max(1, waypoints.size() - VISIBLE_CARDS);
            g.fill(TRACK.x, top, TRACK.x + TRACK.w, top + thumb, CYAN);
        }
        sprite(g, INSET, NAME);
        boolean canSave = parsedCoordinates() != null && waypoints.size() < PlayerMagicState.MAX_SPACE_WAYPOINTS
                && !nameBox.getValue().isBlank();
        textButton(g, SAVE, null, Component.translatable("screen.magical.space_walker_save"), canSave, mx, my);
        if (SAVE.contains(mx, my)) {
            tooltip = Component.translatable("screen.magical.space_walker_save_tip");
        }
    }

    private static Rect cardRect(int row) {
        return new Rect(RIGHT.x + 6, 62 + row * CARD_STRIDE, 166, CARD_HEIGHT);
    }

    private static Rect cardButton(Rect card, int slot) {
        return new Rect(card.x + card.w - 58 + slot * 19, card.y + 4, 16, 16);
    }

    private void sprite(GuiGraphics g, ResourceLocation sprite, Rect rect) {
        g.blitSprite(RenderType::guiTextured, sprite, rect.x, rect.y, rect.w, rect.h);
    }

    private void iconButton(GuiGraphics g, Rect rect, ResourceLocation icon, boolean enabled, boolean danger, int mx, int my, String tip) {
        boolean hover = enabled && rect.contains(mx, my);
        sprite(g, !enabled ? BUTTON_DISABLED : danger ? BUTTON_DANGER : hover ? BUTTON_HOVER : BUTTON, rect);
        g.blitSprite(RenderType::guiTextured, icon, rect.x + 2, rect.y + 2, 12, 12);
        if (rect.contains(mx, my)) {
            tooltip = Component.translatable(tip);
        }
    }

    private void textButton(GuiGraphics g, Rect rect, ResourceLocation icon, Component label, boolean enabled, int mx, int my) {
        boolean hover = enabled && rect.contains(mx, my);
        sprite(g, !enabled ? BUTTON_DISABLED : hover ? BUTTON_HOVER : BUTTON, rect);
        int textWidth = font.width(label) + (icon == null ? 0 : 14);
        int x = rect.x + (rect.w - textWidth) / 2;
        if (icon != null) {
            g.blitSprite(RenderType::guiTextured, icon, x, rect.y + (rect.h - 12) / 2, 12, 12);
            x += 14;
        }
        g.drawString(font, label, x, rect.y + (rect.h - 8) / 2, enabled ? TEXT : FAINT, false);
    }

    private void arrow(GuiGraphics g, Rect rect, String glyph, int mx, int my) {
        sprite(g, rect.contains(mx, my) ? BUTTON_HOVER : BUTTON, rect);
        g.drawCenteredString(font, glyph, rect.x + rect.w / 2, rect.y + 3, TEXT);
    }

    // ---- input ----

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int mx = (int) Math.floor(mouseX) - leftPos;
        int my = (int) Math.floor(mouseY) - topPos;
        int wasArmed = armedDelete;
        armedDelete = -1;
        if (clickTabs(mx, my) || clickCoordinateFold(mx, my) || clickWaypoints(mx, my, wasArmed)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean clickTabs(int mx, int my) {
        List<TabSlot> slots = tabSlots();
        if (tabScroll > 0 && TAB_BACK.contains(mx, my)) {
            tabScroll--;
            click();
            return true;
        }
        if (hasMoreTabs(slots) && TAB_NEXT.contains(mx, my)) {
            tabScroll++;
            click();
            return true;
        }
        for (TabSlot slot : slots) {
            if (new Rect(slot.x, TABS.y, slot.w, TABS.h).contains(mx, my)) {
                if (!slot.sealed) {
                    selected = slot.index;
                    click();
                }
                return true;
            }
        }
        return false;
    }

    private boolean clickCoordinateFold(int mx, int my) {
        for (int i = 0; i < 3; i++) {
            int y = rowY(i);
            int step = hasControlDown() ? 100 : hasShiftDown() ? 10 : 1;
            if (new Rect(36, y, 16, 16).contains(mx, my)) {
                nudge(i, -step);
                return true;
            }
            if (new Rect(124, y, 16, 16).contains(mx, my)) {
                nudge(i, step);
                return true;
            }
        }
        if (HERE.contains(mx, my)) {
            int[] here = playerBlock();
            for (int i = 0; i < 3; i++) {
                coords[i].setValue(Integer.toString(here[i]));
            }
            selected = Math.max(0, open().indexOf(currentDimension()));
            click();
            return true;
        }
        if (FOLD.contains(mx, my)) {
            sendCoordinates(SpaceWalkerActionPayload.TELEPORT_COORDINATES, "");
            return true;
        }
        if (PORTAL.contains(mx, my)) {
            sendCoordinates(SpaceWalkerActionPayload.CREATE_PORTAL_COORDINATES, "");
            return true;
        }
        if (SAVE.contains(mx, my)) {
            if (!nameBox.getValue().isBlank()) {
                sendCoordinates(SpaceWalkerActionPayload.SAVE_CURRENT, nameBox.getValue().strip());
            }
            return true;
        }
        return false;
    }

    private boolean clickWaypoints(int mx, int my, int wasArmed) {
        List<SpaceWaypoint> waypoints = ClientMagicState.get().spaceWaypoints();
        for (int row = 0; row < VISIBLE_CARDS; row++) {
            int index = scroll + row;
            if (index >= waypoints.size()) {
                break;
            }
            Rect card = cardRect(row);
            boolean sealed = menu.sealedDimensions().contains(waypoints.get(index).dimension());
            if (cardButton(card, 0).contains(mx, my)) {
                if (!sealed) {
                    MagicalNetwork.sendSpaceWalkerAction(SpaceWalkerActionPayload.TELEPORT_WAYPOINT, index, "", 0, 0, 0);
                    click();
                }
                return true;
            }
            if (cardButton(card, 1).contains(mx, my)) {
                if (!sealed) {
                    MagicalNetwork.sendSpaceWalkerAction(SpaceWalkerActionPayload.CREATE_PORTAL_WAYPOINT, index, "", 0, 0, 0);
                    click();
                }
                return true;
            }
            if (cardButton(card, 2).contains(mx, my)) {
                if (wasArmed == index) {
                    MagicalNetwork.sendSpaceWalkerAction(SpaceWalkerActionPayload.DELETE_WAYPOINT, index, "", 0, 0, 0);
                } else {
                    // the first click only arms it: a waypoint is one misclick from gone otherwise
                    armedDelete = index;
                }
                click();
                return true;
            }
            if (card.contains(mx, my)) {
                // clicking the card itself copies its coordinates into the fold on the left
                SpaceWaypoint waypoint = waypoints.get(index);
                coords[0].setValue(Integer.toString(waypoint.x()));
                coords[1].setValue(Integer.toString(waypoint.y()));
                coords[2].setValue(Integer.toString(waypoint.z()));
                int tab = open().indexOf(waypoint.dimension());
                if (tab >= 0) {
                    selected = tab;
                }
                click();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int mx = (int) Math.floor(mouseX) - leftPos;
        int my = (int) Math.floor(mouseY) - topPos;
        int direction = (int) Math.signum(scrollY);
        if (RIGHT.contains(mx, my)) {
            int max = Math.max(0, ClientMagicState.get().spaceWaypoints().size() - VISIBLE_CARDS);
            scroll = Mth.clamp(scroll - direction, 0, max);
            return true;
        }
        if (TABS.contains(mx, my)) {
            if (direction < 0 && hasMoreTabs(tabSlots())) {
                tabScroll++;
            } else if (direction > 0 && tabScroll > 0) {
                tabScroll--;
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode != GLFW.GLFW_KEY_ESCAPE) {
            boolean enter = keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER;
            for (EditBox box : coords) {
                if (box.isFocused()) {
                    if (enter) {
                        sendCoordinates(SpaceWalkerActionPayload.TELEPORT_COORDINATES, "");
                        return true;
                    }
                    // typing an E into a coordinate must not close the screen as the inventory key
                    return box.keyPressed(keyCode, scanCode, modifiers) || box.canConsumeInput();
                }
            }
            if (nameBox.isFocused()) {
                if (enter && !nameBox.getValue().isBlank()) {
                    sendCoordinates(SpaceWalkerActionPayload.SAVE_CURRENT, nameBox.getValue().strip());
                    return true;
                }
                return nameBox.keyPressed(keyCode, scanCode, modifiers) || nameBox.canConsumeInput();
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void nudge(int axis, int delta) {
        Integer value = parse(coords[axis].getValue());
        coords[axis].setValue(Integer.toString((value == null ? 0 : value) + delta));
        click();
    }

    private void sendCoordinates(int action, String name) {
        int[] target = parsedCoordinates();
        if (target == null || open().isEmpty()) {
            return;
        }
        MagicalNetwork.sendSpaceWalkerAction(action, -1, name, selectedDimension(), target[0], target[1], target[2]);
        click();
    }

    private void click() {
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
    }

    // ---- state ----

    private int[] parsedCoordinates() {
        int[] values = new int[3];
        for (int i = 0; i < 3; i++) {
            Integer value = coords[i] == null ? null : parse(coords[i].getValue());
            if (value == null) {
                return null;
            }
            values[i] = value;
        }
        return values;
    }

    private static Integer parse(String value) {
        try {
            return Integer.parseInt(value.strip());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private int[] playerBlock() {
        if (minecraft == null || minecraft.player == null) {
            return new int[] {0, 64, 0};
        }
        return new int[] {minecraft.player.getBlockX(), minecraft.player.getBlockY(), minecraft.player.getBlockZ()};
    }

    private List<String> open() {
        return menu.openDimensions();
    }

    private List<String> allDimensions() {
        List<String> all = new ArrayList<>(open());
        all.addAll(menu.sealedDimensions());
        return all;
    }

    private String selectedDimension() {
        List<String> open = open();
        if (open.isEmpty()) {
            return "minecraft:overworld";
        }
        selected = Mth.clamp(selected, 0, open.size() - 1);
        return open.get(selected);
    }

    private String currentDimension() {
        return minecraft != null && minecraft.level != null ? minecraft.level.dimension().location().toString() : "minecraft:overworld";
    }

    private List<TabSlot> tabSlots() {
        List<String> all = allDimensions();
        tabScroll = Mth.clamp(tabScroll, 0, Math.max(0, all.size() - 1));
        int start = tabScroll > 0 ? TAB_BACK.x + TAB_BACK.w + 3 : TABS.x;
        List<TabSlot> slots = layoutTabs(all, start, TABS.x + TABS.w);
        if (tabScroll + slots.size() < all.size()) {
            slots = layoutTabs(all, start, TAB_NEXT.x - 3);
        }
        return slots;
    }

    private List<TabSlot> layoutTabs(List<String> all, int startX, int limit) {
        List<TabSlot> slots = new ArrayList<>();
        int x = startX;
        int openCount = open().size();
        for (int i = tabScroll; i < all.size(); i++) {
            boolean sealed = i >= openCount;
            int w = font.width(prettyDimension(all.get(i))) + 12 + (sealed ? 12 : 0);
            if (x + w > limit && !slots.isEmpty()) {
                break;
            }
            slots.add(new TabSlot(i, x, w, sealed));
            x += w + 3;
        }
        return slots;
    }

    private boolean hasMoreTabs(List<TabSlot> slots) {
        return tabScroll + slots.size() < allDimensions().size();
    }

    private static String prettyDimension(String id) {
        return com.efkrdnz.magical.magic.SpaceWalkerSeals.prettyDimension(id);
    }

    private static int dimensionColour(String id) {
        return switch (id) {
            case "minecraft:overworld" -> 0x6FCF6A;
            case "minecraft:the_nether" -> 0xE0573F;
            case "minecraft:the_end" -> 0xB58CFF;
            default -> 0x88DFFF;
        };
    }

    private record Rect(int x, int y, int w, int h) {
        boolean contains(int px, int py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }
    }

    private record TabSlot(int index, int x, int w, boolean sealed) {}
}
