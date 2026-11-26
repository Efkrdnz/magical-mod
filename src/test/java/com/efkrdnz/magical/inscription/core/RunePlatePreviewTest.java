package com.efkrdnz.magical.inscription.core;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/**
 * Draws a forged blade's rune plate to a PNG, frame by frame, with the same strokes and colours the table
 * uses, for judging the runes without a client. Only when {@code RUNE_PREVIEW} names a folder:
 * {@code $env:RUNE_PREVIEW="build/runes"; .\gradlew.bat test --tests '*RunePlatePreviewTest'}.
 */
class RunePlatePreviewTest {
    private static final int CELL = 34;
    private static final int[] FRAMES = {0, 15, 30, 45, 60};
    private static final int PLATE = 0x3A3D44;
    private static final int GROOVE = 0x12161E;

    @Test
    void drawsTheRunesWhenAsked() throws IOException {
        String folder = System.getenv("RUNE_PREVIEW");
        if (folder == null || folder.isBlank()) {
            return;
        }
        Design laid = RuneLayout.lay(PlateKind.BLADE, "mythic", Optional.of("fire"), Optional.of("keen"),
                List.of("reach", "reach", "slash", "pierce", "thrust", "trigger"));
        Mark[] marks = new Mark[PlateKind.BLADE.cells()];
        for (int cell = 0; cell < marks.length; cell++) {
            marks[cell] = laid.at(cell);
        }
        // A sneak contact before the second reach, a caster after the trigger: the table's own marks among the runes.
        Design design = Design.of(PlateKind.BLADE, marks);
        PlateKind plate = design.plate();
        int width = plate.width() * CELL;
        int height = plate.height() * CELL;
        BufferedImage image = new BufferedImage(width, height * FRAMES.length + 4 * (FRAMES.length - 1), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0x0B0C10));
        g.fillRect(0, 0, image.getWidth(), image.getHeight());
        for (int frame = 0; frame < FRAMES.length; frame++) {
            int top = frame * (height + 4);
            for (int cell = 0; cell < plate.cells(); cell++) {
                int x = plate.x(cell) * CELL;
                int y = top + plate.y(cell) * CELL;
                if (plate.has(plate.x(cell), plate.y(cell))) {
                    g.setColor(new Color(PLATE));
                    g.fillRect(x, y, CELL, CELL);
                }
            }
            for (int cell = 0; cell < plate.cells(); cell++) {
                Mark mark = design.at(cell);
                if (mark == null) {
                    continue;
                }
                float x = plate.x(cell) * CELL;
                float y = top + plate.y(cell) * CELL;
                List<float[]> lines = MarkStrokes.of(design, cell, false);
                stroke(g, lines, x, y, CELL * 0.10F, GROOVE, 1.0F);
                if (mark.is(MarkKind.RUNE)) {
                    double t = FRAMES[frame];
                    int rgb = RuneGlow.colour(mark.value(), t, cell);
                    float breath = RuneGlow.breath(t, cell);
                    float strength = 0.85F * (0.75F + 0.25F * breath);
                    g.setColor(new Color(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, Math.round(40 * strength)));
                    g.fillRoundRect(Math.round(x + 2), Math.round(y + 2), CELL - 4, CELL - 4, 10, 10);
                    // As RuneArt.neon draws them: haze, glow, body, heart.
                    stroke(g, lines, x, y, CELL * 0.30F, rgb, 0.18F * strength);
                    stroke(g, lines, x, y, CELL * 0.17F, rgb, 0.40F * strength);
                    stroke(g, lines, x, y, CELL * 0.10F, RuneGlow.mix(rgb, 0xFFFFFF, 0.12F), strength);
                    stroke(g, lines, x, y, CELL * 0.045F, RuneGlow.mix(rgb, 0xFFFFFF, 0.75F), 0.9F * strength);
                    for (int mote = 0; mote < 2; mote++) {
                        double turn = RuneGlow.orbit(t, cell, mote) * Math.PI * 2.0D;
                        int mx = Math.round(x + CELL * (0.5F + 0.44F * (float) Math.cos(turn)));
                        int my = Math.round(y + CELL * (0.5F + 0.44F * (float) Math.sin(turn)));
                        int mixed = RuneGlow.mix(rgb, 0xFFFFFF, 0.5F);
                        g.setColor(new Color(mixed >> 16 & 0xFF, mixed >> 8 & 0xFF, mixed & 0xFF));
                        g.fillRect(mx - 2, my - 2, 4, 4);
                    }
                }
            }
        }
        g.dispose();
        File out = new File(folder, "rune-plate.png");
        out.getParentFile().mkdirs();
        ImageIO.write(image, "png", out);
        System.out.println("rune plate preview: " + out.getAbsolutePath());
    }

    private static void stroke(Graphics2D g, List<float[]> lines, float x, float y, float width, int rgb, float alpha) {
        g.setStroke(new BasicStroke(Math.max(1.0F, width), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, Math.max(0, Math.min(255, Math.round(alpha * 255)))));
        for (float[] line : lines) {
            g.draw(new Line2D.Float(x + line[0] * CELL, y + line[1] * CELL, x + line[2] * CELL, y + line[3] * CELL));
        }
    }
}
