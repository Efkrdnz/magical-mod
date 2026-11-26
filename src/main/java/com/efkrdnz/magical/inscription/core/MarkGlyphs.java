package com.efkrdnz.magical.inscription.core;

import com.efkrdnz.magical.forge.glyph.GlyphCategory;
import com.efkrdnz.magical.forge.glyph.GlyphNormalizer;
import com.efkrdnz.magical.forge.glyph.GlyphPoint;
import com.efkrdnz.magical.forge.glyph.GlyphRecognizer;
import com.efkrdnz.magical.forge.glyph.GlyphTemplate;
import com.efkrdnz.magical.forge.glyph.PointCloudMatcher;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Marks drawn by hand: what a drawing on the plate reads as, through the forge's own point-cloud
 * recogniser over a template for every mark in every way it can face. The templates are the marks' own
 * strokes without the leads that run to the cell's edges, so a mark is drawn the way the table draws it.
 *
 * <p>A conduit is not a symbol: a straight stroke lays one along the cells it crosses. A letter is typed.
 * Some marks look the same as others turned round (a source and an exhaust are the same fork); they are
 * all candidates and the one asked for first is the first in the palette. Pure.
 */
public final class MarkGlyphs {
    /** A drawing that reads as nothing better than this is not read at all. */
    public static final float LEAST_SCORE = 0.42F;
    /** How much longer than its ends are apart a stroke may be and still be straight. */
    public static final float STRAIGHT = 1.18F;
    private static final int CANDIDATES = 4;
    private static final float EDGE = 0.01F;

    /** The marks each template is of: more than one where marks draw the same turned round. */
    private static final Map<String, List<Mark>> MARKS = new LinkedHashMap<>();
    private static final List<GlyphTemplate> TEMPLATES = build();

    /** A mark a drawing might be, and how well it matches. */
    public record Candidate(Mark mark, float score) {
    }

    private MarkGlyphs() {
    }

    public static List<GlyphTemplate> templates() {
        return TEMPLATES;
    }

    /** The marks a template is of, the one first in the palette first. */
    public static List<Mark> marksOf(GlyphTemplate template) {
        return MARKS.get(template.id());
    }

    /** What a drawing reads as, best first, one candidate a mark, none that read worse than {@link #LEAST_SCORE}. */
    public static List<Candidate> read(List<float[]> strokes) {
        List<List<GlyphPoint>> points = points(strokes);
        if (points.isEmpty() || GlyphNormalizer.boundingSize(points) < GlyphRecognizer.TOO_SMALL_SIZE) {
            return List.of();
        }
        List<GlyphPoint> cloud = GlyphNormalizer.normalize(points);
        List<Candidate> all = new ArrayList<>();
        for (GlyphTemplate template : TEMPLATES) {
            float score = GlyphRecognizer.distanceToScore(PointCloudMatcher.distance(cloud, template.cloud()));
            if (score >= LEAST_SCORE) {
                for (Mark mark : MARKS.get(template.id())) {
                    all.add(new Candidate(mark, score));
                }
            }
        }
        all.sort(Comparator.comparingDouble((Candidate c) -> -c.score()));
        List<Candidate> best = new ArrayList<>();
        Set<Mark> seen = new HashSet<>();
        for (Candidate candidate : all) {
            if (seen.add(candidate.mark()) && best.size() < CANDIDATES) {
                best.add(candidate);
            }
        }
        return best;
    }

    /** Whether a stroke ({@code x y} pairs) is a line: its length is little more than the distance between its ends. */
    public static boolean straight(float[] stroke) {
        if (stroke.length < 4) {
            return false;
        }
        float length = 0.0F;
        for (int i = 2; i + 1 < stroke.length; i += 2) {
            length += (float) Math.hypot(stroke[i] - stroke[i - 2], stroke[i + 1] - stroke[i - 1]);
        }
        float chord = (float) Math.hypot(stroke[stroke.length - 2] - stroke[0], stroke[stroke.length - 1] - stroke[1]);
        return chord > 0.0F && length <= chord * STRAIGHT;
    }

    private static List<List<GlyphPoint>> points(List<float[]> strokes) {
        List<List<GlyphPoint>> out = new ArrayList<>();
        for (int s = 0; s < strokes.size(); s++) {
            float[] stroke = strokes.get(s);
            List<GlyphPoint> points = new ArrayList<>();
            for (int i = 0; i + 1 < stroke.length; i += 2) {
                points.add(new GlyphPoint(stroke[i], stroke[i + 1], s));
            }
            if (!points.isEmpty()) {
                out.add(points);
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ the templates

    private static List<GlyphTemplate> build() {
        List<GlyphTemplate> templates = new ArrayList<>();
        Map<String, String> shapes = new LinkedHashMap<>();
        for (MarkKind kind : MarkKind.values()) {
            if (kind == MarkKind.CONDUIT || kind == MarkKind.LETTER || kind == MarkKind.RUNE) {
                continue; // a rune is the forge's to make: no pen draws one
            }
            for (Mark mark : variants(kind)) {
                List<float[]> lines = kind == MarkKind.JUNCTION ? MarkStrokes.icon(mark) : body(MarkStrokes.icon(mark));
                String same = lines.isEmpty() ? null : shapes.get(shape(lines));
                if (same != null) {
                    MARKS.get(same).add(mark);
                    continue;
                }
                if (lines.isEmpty()) {
                    continue;
                }
                String id = kind.key() + "_" + mark.facing().name().toLowerCase(Locale.ROOT) + "_" + mark.value() + (mark.flag() ? "_nc" : "");
                List<List<GlyphPoint>> strokes = new ArrayList<>();
                for (float[] line : lines) {
                    strokes.add(List.of(new GlyphPoint(line[0], line[1], 0), new GlyphPoint(line[2], line[3], 0)));
                }
                MARKS.put(id, new ArrayList<>(List.of(mark)));
                shapes.put(shape(lines), id);
                templates.add(GlyphTemplate.of(id, GlyphCategory.MODIFIER, LEAST_SCORE, strokes));
            }
        }
        MARKS.replaceAll((id, marks) -> List.copyOf(marks));
        return List.copyOf(templates);
    }

    /** Every way a kind looks different: its facings, and a junction's sides, a gap's control, a contact's sense. */
    private static List<Mark> variants(MarkKind kind) {
        List<Mark> marks = new ArrayList<>();
        for (Facing facing : Facing.values()) {
            switch (kind) {
                case JUNCTION -> {
                    for (int value = 0; value < 4; value++) {
                        marks.add(Mark.of(kind, facing, value));
                    }
                }
                case GAP -> {
                    marks.add(Mark.of(kind, facing, 0));
                    marks.add(Mark.of(kind, facing, 1));
                }
                case CONTACT -> {
                    marks.add(Mark.contact(Trigger.of(0), false, facing));
                    marks.add(Mark.contact(Trigger.of(0), true, facing));
                }
                default -> marks.add(Mark.of(kind, facing, kind == MarkKind.CAPACITOR || kind == MarkKind.CASTER ? 1 : kind.least()));
            }
        }
        return marks;
    }

    /** The lines of a mark that are its body: not the leads that run out to the edge of its cell. */
    private static List<float[]> body(List<float[]> lines) {
        List<float[]> kept = new ArrayList<>();
        for (float[] line : lines) {
            if (!edge(line[0], line[1]) && !edge(line[2], line[3])) {
                kept.add(line);
            }
        }
        return kept;
    }

    private static boolean edge(float x, float y) {
        return x <= EDGE || y <= EDGE || x >= 1.0F - EDGE || y >= 1.0F - EDGE;
    }

    /** The lines as a set, either way round, rounded: two marks that draw the same are one template. */
    private static String shape(List<float[]> lines) {
        List<String> parts = new ArrayList<>();
        for (float[] line : lines) {
            String a = Math.round(line[0] * 50) + "," + Math.round(line[1] * 50);
            String b = Math.round(line[2] * 50) + "," + Math.round(line[3] * 50);
            parts.add(a.compareTo(b) < 0 ? a + "-" + b : b + "-" + a);
        }
        parts.sort(null);
        return String.join(";", parts);
    }
}
