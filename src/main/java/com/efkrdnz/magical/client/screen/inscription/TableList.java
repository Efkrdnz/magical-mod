package com.efkrdnz.magical.client.screen.inscription;

import static com.efkrdnz.magical.client.screen.inscription.InscriptionArt.ink;

import com.efkrdnz.magical.client.screen.CodexLayout.Rect;
import com.efkrdnz.magical.client.screen.grimoire.GrimoireScreen;
import com.efkrdnz.magical.client.screen.grimoire.VerseSymbols;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** A list laid over the table: one column of things to pick, under headings to pick between. */
final class TableList {
    static final int LINE = 12;
    private static final int HEAD = 16;
    private static final long KEPT_MILLIS = 250L;

    /**
     * One thing. {@code symbol} and {@code symbolColour} may be nothing. An entry that {@code wraps} is a
     * line of text and nothing to pick, laid over as many lines as it needs, each indented.
     */
    record Entry(String name, String note, int colour, VerseSymbols.Symbol symbol, int symbolColour, Runnable pick, boolean wraps) {
        Entry(String name, String note, int colour, VerseSymbols.Symbol symbol, int symbolColour, Runnable pick) {
            this(name, note, colour, symbol, symbolColour, pick, false);
        }

        static Entry wrapped(String text, int colour) {
            return new Entry(text, "", colour, null, 0, null, true);
        }
    }

    private static final String INDENT = "  ";

    /** What is listed under one heading. It is asked for each time, so it may change while it is looked at. */
    record Page(String title, java.util.function.Supplier<List<Entry>> entries) {
    }

    private final List<Page> pages;
    private int page;
    private int scroll;
    private boolean closed;
    private List<Entry> kept;
    private long keptAt;
    private Font wrapFont;
    private int wrapWidth;

    TableList(List<Page> pages, int page) {
        this.pages = pages;
        this.page = page;
    }

    boolean closed() {
        return closed;
    }

    void close() {
        closed = true;
    }

    /** What is listed, looked up again when something was picked and a few times a second besides. */
    private List<Entry> entries(boolean now) {
        long at = net.minecraft.Util.getMillis();
        if (kept == null || now || at - keptAt > KEPT_MILLIS) {
            kept = wrap(pages.get(page).entries().get());
            keptAt = at;
        }
        return kept;
    }

    /** Lays each wrapping entry over the lines it needs, at the width the list was last painted. */
    private List<Entry> wrap(List<Entry> entries) {
        if (wrapFont == null || entries.stream().noneMatch(Entry::wraps)) {
            return entries;
        }
        List<Entry> out = new java.util.ArrayList<>();
        int width = Math.max(40, wrapWidth - wrapFont.width(INDENT));
        for (Entry entry : entries) {
            if (!entry.wraps()) {
                out.add(entry);
                continue;
            }
            for (var line : wrapFont.getSplitter().splitLines(entry.name(), width, net.minecraft.network.chat.Style.EMPTY)) {
                out.add(new Entry(INDENT + line.getString(), "", entry.colour(), null, 0, null));
            }
        }
        return out;
    }

    private static int shown(Rect area) {
        return (area.h() - HEAD) / LINE;
    }

    private Rect line(Rect area, int index) {
        return new Rect("line", area.x() + 4, area.y() + HEAD + index * LINE, area.w() - 8, LINE);
    }

    private Rect head(Rect area, int index) {
        int w = area.w() / pages.size();
        return new Rect("head", area.x() + index * w, area.y(), w, HEAD - 2);
    }

    void paint(GuiGraphics g, Font font, Rect area, double mx, double my, float alpha) {
        g.fill(area.x() - 4, area.y() - 4, area.x() + area.w() + 4, area.y() + area.h() + 4, ink(0x0A0F18, 0.94F * alpha));
        g.renderOutline(area.x() - 4, area.y() - 4, area.w() + 8, area.h() + 8, ink(InscriptionArt.FAINT, 0.7F * alpha));
        for (int i = 0; i < pages.size(); i++) {
            Rect head = head(area, i);
            boolean over = InscriptionArt.in(head, mx, my);
            int colour = i == page ? InscriptionArt.GOLD : over ? InscriptionArt.BRIGHT : InscriptionArt.MUTED;
            g.drawString(font, InscriptionArt.cut(font, pages.get(i).title(), head.w() - 4), head.x() + 4, head.y() + 2, ink(colour, alpha), true);
        }
        int width = line(area, 0).w() - 8;
        if (font != wrapFont || width != wrapWidth) {
            wrapFont = font;
            wrapWidth = width;
            kept = null;
        }
        List<Entry> entries = entries(false);
        int most = shown(area);
        scroll = Mth.clamp(scroll, 0, Math.max(0, entries.size() - most));
        for (int i = 0; i < Math.min(most, entries.size() - scroll); i++) {
            entry(g, font, line(area, i), entries.get(scroll + i), mx, my, alpha);
        }
        if (entries.size() > most) {
            int track = most * LINE;
            int bar = Math.max(6, track * most / entries.size());
            int top = area.y() + HEAD + (track - bar) * scroll / Math.max(1, entries.size() - most);
            g.fill(area.x() + area.w() - 2, top, area.x() + area.w(), top + bar, ink(InscriptionArt.MUTED, 0.8F * alpha));
        }
    }

    private static void entry(GuiGraphics g, Font font, Rect line, Entry entry, double mx, double my, float alpha) {
        boolean over = entry.pick() != null && InscriptionArt.in(line, mx, my);
        if (over) {
            g.fill(line.x() - 2, line.y(), line.x() + line.w(), line.y() + line.h() - 1, ink(0xFFFFFF, 0.09F * alpha));
        }
        int x = line.x();
        if (entry.symbol() != null) {
            GrimoireScreen.drawSymbol(g, entry.symbol(), x, line.y() + 1, 1.0F, entry.symbolColour(), alpha);
            x += 13;
        }
        int noteWidth = font.width(entry.note());
        int still = entry.colour() == InscriptionArt.GOLD ? InscriptionArt.GOLD : InscriptionArt.FAINT;
        int colour = entry.pick() == null ? still : over ? InscriptionArt.BRIGHT : entry.colour();
        g.drawString(font, InscriptionArt.cut(font, entry.name(), line.x() + line.w() - x - noteWidth - 8), x, line.y() + 2, ink(colour, alpha), true);
        g.drawString(font, entry.note(), line.x() + line.w() - noteWidth - 4, line.y() + 2, ink(InscriptionArt.MUTED, alpha), true);
    }

    /** A press. Off the list it closes it. */
    void press(Rect area, double mx, double my) {
        for (int i = 0; i < pages.size(); i++) {
            if (InscriptionArt.in(head(area, i), mx, my)) {
                page = i;
                scroll = 0;
                kept = null;
                return;
            }
        }
        List<Entry> entries = entries(true);
        for (int i = 0; i < Math.min(shown(area), entries.size() - scroll); i++) {
            if (InscriptionArt.in(line(area, i), mx, my)) {
                if (entries.get(scroll + i).pick() != null) {
                    entries.get(scroll + i).pick().run();
                    kept = null;
                }
                return;
            }
        }
        if (mx < area.x() - 4 || my < area.y() - 4 || mx > area.x() + area.w() + 4 || my > area.y() + area.h() + 4) {
            closed = true;
        }
    }

    void wheel(double by) {
        scroll = Math.max(0, scroll - (int) Math.signum(by) * 3);
    }
}
