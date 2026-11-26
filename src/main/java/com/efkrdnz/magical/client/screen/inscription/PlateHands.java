package com.efkrdnz.magical.client.screen.inscription;

import static com.efkrdnz.magical.client.screen.inscription.InscriptionArt.ink;

import com.efkrdnz.magical.inscription.core.Design;
import com.efkrdnz.magical.inscription.core.Dwarfish;
import com.efkrdnz.magical.inscription.core.Facing;
import com.efkrdnz.magical.inscription.core.Mark;
import com.efkrdnz.magical.inscription.core.MarkKind;
import com.efkrdnz.magical.inscription.core.Part;
import com.efkrdnz.magical.inscription.core.PlateKind;
import com.efkrdnz.magical.inscription.core.Review;
import java.util.Set;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** What the mouse and the keys do to the plate itself: laying, scraping, writing, choosing and moving. */
final class PlateHands {
    private static final int SELECT_RGB = 0x8FD4FF;
    private static final float PROBLEM_WASH = 0.16F;

    private final TableBench bench;
    private final PlateView view;
    private final PlatePen pen = new PlatePen();
    private int ticks;
    private PlateStroke stroke;
    private int caret = -1;
    private Facing writing = Facing.EAST;
    /** The word has come to the edge of the plate: there is nowhere to write. */
    private boolean atEdge;
    private boolean pasting;
    /** The facing the next mark out of the palette is given. */
    private Facing facing = Facing.EAST;

    PlateHands(TableBench bench, PlateView view) {
        this.bench = bench;
        this.view = view;
    }

    // ------------------------------------------------------------------ the hand

    void take(int tool) {
        MarkKind kind = TableTools.kind(tool);
        caret = -1;
        pasting = false;
        pen.clear();
        bench.select(-1);
        if (tool == TableTools.PEN) {
            bench.takePen();
        } else {
            bench.hold(kind == null ? null : TableTools.fresh(kind, facing));
        }
    }

    /** Time for the pen: what it drew is laid once it has been up a moment. Says what was laid, if anything. */
    boolean tick() {
        ticks++;
        if (!bench.pen() || !pen.due(ticks)) {
            return false;
        }
        Design laid = pen.laid(bench.design());
        pen.clear();
        if (laid != null) {
            bench.edit(laid);
        }
        return laid != null;
    }

    /** What the pen reads, in words for the caption; nothing when it has drawn nothing. */
    String penReading() {
        if (!bench.pen() || !pen.pending()) {
            return "";
        }
        if (pen.drawing()) {
            return TableChrome.say(TableChrome.KEY + "pen.drawing");
        }
        if (pen.conduit()) {
            return TableChrome.say(TableChrome.KEY + "pen.conduit");
        }
        Mark mark = pen.mark();
        if (mark == null) {
            return TableChrome.say(TableChrome.KEY + "pen.nothing");
        }
        String name = TableChrome.describe(mark);
        return pen.choices() > 1 ? TableChrome.say(TableChrome.KEY + "pen.reads_one_of", name, pen.choice() + 1, pen.choices())
                : TableChrome.say(TableChrome.KEY + "pen.reads", name);
    }

    /** Gives up whatever is in hand. False when there was nothing. */
    boolean drop() {
        if (stroke != null) {
            stroke = null;
            return true;
        }
        if (pen.pending()) {
            pen.clear();
            return true;
        }
        if (caret >= 0 || pasting) {
            caret = -1;
            pasting = false;
            return true;
        }
        if (bench.hand() != null) {
            take(0);
            return true;
        }
        if (!bench.selection().isEmpty() || bench.cell() >= 0) {
            bench.selectAll(Set.of());
            bench.select(-1);
            return true;
        }
        return false;
    }

    boolean busy() {
        return stroke != null || pen.drawing();
    }

    boolean writes() {
        return caret >= 0 && bench.holds(MarkKind.LETTER);
    }

    void paste() {
        if (bench.clip() != null) {
            bench.hold(null);
            pasting = true;
        }
    }

    void forget() {
        pen.clear();
        stroke = null;
        caret = -1;
        pasting = false;
    }

    // ------------------------------------------------------------------ the mouse

    boolean press(double mx, double my, int button, boolean shift) {
        if (!view.over(mx, my)) {
            return false;
        }
        int at = view.at(mx, my);
        Design design = bench.design();
        if (bench.pen() && button == 0) {
            pen.down(view.columnAt(mx), view.rowAt(my));
            return true;
        }
        if (bench.pen() && button == 1 && pen.pending()) {
            pen.clear();
            return true;
        }
        if (button == 2) {
            stroke = new PlateStroke(PlateStroke.Kind.PAN, design, null, -1);
        } else if (button == 1 && pasting) {
            pasting = false;
        } else if (button == 1) {
            stroke = new PlateStroke(PlateStroke.Kind.SCRAPE, design, null, at);
        } else if (pasting) {
            pasting = false;
            bench.paste(bench.clip(), view.column(mx), view.row(my));
        } else if (at < 0) {
            bench.selectAll(Set.of());
            bench.select(-1);
        } else if (shift) {
            stroke = new PlateStroke(PlateStroke.Kind.SELECT, design, null, at);
        } else if (bench.hand() == null) {
            point(design, at);
        } else {
            lay(design, at);
        }
        return true;
    }

    private void point(Design design, int at) {
        if (design.at(at) == null) {
            bench.selectAll(Set.of());
            bench.select(-1);
            stroke = new PlateStroke(PlateStroke.Kind.SELECT, design, null, at);
            return;
        }
        if (!bench.selection().contains(at)) {
            bench.selectAll(Set.of(at));
        }
        bench.select(at);
        stroke = new PlateStroke(PlateStroke.Kind.MOVE, design, design.at(at), at);
    }

    private void lay(Design design, int at) {
        Mark hand = bench.hand();
        bench.select(-1);
        bench.selectAll(Set.of());
        if (hand.is(MarkKind.LETTER)) {
            caret = at;
            atEdge = false;
            writing = Facing.EAST;
            stroke = new PlateStroke(PlateStroke.Kind.PAN, design, hand, at);
            return;
        }
        PlateStroke.Kind kind = hand.is(MarkKind.CONDUIT) ? PlateStroke.Kind.CONDUIT
                : hand.is(MarkKind.CAPACITOR) ? PlateStroke.Kind.BATTERY : PlateStroke.Kind.LAY;
        stroke = new PlateStroke(kind, design, hand, at);
    }

    boolean drag(double mx, double my, double dx, double dy) {
        if (pen.drawing()) {
            pen.move(view.columnAt(mx), view.rowAt(my));
            return true;
        }
        if (stroke == null) {
            return false;
        }
        if (stroke.kind() == PlateStroke.Kind.PAN && stroke.start() < 0) {
            view.pan(dx, dy);
        } else {
            stroke.drag(view.column(mx), view.row(my));
            if (writes()) {
                writing = Math.abs(stroke.dy()) > Math.abs(stroke.dx()) ? Facing.SOUTH : Facing.EAST;
            }
        }
        return true;
    }

    boolean release() {
        if (pen.drawing()) {
            pen.up(ticks);
            return true;
        }
        if (stroke == null) {
            return false;
        }
        PlateStroke done = stroke;
        stroke = null;
        switch (done.kind()) {
            case PAN -> {
            }
            case SELECT -> bench.selectAll(done.box());
            case MOVE -> {
                if (done.dx() != 0 || done.dy() != 0) {
                    bench.moveSelection(done.dx(), done.dy());
                } else {
                    tapContact(done.start());
                }
            }
            default -> {
                if (done.kind() == PlateStroke.Kind.LAY || done.kind() == PlateStroke.Kind.BATTERY) {
                    facing = done.aimed().facing();
                    bench.hold(done.aimed());
                }
                bench.edit(done.preview());
                if (done.kind() == PlateStroke.Kind.LAY && bench.holds(MarkKind.CASTER)) {
                    bench.select(done.start());
                }
            }
        }
        return true;
    }

    /** During a run, a contact is pressed by clicking it. */
    private void tapContact(int at) {
        Part part = bench.run().started() ? bench.run().circuit().partAt(at) : null;
        if (part != null && part.kind() == MarkKind.CONTACT) {
            bench.run().press(part.trigger());
        }
    }

    void wheel(double mx, double my, int by, boolean zoom, int fit) {
        int at = view.at(mx, my);
        Mark under = bench.design().at(at);
        if (zoom) {
            view.zoom(by * 2, fit);
        } else if (bench.pen() && pen.pending()) {
            pen.wheel(-by);
        } else if (under != null) {
            bench.edit(bench.design().put(at, under.wheel(by)));
        } else if (bench.hand() != null) {
            bench.hold(bench.hand().wheel(by));
        }
    }

    // ------------------------------------------------------------------ the keys

    void turn(double mx, double my) {
        change(mx, my, mark -> mark.facing(mark.facing().turned()));
        facing = bench.hand() == null ? facing : bench.hand().facing();
    }

    void flip(double mx, double my) {
        change(mx, my, Mark::flipped);
    }

    private void change(double mx, double my, java.util.function.UnaryOperator<Mark> how) {
        int at = view.at(mx, my);
        Mark under = bench.design().at(at);
        if (under != null) {
            bench.edit(bench.design().put(at, how.apply(under)));
        } else if (bench.looked() != null) {
            bench.change(how.apply(bench.looked()));
        }
    }

    /** A letter cut where the word has come to. */
    boolean write(char typed) {
        char letter = Character.toUpperCase(typed);
        if (!writes()) {
            return false;
        }
        if (atEdge || typed != ' ' && !Dwarfish.has(letter)) {
            return true;
        }
        if (typed != ' ') {
            bench.hold(Mark.letter(letter));
            bench.edit(bench.design().put(caret, Mark.letter(letter)));
        }
        int next = bench.plate().beside(caret, writing);
        atEdge = next < 0;
        caret = atEdge ? caret : next;
        return true;
    }

    void back() {
        int before = bench.plate().beside(caret, writing.opposite());
        caret = atEdge || before < 0 ? caret : before;
        atEdge = false;
        if (bench.design().at(caret) != null && bench.design().at(caret).is(MarkKind.LETTER)) {
            bench.edit(bench.design().scrape(caret));
        }
    }

    // ------------------------------------------------------------------ what is seen

    /** The design as it would be if the stroke ended now. */
    Design seen() {
        return stroke == null ? bench.design() : stroke.preview();
    }

    void paint(GuiGraphics g, Font font, double mx, double my, int flashed, boolean blink, int rgb, int colour, float alpha) {
        Design design = seen();
        for (Review.Problem problem : bench.problems()) {
            view.wash(g, problem.cell(), problem.refused() ? InscriptionArt.RED : InscriptionArt.AMBER, PROBLEM_WASH * alpha);
        }
        for (int at : bench.selection()) {
            view.wash(g, at, SELECT_RGB, 0.18F * alpha);
        }
        boolean whole = stroke == null || design == bench.design();
        view.marks(g, font, design, whole ? bench.run() : null, colour, alpha, design.plate().cells());
        if (whole) {
            view.current(g, design, bench.run(), rgb, alpha);
        }
        hover(g, mx, my, rgb, alpha);
        if (bench.pen()) {
            penned(g, rgb, alpha);
        }
        if (bench.cell() >= 0) {
            view.edge(g, bench.cell(), InscriptionArt.GOLD, 0.9F * alpha);
        }
        if (flashed >= 0 && blink) {
            view.edge(g, flashed, InscriptionArt.BRIGHT, alpha);
            view.wash(g, flashed, InscriptionArt.BRIGHT, 0.22F * alpha);
        }
        if (caret >= 0 && writes() && blink) {
            g.fill(view.x(caret), view.y(caret) + view.cellSize() - 1, view.x(caret) + view.cellSize(), view.y(caret) + view.cellSize(),
                    ink(InscriptionArt.BRIGHT, alpha));
        }
    }

    private void hover(GuiGraphics g, double mx, double my, int rgb, float alpha) {
        int at = view.at(mx, my);
        if (pasting) {
            ghosts(g, view.column(mx), view.row(my), rgb, alpha);
        } else if (stroke != null && stroke.kind() == PlateStroke.Kind.SELECT) {
            stroke.box().forEach(cell -> view.wash(g, cell, SELECT_RGB, 0.12F * alpha));
        } else if (stroke != null && stroke.kind() == PlateStroke.Kind.MOVE) {
            moved(g, rgb, alpha);
        } else if (stroke == null && at >= 0) {
            view.edge(g, at, InscriptionArt.BRIGHT, 0.35F * alpha);
            if (bench.hand() != null && bench.design().at(at) == null && !bench.holds(MarkKind.LETTER)) {
                view.ghost(g, bench.hand(), at, rgb, 0.45F * alpha);
            }
        }
    }

    /** What the pen has drawn, and the mark it reads as where it would go. */
    private void penned(GuiGraphics g, int rgb, float alpha) {
        Mark mark = pen.drawing() ? null : pen.mark();
        int at = pen.cell(bench.plate());
        if (mark != null && at >= 0) {
            view.wash(g, at, InscriptionArt.GOLD, 0.12F * alpha);
            view.ghost(g, mark, at, rgb, 0.7F * alpha);
        } else if (!pen.drawing() && pen.conduit()) {
            Design laid = pen.laid(bench.design());
            for (int cell = 0; laid != null && cell < laid.plate().cells(); cell++) {
                if (laid.at(cell) != null && !laid.at(cell).equals(bench.design().at(cell))) {
                    view.ghost(g, laid.at(cell), cell, rgb, 0.7F * alpha);
                }
            }
        }
        float width = Math.max(1.0F, view.cellSize() * 0.07F);
        for (float[] stroke : pen.strokes()) {
            for (int i = 0; i + 3 < stroke.length; i += 2) {
                InscriptionArt.line(g, view.xAt(stroke[i]), view.yAt(stroke[i + 1]), view.xAt(stroke[i + 2]), view.yAt(stroke[i + 3]), width,
                        ink(InscriptionArt.GOLD, alpha * 0.9F));
            }
        }
    }

    private void ghosts(GuiGraphics g, int column, int row, int rgb, float alpha) {
        TableBench.Clip clip = bench.clip();
        PlateKind plate = bench.plate();
        for (int i = 0; i < clip.marks().length; i++) {
            int x = column + i % clip.width();
            int y = row + i / clip.width();
            if (clip.marks()[i] != null && plate.has(x, y)) {
                view.ghost(g, clip.marks()[i], plate.cell(x, y), rgb, 0.55F * alpha);
            }
        }
    }

    private void moved(GuiGraphics g, int rgb, float alpha) {
        if (stroke.dx() == 0 && stroke.dy() == 0) {
            return;
        }
        PlateKind plate = bench.plate();
        for (int at : bench.selection()) {
            int x = plate.x(at) + stroke.dx();
            int y = plate.y(at) + stroke.dy();
            if (plate.has(x, y)) {
                view.ghost(g, bench.design().at(at), plate.cell(x, y), rgb, 0.6F * alpha);
            }
        }
    }
}
