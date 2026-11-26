package com.efkrdnz.magical.client.inscription;

import com.efkrdnz.magical.inscription.core.Circuit;
import com.efkrdnz.magical.inscription.core.Design;
import com.efkrdnz.magical.inscription.core.Flourish;
import com.efkrdnz.magical.inscription.core.MarkStrokes;
import java.util.ArrayList;
import java.util.List;

/** A design's lines where they lie on an item's picture. Made once for each item and picture. */
final class PlateMesh {
    /** One line: whose cell it is, where it goes from and to, in the picture's size. */
    record Line(int cell, float x0, float y0, float x1, float y1) {
    }

    private final Circuit circuit;
    private final PlatePlacement placement;
    private final List<Line> lines;
    private final List<Line> inlay;

    PlateMesh(Circuit circuit, Design cut, Flourish flourish, PlatePlacement placement) {
        this.circuit = circuit;
        this.placement = placement;
        List<Line> found = new ArrayList<>();
        for (int at = 0; at < cut.plate().cells(); at++) {
            if (placement == null || cut.at(at) == null || !placement.on(at)) {
                continue;
            }
            for (float[] stroke : MarkStrokes.of(cut, at, false)) {
                found.add(new Line(at, placement.x(at, stroke[0], stroke[1]), placement.y(at, stroke[0], stroke[1]),
                        placement.x(at, stroke[2], stroke[3]), placement.y(at, stroke[2], stroke[3])));
            }
        }
        this.lines = List.copyOf(found);
        List<Line> written = new ArrayList<>();
        for (Flourish.Line line : placement == null ? List.<Flourish.Line>of() : flourish.lay(cut).lines()) {
            if (placement.on(line.cell())) {
                int at = line.cell();
                written.add(new Line(at, placement.x(at, line.x0(), line.y0()), placement.y(at, line.x0(), line.y0()),
                        placement.x(at, line.x1(), line.y1()), placement.y(at, line.x1(), line.y1())));
            }
        }
        this.inlay = List.copyOf(written);
    }

    /** What is written along the edge: inlaid, and never lit. */
    List<Line> inlay() {
        return inlay;
    }

    Circuit circuit() {
        return circuit;
    }

    PlatePlacement placement() {
        return placement;
    }

    List<Line> lines() {
        return lines;
    }
}
