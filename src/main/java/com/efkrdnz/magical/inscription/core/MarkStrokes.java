package com.efkrdnz.magical.inscription.core;

import java.util.ArrayList;
import java.util.List;

/**
 * What a mark looks like: lines in a cell one by one, y down, {@code x0 y0 x1 y1} each. The table draws
 * them on the plate and an inscribed item wears the same ones.
 */
public final class MarkStrokes {
    private static final float MID = 0.5F;
    private static final int ROUND = 8;

    private MarkStrokes() {
    }

    /** The mark in this cell, joined as it is joined. {@code shut} is whether a contact is passing now. */
    public static List<float[]> of(Design design, int cell, boolean shut) {
        Mark mark = design.at(cell);
        if (mark == null) {
            return List.of();
        }
        int joins = 0;
        for (Facing way : Facing.values()) {
            joins |= design.joined(cell, way) ? way.bit() : 0;
        }
        boolean before = stacked(design, cell, mark.facing().opposite());
        boolean after = stacked(design, cell, mark.facing());
        return draw(mark, joins, before, after, shut);
    }

    /** The mark by itself, as the palette shows it. */
    public static List<float[]> icon(Mark mark) {
        int joins = Facing.EAST.bit() | Facing.WEST.bit();
        Mark shown = mark.is(MarkKind.CONDUIT) ? Mark.conduit(joins) : mark;
        int own = mark.is(MarkKind.END) || mark.is(MarkKind.LINK) ? Facing.EAST.bit() : joins;
        return draw(shown, own, false, false, mark.flag());
    }

    private static boolean stacked(Design design, int cell, Facing way) {
        Mark mark = design.at(cell);
        Mark beside = design.at(design.plate().beside(cell, way));
        return mark.is(MarkKind.CAPACITOR) && mark.value() > 0 && beside != null && beside.is(MarkKind.CAPACITOR)
                && beside.value() == mark.value() && beside.facing() == mark.facing();
    }

    private static List<float[]> draw(Mark mark, int joins, boolean before, boolean after, boolean shut) {
        Pen pen = new Pen(mark.is(MarkKind.CONDUIT) || mark.is(MarkKind.END) || mark.is(MarkKind.LINK) ? Facing.EAST : mark.facing());
        switch (mark.kind()) {
            case CONDUIT -> conduit(pen, mark.value());
            case END -> end(pen, joins);
            case LINK -> link(pen, joins);
            case CAPACITOR -> capacitor(pen, before, after);
            case RESISTOR -> {
                pen.leads(0.34F, 0.66F);
                pen.line(0.34F, 0.18F, 0.34F, 0.82F).line(0.66F, 0.18F, 0.66F, 0.82F).line(0.34F, 0.82F, 0.66F, 0.18F);
            }
            case INDUCTOR -> inductor(pen, mark.value());
            case SOURCE -> pen.line(0.10F, 0.18F, 0.46F, MID).line(0.10F, 0.82F, 0.46F, MID).line(0.46F, MID, 1.0F, MID);
            case EXHAUST -> pen.line(0.0F, MID, 0.54F, MID).line(0.54F, MID, 0.90F, 0.18F).line(0.54F, MID, 0.90F, 0.82F);
            case JUNCTION -> junction(pen, mark.value());
            case CASTER -> {
                pen.leads(0.24F, 0.76F);
                pen.diamond(0.26F, 0.42F);
            }
            case GAP -> {
                pen.leads(0.14F, 0.86F);
                pen.line(0.14F, 0.18F, 0.14F, 0.82F).line(0.86F, 0.18F, 0.86F, 0.82F);
                pen.diamond(0.20F, 0.32F);
                pen.line(MID, mark.value() == 0 ? 0.0F : 1.0F, MID, mark.value() == 0 ? 0.18F : 0.82F);
            }
            case CONTACT -> contact(pen, mark.flag(), shut);
            case LETTER -> letter(pen, (char) mark.value());
            case RUNE -> rune(pen, mark);
        }
        return pen.lines;
    }

    private static void conduit(Pen pen, int arms) {
        if (arms == 0) {
            pen.ring(0.10F, 0.0F, 360.0F, 4);
        }
        pen.stubs(arms, 0.0F);
    }

    private static void end(Pen pen, int joins) {
        pen.ring(0.14F, 0.0F, 360.0F, ROUND);
        pen.stubs(joins, 0.14F);
        for (Facing way : Facing.values()) {
            if ((joins & way.opposite().bit()) != 0 && (joins & way.bit()) == 0) {
                float middle = way.ordinal() * 90.0F;
                pen.ring(0.34F, middle - 50.0F, middle + 50.0F, 4);
            }
        }
    }

    private static void link(Pen pen, int joins) {
        pen.ring(0.12F, 0.0F, 360.0F, 6);
        pen.stubs(joins, 0.12F);
        for (int i = 0; i < 6; i++) {
            pen.ring(0.34F, i * 60.0F + 22.0F, i * 60.0F + 38.0F, 1);
        }
    }

    private static void capacitor(Pen pen, boolean before, boolean after) {
        float from = before ? 0.0F : 0.26F;
        float to = after ? 1.0F : 0.74F;
        if (!before) {
            pen.line(0.0F, MID, from, MID);
        }
        if (!after) {
            pen.line(to, MID, 1.0F, MID);
        }
        pen.line(from, 0.20F, to, 0.20F).line(from, 0.80F, to, 0.80F).line(from, 0.20F, from, 0.80F);
        if (!after) {
            pen.line(to, 0.20F, to, 0.80F);
        }
    }

    private static void inductor(Pen pen, int turns) {
        pen.leads(0.08F, 0.92F);
        pen.diamond(0.42F, 0.42F);
        int corners = turns * 4 + 1;
        float last = 0.0F;
        float lastRadius = 0.27F;
        for (int i = 1; i <= corners; i++) {
            float radius = 0.27F - 0.22F * i / corners;
            pen.arm(last, lastRadius, i * 90.0F, radius);
            last = i * 90.0F;
            lastRadius = radius;
        }
        pen.line(0.92F, MID, MID + 0.27F, MID);
    }

    private static void junction(Pen pen, int value) {
        boolean left = (value & 1) != 0;
        float side = left ? -1.0F : 1.0F;
        pen.line(0.0F, MID, 1.0F, MID).line(MID, MID, MID, MID + side * 0.5F);
        if ((value & 2) == 0) {
            float y = MID - side * 0.28F;
            pen.line(0.24F, y, 0.80F, y).line(0.62F, y - 0.13F, 0.80F, y).line(0.62F, y + 0.13F, 0.80F, y);
        } else {
            float to = MID + side * 0.42F;
            pen.line(0.78F, MID + side * 0.12F, 0.78F, to).line(0.65F, to - side * 0.15F, 0.78F, to).line(0.91F, to - side * 0.15F, 0.78F, to);
        }
    }

    private static void contact(Pen pen, boolean normallyClosed, boolean shut) {
        pen.leads(0.18F, 0.82F);
        pen.spot(0.24F, 0.07F).spot(0.76F, 0.07F);
        if (shut) {
            pen.line(0.24F, MID, 0.76F, MID);
        } else {
            pen.line(0.24F, MID, 0.72F, 0.20F);
        }
        if (normallyClosed) {
            pen.line(0.42F, 0.72F, 0.58F, 0.28F);
        }
    }

    private static void letter(Pen pen, char letter) {
        pen.line(0.0F, Dwarfish.TOP, 0.0F, Dwarfish.BOTTOM).line(1.0F, Dwarfish.TOP, 1.0F, Dwarfish.BOTTOM);
        for (float[] line : Dwarfish.lines(letter)) {
            pen.line(line[0], line[1], line[2], line[3]);
        }
    }

    /**
     * A forge rune: its leads, a frame, and inside the frame the rune as the Runeforge draws it, upright
     * whichever way the mark faces. The hilt has one lead, out, as a source does.
     */
    private static void rune(Pen pen, Mark mark) {
        if (RuneIndex.isHilt(mark)) {
            pen.line(0.82F, MID, 1.0F, MID);
        } else {
            pen.leads(0.18F, 0.82F);
        }
        Pen upright = new Pen(Facing.EAST);
        upright.line(0.18F, 0.18F, 0.82F, 0.18F).line(0.82F, 0.18F, 0.82F, 0.82F)
                .line(0.82F, 0.82F, 0.18F, 0.82F).line(0.18F, 0.82F, 0.18F, 0.18F);
        String id = RuneIndex.id(mark.value());
        java.util.Optional<com.efkrdnz.magical.forge.glyph.GlyphTemplate> glyph = id == null
                ? java.util.Optional.empty() : com.efkrdnz.magical.forge.glyph.ForgeGlyphLibrary.byId(id);
        if (glyph.isPresent()) {
            for (List<com.efkrdnz.magical.forge.glyph.GlyphPoint> stroke : glyph.get().strokes()) {
                for (int i = 1; i < stroke.size(); i++) {
                    com.efkrdnz.magical.forge.glyph.GlyphPoint a = stroke.get(i - 1);
                    com.efkrdnz.magical.forge.glyph.GlyphPoint b = stroke.get(i);
                    upright.line(inside(a.x()), inside(a.y()), inside(b.x()), inside(b.y()));
                }
            }
        } else {
            // A fused element has no glyph of its own: a ring for it.
            upright.ring(0.18F, 0.0F, 360.0F, ROUND);
        }
        pen.lines.addAll(upright.lines);
    }

    /** A glyph coordinate, 0 to 1 across the canvas, into the frame. */
    private static float inside(float canvas) {
        return 0.26F + 0.48F * Math.max(0.0F, Math.min(1.0F, canvas));
    }

    /** Draws facing east and turns what it draws. */
    private static final class Pen {
        private final List<float[]> lines = new ArrayList<>();
        private final int turns;

        private Pen(Facing facing) {
            this.turns = facing.ordinal();
        }

        private Pen line(float x0, float y0, float x1, float y1) {
            float[] line = {x0, y0, x1, y1};
            for (int i = 0; i < turns; i++) {
                line = new float[] {1.0F - line[1], line[0], 1.0F - line[3], line[2]};
            }
            lines.add(line);
            return this;
        }

        private void leads(float in, float out) {
            line(0.0F, MID, in, MID);
            line(out, MID, 1.0F, MID);
        }

        private void stubs(int arms, float from) {
            for (Facing way : Facing.values()) {
                if ((arms & way.bit()) != 0) {
                    line(MID + way.dx() * from, MID + way.dy() * from, MID + way.dx() * 0.5F, MID + way.dy() * 0.5F);
                }
            }
        }

        private void diamond(float width, float height) {
            line(MID - width, MID, MID, MID - height).line(MID, MID - height, MID + width, MID)
                    .line(MID + width, MID, MID, MID + height).line(MID, MID + height, MID - width, MID);
        }

        private Pen spot(float x, float radius) {
            return line(x - radius, MID, x, MID - radius).line(x, MID - radius, x + radius, MID)
                    .line(x + radius, MID, x, MID + radius).line(x, MID + radius, x - radius, MID);
        }

        private void ring(float radius, float from, float to, int segments) {
            for (int i = 0; i < segments; i++) {
                arm(from + (to - from) * i / segments, radius, from + (to - from) * (i + 1) / segments, radius);
            }
        }

        private void arm(float from, float fromRadius, float to, float toRadius) {
            double a = Math.toRadians(from);
            double b = Math.toRadians(to);
            line(MID + (float) Math.cos(a) * fromRadius, MID + (float) Math.sin(a) * fromRadius,
                    MID + (float) Math.cos(b) * toRadius, MID + (float) Math.sin(b) * toRadius);
        }
    }
}
