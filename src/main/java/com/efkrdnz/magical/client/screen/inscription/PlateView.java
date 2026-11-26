package com.efkrdnz.magical.client.screen.inscription;

import static com.efkrdnz.magical.client.screen.inscription.InscriptionArt.ink;
import static com.efkrdnz.magical.client.screen.inscription.InscriptionArt.mix;

import com.efkrdnz.magical.client.screen.CodexLayout.Rect;
import com.efkrdnz.magical.inscription.core.Circuit;
import com.efkrdnz.magical.inscription.core.CircuitState;
import com.efkrdnz.magical.inscription.core.Design;
import com.efkrdnz.magical.inscription.core.Draconic;
import com.efkrdnz.magical.inscription.core.Facing;
import com.efkrdnz.magical.inscription.core.Flourish;
import com.efkrdnz.magical.inscription.core.Mark;
import com.efkrdnz.magical.inscription.core.MarkKind;
import com.efkrdnz.magical.inscription.core.MarkStrokes;
import com.efkrdnz.magical.inscription.core.Part;
import com.efkrdnz.magical.inscription.core.PlateKind;
import com.efkrdnz.magical.inscription.core.SlotLevels;
import com.efkrdnz.magical.inscription.core.StepEvent;
import com.efkrdnz.magical.inscription.core.Trigger;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** The plate, drawn as a slab of its own material with the grooves in it and whatever is running in them. */
final class PlateView {
    private static final int MOST_CELL = 48;
    private static final float TEXT_FROM = 11.0F;
    private static final int TAG_FROM = 16;

    private Rect area = new Rect("plate", 0, 0, 1, 1);
    private PlateKind plate = PlateKind.BLADE;
    private int cell = 10;
    private int zoomed;
    private float panX;
    private float panY;

    void lay(Rect area, PlateKind plate, int fit) {
        if (plate != this.plate) {
            zoomed = 0;
            panX = 0.0F;
            panY = 0.0F;
        }
        this.area = area;
        this.plate = plate;
        this.cell = Mth.clamp(fit + zoomed, InscriptionTableLayout.LEAST_CELL, MOST_CELL);
        float spareX = Math.max(0.0F, (cell * plate.width() - area.w()) / 2.0F + cell);
        float spareY = Math.max(0.0F, (cell * plate.height() - area.h()) / 2.0F + cell);
        panX = zoomed == 0 ? 0.0F : Mth.clamp(panX, -spareX, spareX);
        panY = zoomed == 0 ? 0.0F : Mth.clamp(panY, -spareY, spareY);
    }

    void zoom(int by, int fit) {
        zoomed = Mth.clamp(fit + zoomed + by, fit, MOST_CELL) - fit;
    }

    void pan(double dx, double dy) {
        panX += (float) dx;
        panY += (float) dy;
    }

    int cellSize() {
        return cell;
    }

    private int left() {
        return Math.round(area.x() + (area.w() - cell * plate.width()) / 2.0F + panX);
    }

    private int top() {
        return Math.round(area.y() + (area.h() - cell * plate.height()) / 2.0F + panY);
    }

    int x(int at) {
        return left() + plate.x(at) * cell;
    }

    int y(int at) {
        return top() + plate.y(at) * cell;
    }

    /** Where this is in cells, whether or not there is a cell there. */
    int column(double x) {
        return Mth.floor((x - left()) / cell);
    }

    int row(double y) {
        return Mth.floor((y - top()) / cell);
    }

    /** Where this is in cells, fractions and all: what the pen draws in. */
    float columnAt(double x) {
        return (float) ((x - left()) / cell);
    }

    float rowAt(double y) {
        return (float) ((y - top()) / cell);
    }

    /** Back from cells to the screen. */
    float xAt(float column) {
        return left() + column * cell;
    }

    float yAt(float row) {
        return top() + row * cell;
    }

    boolean over(double x, double y) {
        return x >= area.x() && y >= area.y() && x < area.x() + area.w() && y < area.y() + area.h();
    }

    /** The cell under the pointer, or -1. */
    int at(double x, double y) {
        int column = column(x);
        int row = row(y);
        return over(x, y) && plate.has(column, row) ? plate.cell(column, row) : -1;
    }

    // ------------------------------------------------------------------ drawing

    /** The chisel, this far along the lines of the mark it is cutting. */
    void sparks(GuiGraphics g, List<float[]> lines, int at, float along, long seed, int rgb) {
        if (lines.isEmpty() || at < 0) {
            return;
        }
        float[] line = lines.get(Math.min(lines.size() - 1, (int) (along * lines.size())));
        float t = along * lines.size() % 1.0F;
        float x = x(at) + Mth.lerp(t, line[0], line[2]) * cell;
        float y = y(at) + Mth.lerp(t, line[1], line[3]) * cell;
        for (int i = 0; i < 7; i++) {
            long hash = (seed * 31L + i) * 0x9E3779B97F4A7C15L;
            float turn = (hash >>> 40 & 0xFF) / 255.0F * Mth.TWO_PI;
            float from = 1.0F + (hash >>> 20 & 0xFF) / 255.0F * cell * 0.5F;
            float reach = from + 1.5F + (hash >>> 30 & 0xFF) / 255.0F * cell * 0.4F;
            InscriptionArt.line(g, x + Mth.cos(turn) * from, y + Mth.sin(turn) * from, x + Mth.cos(turn) * reach, y + Mth.sin(turn) * reach,
                    1.0F, ink(i % 2 == 0 ? InscriptionArt.GOLD : rgb, 0.9F));
        }
        InscriptionArt.bead(g, x, y, 1.6F, InscriptionArt.GOLD, 1.0F);
    }

    void clip(GuiGraphics g) {
        g.enableScissor(area.x() - 2, area.y() - 2, area.x() + area.w() + 2, area.y() + area.h() + 2);
    }

    void body(GuiGraphics g, int colour, float alpha) {
        for (int row = 0; row < plate.height(); row++) {
            float shade = 0.10F - 0.20F * row / Math.max(1, plate.height() - 1);
            int rgb = shade > 0 ? mix(colour, 0xFFFFFF, shade) : mix(colour, 0x000000, -shade);
            for (int column = 0; column < plate.width(); column++) {
                if (!plate.has(column, row)) {
                    continue;
                }
                int x = left() + column * cell;
                int y = top() + row * cell;
                g.fill(x, y, x + cell, y + cell, ink(rgb, alpha * 0.92F));
                if (!plate.has(column, row - 1)) {
                    g.fill(x, y, x + cell, y + 1, ink(mix(colour, 0xFFFFFF, 0.45F), alpha));
                }
                if (!plate.has(column - 1, row)) {
                    g.fill(x, y, x + 1, y + cell, ink(mix(colour, 0xFFFFFF, 0.28F), alpha));
                }
                if (!plate.has(column, row + 1)) {
                    g.fill(x, y + cell - 1, x + cell, y + cell, ink(mix(colour, 0x000000, 0.55F), alpha));
                }
                if (!plate.has(column + 1, row)) {
                    g.fill(x + cell - 1, y, x + cell, y + cell, ink(mix(colour, 0x000000, 0.40F), alpha));
                }
                int middle = cell / 2;
                g.fill(x + middle, y + middle, x + middle + 1, y + middle + 1, ink(0xFFFFFF, alpha * 0.14F));
            }
        }
    }

    void wash(GuiGraphics g, int at, int rgb, float alpha) {
        if (at >= 0) {
            g.fill(x(at), y(at), x(at) + cell, y(at) + cell, ink(rgb, alpha));
        }
    }

    void edge(GuiGraphics g, int at, int rgb, float alpha) {
        if (at >= 0) {
            g.renderOutline(x(at), y(at), cell, cell, ink(rgb, alpha));
        }
    }

    /** Elv-ish along the edge, inlaid in gilt: under the pointer, the one thing on the plate nothing runs in. */
    void flourish(GuiGraphics g, Design design, Flourish flourish, int colour, float alpha) {
        float width = Math.max(0.8F, InscriptionArt.grooveWidth(cell) * 0.7F);
        for (Flourish.Line line : flourish.lay(design).lines()) {
            float x = x(line.cell());
            float y = y(line.cell());
            InscriptionArt.line(g, x + line.x0() * cell + 0.6F, y + line.y0() * cell + 0.6F, x + line.x1() * cell + 0.6F, y + line.y1() * cell + 0.6F,
                    width, ink(InscriptionArt.mix(colour, 0x000000, 0.5F), alpha * 0.8F));
            InscriptionArt.line(g, x + line.x0() * cell, y + line.y0() * cell, x + line.x1() * cell, y + line.y1() * cell, width,
                    ink(InscriptionArt.GILT, alpha));
        }
    }

    void marks(GuiGraphics g, Font font, Design design, TableRun run, int colour, float alpha, int cutCells) {
        boolean live = run != null;
        int drawn = 0;
        for (int at = 0; at < plate.cells(); at++) {
            Mark mark = design.at(at);
            if (mark == null || drawn++ >= cutCells) {
                continue;
            }
            Part part = live ? run.circuit().partAt(at) : null;
            boolean shut = part != null && mark.is(MarkKind.CONTACT) ? run.shut(part) : mark.flag();
            List<float[]> lines = MarkStrokes.of(design, at, shut);
            InscriptionArt.groove(g, lines, x(at), y(at), cell, colour, alpha);
            if (mark.is(MarkKind.RUNE)) {
                // Laid by the forge, not cut by the hand: it burns even with nothing in it.
                RuneArt.draw(g, lines, x(at), y(at), cell, mark, at, false, false, alpha);
            }
        }
        for (int at = 0; at < plate.cells(); at++) {
            Mark mark = design.at(at);
            if (mark != null && cutCells >= plate.cells()) {
                label(g, font, mark, at, alpha);
            }
        }
    }

    private void label(GuiGraphics g, Font font, Mark mark, int at, float alpha) {
        String text = switch (mark.kind()) {
            case CAPACITOR, CASTER -> SlotLevels.numeral(mark.value());
            case RESISTOR, LINK -> Integer.toString(mark.value());
            case CONTACT -> cell >= TAG_FROM ? tag(mark.trigger()) : "";
            default -> "";
        };
        if (text.isEmpty() || cell < TEXT_FROM) {
            return;
        }
        float scale = Mth.clamp(cell / 26.0F, 0.5F, 1.0F);
        float x = x(at) + cell - font.width(text) * scale;
        float y = y(at) - 2.0F * scale;
        InscriptionArt.scaledText(g, font, text, x, y, scale, ink(InscriptionArt.GOLD, alpha));
    }

    /** What is in the grooves: cantrips, slots on their way, slots still in their batteries. */
    void current(GuiGraphics g, Design design, TableRun run, int rgb, float alpha) {
        Circuit circuit = run.circuit();
        CircuitState state = run.state();
        for (Part part : circuit.parts()) {
            if (part.holdsSlots()) {
                slots(g, part, state.full(part.index()), rgb, alpha);
            }
        }
        for (int at = 0; at < plate.cells(); at++) {
            Mark mark = design.at(at);
            if (mark == null || !lit(circuit, state, at, mark)) {
                continue;
            }
            Part part = circuit.partAt(at);
            boolean shut = part != null && mark.is(MarkKind.CONTACT) && run.shut(part);
            if (mark.is(MarkKind.RUNE)) {
                boolean flare = part != null && circuit.event(part) && state.pulsing(part.index());
                RuneArt.draw(g, MarkStrokes.of(design, at, false), x(at), y(at), cell, mark, at, true, flare, alpha);
                continue;
            }
            InscriptionArt.light(g, MarkStrokes.of(design, at, shut), x(at), y(at), cell, rgb, alpha);
        }
        for (CircuitState.Moving slot : state.moving()) {
            bead(g, slot, run.fraction(), rgb, alpha);
        }
    }

    private static boolean lit(Circuit circuit, CircuitState state, int at, Mark mark) {
        if (mark.kind().metal()) {
            return state.lit(circuit.netAt(at));
        }
        Part part = circuit.partAt(at);
        if (part == null || part.holdsSlots()) {
            return false;
        }
        return switch (mark.kind()) {
            case EXHAUST -> state.lit(part.in());
            case CASTER -> state.firing(part.index());
            case RESISTOR, INDUCTOR, CAPACITOR, SOURCE, GAP, CONTACT -> state.lit(part.out());
            case RUNE -> state.lit(part.out()) || state.lit(part.in());
            default -> state.lit(part.in());
        };
    }

    private void slots(GuiGraphics g, Part part, int full, int rgb, float alpha) {
        boolean upright = part.facing() == Facing.NORTH || part.facing() == Facing.SOUTH;
        for (int i = 0; i < part.cells().size(); i++) {
            // The slot nearest the way out is the first to go.
            if (part.cells().size() - 1 - i >= full) {
                continue;
            }
            int at = part.cells().get(part.cells().size() - 1 - i);
            float inX = upright ? 0.28F : 0.36F;
            float inY = upright ? 0.36F : 0.28F;
            g.fill(Math.round(x(at) + cell * inX), Math.round(y(at) + cell * inY),
                    Math.round(x(at) + cell * (1.0F - inX)), Math.round(y(at) + cell * (1.0F - inY)), ink(rgb, alpha * 0.85F));
        }
    }

    private void bead(GuiGraphics g, CircuitState.Moving slot, float fraction, int rgb, float alpha) {
        float along = slot.way().along(slot.age() + fraction) - 0.5F;
        List<Integer> cells = slot.way().cells();
        int from = Mth.clamp(Mth.floor(along), 0, cells.size() - 1);
        int to = Math.min(cells.size() - 1, from + 1);
        float t = Mth.clamp(along - from, 0.0F, 1.0F);
        float x = Mth.lerp(t, x(cells.get(from)), x(cells.get(to))) + cell * 0.5F;
        float y = Mth.lerp(t, y(cells.get(from)), y(cells.get(to))) + cell * 0.5F;
        InscriptionArt.bead(g, x, y, Math.max(1.6F, cell * 0.22F), rgb, alpha);
    }

    /** The cells a burst has burnt: black, and glowing yet at the edges. */
    void scorched(GuiGraphics g, java.util.Set<Integer> cells, float alpha) {
        for (int at : cells) {
            int in = Math.max(1, cell / 8);
            g.fill(x(at), y(at), x(at) + cell, y(at) + cell, ink(InscriptionArt.AMBER, alpha * 0.35F));
            g.fill(x(at) + in, y(at) + in, x(at) + cell - in, y(at) + cell - in, ink(0x050304, alpha * 0.92F));
        }
    }

    /** What has just happened, where it happened. */
    void seen(GuiGraphics g, Font font, TableRun run, int rgb, float alpha, java.util.function.Function<StepEvent, String> said,
            java.util.function.Function<StepEvent, String> word) {
        for (TableRun.Seen seen : run.seen()) {
            float age = (run.steps() - seen.step() + run.fraction()) / TableRun.SEEN;
            float left = Mth.clamp(1.0F - age, 0.0F, 1.0F) * alpha;
            int colour = switch (seen.event().type()) {
                case BURST -> InscriptionArt.RED;
                case FIZZLE -> InscriptionArt.MUTED;
                default -> rgb;
            };
            float grow = cell * (0.4F + age * (seen.event().type() == StepEvent.Type.BURST ? 2.2F : 0.9F));
            float x = x(seen.cell()) + cell * 0.5F;
            float y = y(seen.cell()) + cell * 0.5F;
            String name = seen.event().type() == StepEvent.Type.CAST ? word.apply(seen.event()) : "";
            if (!name.isEmpty()) {
                draconic(g, name, x, y, cell * (0.9F + age * 0.5F), age, ink(rgb, left));
            } else if (seen.event().type() != StepEvent.Type.LEFT) {
                ring(g, x, y, grow, ink(colour, left * 0.8F));
            }
            String text = said.apply(seen.event());
            if (!text.isEmpty()) {
                g.drawString(font, text, Math.round(x - font.width(text) / 2.0F), Math.round(y - cell * 0.5F - 10.0F - age * 6.0F),
                        ink(InscriptionArt.BRIGHT, Math.max(0.05F, left)), true);
            }
        }
    }

    /** The spell's name in Draconic round where it was cast, turning as it fades, as it does in the air. */
    private static void draconic(GuiGraphics g, String word, float x, float y, float radius, float age, int argb) {
        float turn = (float) Math.toRadians(Draconic.TURN * Mth.clamp(age, 0.0F, 1.0F));
        float cos = Mth.cos(turn);
        float sin = Mth.sin(turn);
        float width = Math.max(1.0F, radius * 0.045F);
        for (float[] line : Draconic.ring(word)) {
            for (int i = 0; i + 3 < line.length; i += 2) {
                InscriptionArt.line(g, x + (line[i] * cos - line[i + 1] * sin) * radius, y + (line[i] * sin + line[i + 1] * cos) * radius,
                        x + (line[i + 2] * cos - line[i + 3] * sin) * radius, y + (line[i + 2] * sin + line[i + 3] * cos) * radius, width, argb);
            }
        }
    }

    private static void ring(GuiGraphics g, float x, float y, float radius, int argb) {
        int sides = 16;
        for (int i = 0; i < sides; i++) {
            double a = Math.PI * 2.0D * i / sides;
            double b = Math.PI * 2.0D * (i + 1) / sides;
            InscriptionArt.line(g, x + (float) Math.cos(a) * radius, y + (float) Math.sin(a) * radius,
                    x + (float) Math.cos(b) * radius, y + (float) Math.sin(b) * radius, 1.2F, argb);
        }
    }

    /** The mark in hand, over the cell it would be laid in. */
    void ghost(GuiGraphics g, Mark mark, int at, int rgb, float alpha) {
        if (at >= 0 && mark != null) {
            InscriptionArt.plain(g, MarkStrokes.icon(mark), x(at), y(at), cell, InscriptionArt.grooveWidth(cell), ink(rgb, alpha));
        }
    }

    /** A trigger short enough to sit over a cell. */
    static String tag(Trigger trigger) {
        String name = trigger.name();
        return name.charAt(0) + name.substring(1, Math.min(3, name.length())).toLowerCase(java.util.Locale.ROOT);
    }
}
