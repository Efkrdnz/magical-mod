package com.efkrdnz.magical.client.screen.inscription;

import com.efkrdnz.magical.client.screen.CodexLayout.Rect;
import com.efkrdnz.magical.inscription.core.PlateKind;
import java.util.ArrayList;
import java.util.List;

/**
 * Where everything on the table is. Pure: a function of the size of the screen. A wide screen shows the
 * reading under the plate and what is selected beside it; a narrow one has them in tabs.
 */
public record InscriptionTableLayout(int width, int height) {
    public static final int WIDE_FROM_WIDTH = 520;
    public static final int WIDE_FROM_HEIGHT = 270;
    public static final int TOOLS = 15;
    public static final int ITEM = 20;
    public static final int ROW = 11;
    public static final int LEAST_CELL = 4;
    public static final int MOST_CELL = 28;
    public static final int FOOT_BUTTONS = 7;
    public static final int TABS = 3;
    public static final int SWATCH = 8;
    private static final int TOP = 6;
    private static final int SECOND = 30;
    private static final int PLATE_TOP = 46;
    private static final int PANEL = 150;
    private static final int DRAFT = 78;
    private static final int TRY_CONTROL = 16;
    private static final int TRY_CONTROLS = 4;
    private static final int TRY_SPEED = 26;
    private static final int TRY_CONTACT = 58;
    private static final int COLUMN = 126;

    public boolean wide() {
        return width >= WIDE_FROM_WIDTH && height >= WIDE_FROM_HEIGHT;
    }

    // ------------------------------------------------------------------ the top

    public int itemsShown() {
        return Math.max(1, (width - 16 - DRAFT) / ITEM);
    }

    public Rect item(int index) {
        return new Rect("item " + index, 8 + index * ITEM, TOP, ITEM, ITEM);
    }

    public Rect draft() {
        return new Rect("draft", width - 8 - DRAFT, TOP + 4, DRAFT, 12);
    }

    // ------------------------------------------------------------------ the tools

    public Rect palette() {
        return wide() ? new Rect("palette", 8, SECOND, 92, TOOLS * toolHeight()) : new Rect("palette", 6, SECOND, 34, (TOOLS + 1) / 2 * 16);
    }

    private int toolHeight() {
        return Math.min(16, (height - SECOND - 32) / TOOLS);
    }

    public Rect tool(int index) {
        Rect palette = palette();
        if (wide()) {
            return new Rect("tool " + index, palette.x(), palette.y() + index * toolHeight(), palette.w(), toolHeight());
        }
        return new Rect("tool " + index, palette.x() + index % 2 * 17, palette.y() + index / 2 * 16, 16, 16);
    }

    // ------------------------------------------------------------------ the middle

    private int middleX() {
        return wide() ? 110 : 46;
    }

    private int middleW() {
        return wide() ? width - 8 - PANEL - 10 - middleX() : width - 6 - middleX();
    }

    public Rect tryControl(int index) {
        int x = middleX() + index * TRY_CONTROL;
        return new Rect("try " + index, x, SECOND, index == TRY_CONTROLS - 1 ? TRY_SPEED : TRY_CONTROL, 12);
    }

    public int tryControls() {
        return TRY_CONTROLS;
    }

    private int contactsX() {
        return middleX() + (TRY_CONTROLS - 1) * TRY_CONTROL + TRY_SPEED + 6;
    }

    /** How many contacts have a button at once; the rest are a page further. */
    public int contactsShown() {
        return Math.max(1, (middleX() + middleW() - contactsX() - 10) / TRY_CONTACT);
    }

    public Rect contact(int index) {
        return new Rect("contact " + index, contactsX() + index * TRY_CONTACT, SECOND, TRY_CONTACT, 12);
    }

    public Rect contactPager() {
        return new Rect("pager", middleX() + middleW() - 10, SECOND, 10, 12);
    }

    private int bottom() {
        return height - 30;
    }

    private int lowerHeight() {
        return wide() ? Math.max(52, Math.min(120, 52 + (height - WIDE_FROM_HEIGHT) / 2))
                : Math.max(62, Math.min(90, height / 4 + 6));
    }

    private int lowerTop() {
        return bottom() - lowerHeight();
    }

    private int tabsTop() {
        return wide() ? lowerTop() : lowerTop() - ROW;
    }

    public Rect plate() {
        return new Rect("plate", middleX(), PLATE_TOP, middleW(), tabsTop() - 12 - PLATE_TOP);
    }

    public Rect caption() {
        return new Rect("caption", middleX(), tabsTop() - 11, middleW(), 10);
    }

    /** The pixels of a cell when the whole plate is in view. */
    public int fit(PlateKind kind) {
        Rect plate = plate();
        int cell = Math.min(plate.w() / kind.width(), plate.h() / kind.height());
        return Math.max(LEAST_CELL, Math.min(MOST_CELL, cell));
    }

    // ------------------------------------------------------------------ what is read

    public Rect tab(int index) {
        int w = middleW() / TABS;
        return new Rect("tab " + index, middleX() + index * w, tabsTop(), w, ROW - 1);
    }

    /** The reading: its own place when wide, the open tab's otherwise. */
    public Rect reading() {
        return new Rect("reading", middleX(), lowerTop(), middleW(), lowerHeight());
    }

    public Rect selected() {
        if (!wide()) {
            return new Rect("selected", middleX(), lowerTop(), middleW(), lowerHeight());
        }
        return new Rect("selected", width - 8 - PANEL, SECOND, PANEL, (bottom() - SECOND) * 6 / 10);
    }

    public Rect about() {
        if (!wide()) {
            return new Rect("about", middleX(), lowerTop(), middleW(), lowerHeight());
        }
        int top = selected().y() + selected().h() + 6;
        return new Rect("about", width - 8 - PANEL, top, PANEL, bottom() - top);
    }

    /** Rows run down a pane and then down its next column. */
    public static Rect row(Rect pane, int index) {
        int each = Math.max(1, pane.h() / ROW);
        int columns = Math.max(1, pane.w() / COLUMN);
        int column = index / each;
        int w = columns == 1 ? pane.w() : pane.w() / columns - 6;
        return new Rect("row " + index, pane.x() + column * (pane.w() / columns), pane.y() + index % each * ROW, w, ROW);
    }

    public static int rows(Rect pane) {
        return Math.max(1, pane.h() / ROW) * Math.max(1, pane.w() / COLUMN);
    }

    // ------------------------------------------------------------------ the foot

    public Rect foot(int index) {
        int w = Math.min(60, (width - 16) / FOOT_BUTTONS);
        int x = index == FOOT_BUTTONS - 1 ? width - 8 - w : 8 + index * w;
        return new Rect("foot " + index, x, height - 26, w, 12);
    }

    public Rect credit() {
        return new Rect("credit", 8, height - 11, width - 16, 9);
    }

    /** A list laid over the middle: the presets, or what a caster can hold. */
    public Rect list() {
        int w = Math.min(width - 24, 260);
        int h = Math.min(height - 40, 210);
        return new Rect("list", (width - w) / 2, (height - h) / 2, w, h);
    }

    /** Everything that is on the screen at once, for a test to hold apart. */
    public List<Rect> shown(int tab) {
        List<Rect> all = new ArrayList<>();
        for (int i = 0; i < itemsShown(); i++) {
            all.add(item(i));
        }
        all.add(draft());
        for (int i = 0; i < TOOLS; i++) {
            all.add(tool(i));
        }
        for (int i = 0; i < TRY_CONTROLS; i++) {
            all.add(tryControl(i));
        }
        for (int i = 0; i < contactsShown(); i++) {
            all.add(contact(i));
        }
        all.add(contactPager());
        all.add(plate());
        all.add(caption());
        if (wide()) {
            all.add(reading());
            all.add(selected());
            all.add(about());
        } else {
            for (int i = 0; i < TABS; i++) {
                all.add(tab(i));
            }
            all.add(tab == 0 ? reading() : tab == 1 ? selected() : about());
        }
        for (int i = 0; i < FOOT_BUTTONS; i++) {
            all.add(foot(i));
        }
        all.add(credit());
        return all;
    }
}
