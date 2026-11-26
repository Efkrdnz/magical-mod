package com.efkrdnz.magical.client.screen.inscription;

import static com.efkrdnz.magical.client.screen.inscription.InscriptionArt.ink;

import com.efkrdnz.magical.client.screen.CodexLayout.Rect;
import com.efkrdnz.magical.inscription.PhraseText;
import com.efkrdnz.magical.inscription.core.Reading;
import com.efkrdnz.magical.inscription.core.Review;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/** What the design does and what is wrong with it. A line under the pointer shows the cell it is about. */
final class ReadingPane {
    private static final int LINE = 10;

    private record Printed(FormattedCharSequence text, int colour, int cell, boolean first) {
    }

    private final TableBench bench;
    private List<Reading.Line> read;
    private List<Review.Problem> found;
    private int wide;
    private List<Printed> kept = List.of();
    private int scroll;
    private int hoveredCell = -1;

    ReadingPane(TableBench bench) {
        this.bench = bench;
    }

    /** The cell of the line the pointer is on, or -1. */
    int hoveredCell() {
        return hoveredCell;
    }

    void still() {
        hoveredCell = -1;
    }

    void paint(GuiGraphics g, Font font, Rect pane, double mx, double my, float alpha) {
        hoveredCell = -1;
        if (read != bench.reading() || found != bench.problems() || wide != pane.w()) {
            read = bench.reading();
            found = bench.problems();
            wide = pane.w();
            kept = printed(font, pane.w() - 10);
        }
        List<Printed> lines = kept;
        int most = pane.h() / LINE;
        scroll = Mth.clamp(scroll, 0, Math.max(0, lines.size() - most));
        for (int i = 0; i < Math.min(most, lines.size() - scroll); i++) {
            Printed line = lines.get(scroll + i);
            int y = pane.y() + i * LINE;
            boolean over = line.cell() >= 0 && InscriptionArt.in(pane, mx, my) && my >= y && my < y + LINE;
            if (over) {
                hoveredCell = line.cell();
            }
            if (line.first()) {
                g.fill(pane.x(), y + 3, pane.x() + 2, y + 5, ink(line.colour(), alpha));
            }
            g.drawString(font, line.text(), pane.x() + 6, y, ink(over ? InscriptionArt.BRIGHT : line.colour(), alpha), true);
        }
        if (lines.size() > most) {
            int bar = Math.max(6, pane.h() * most / lines.size());
            int top = pane.y() + (pane.h() - bar) * scroll / Math.max(1, lines.size() - most);
            g.fill(pane.right() - 2, top, pane.right(), top + bar, ink(InscriptionArt.MUTED, 0.7F * alpha));
        }
    }

    private List<Printed> printed(Font font, int width) {
        List<Printed> lines = new ArrayList<>();
        for (Review.Problem problem : bench.problems()) {
            if (problem.refused()) {
                print(lines, font, PhraseText.of(problem.phrase()), InscriptionArt.RED, problem.cell(), width);
            }
        }
        for (Reading.Line line : bench.reading()) {
            print(lines, font, PhraseText.of(line.phrase()), InscriptionArt.NEAR, line.cell(), width);
        }
        for (Review.Problem problem : bench.problems()) {
            if (!problem.refused()) {
                print(lines, font, PhraseText.of(problem.phrase()), InscriptionArt.AMBER, problem.cell(), width);
            }
        }
        return lines;
    }

    private static void print(List<Printed> lines, Font font, Component text, int colour, int cell, int width) {
        boolean first = true;
        for (FormattedCharSequence part : font.split(text, Math.max(40, width))) {
            lines.add(new Printed(part, colour, cell, first));
            first = false;
        }
    }

    void wheel(double by) {
        scroll = Math.max(0, scroll - (int) Math.signum(by));
    }
}
