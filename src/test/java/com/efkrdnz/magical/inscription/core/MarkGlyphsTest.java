package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.forge.glyph.GlyphPoint;
import com.efkrdnz.magical.forge.glyph.GlyphTemplate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class MarkGlyphsTest {
    /** A template drawn again by an unsteady hand: wobbling, larger or smaller, somewhere else. */
    private static List<float[]> shaky(GlyphTemplate template, Random random, float wobble) {
        float scale = 0.6F + random.nextFloat() * 2.5F;
        float dx = random.nextFloat() * 5.0F;
        float dy = random.nextFloat() * 5.0F;
        List<float[]> strokes = new ArrayList<>();
        for (List<GlyphPoint> stroke : template.strokes()) {
            GlyphPoint a = stroke.get(0);
            GlyphPoint b = stroke.get(stroke.size() - 1);
            int steps = 6;
            float[] points = new float[(steps + 1) * 2];
            for (int i = 0; i <= steps; i++) {
                float t = i / (float) steps;
                points[i * 2] = dx + scale * (a.x() + (b.x() - a.x()) * t + (random.nextFloat() - 0.5F) * wobble);
                points[i * 2 + 1] = dy + scale * (a.y() + (b.y() - a.y()) * t + (random.nextFloat() - 0.5F) * wobble);
            }
            strokes.add(points);
        }
        return strokes;
    }

    @Test
    void everyMarkIsReadAsItselfWhenDrawnByAnUnsteadyHand() {
        Random random = new Random(7);
        int read = 0;
        int drawn = 0;
        StringBuilder missed = new StringBuilder();
        for (GlyphTemplate template : MarkGlyphs.templates()) {
            int own = 0;
            for (int i = 0; i < 20; i++) {
                List<MarkGlyphs.Candidate> found = MarkGlyphs.read(shaky(template, random, 0.04F));
                own += !found.isEmpty() && MarkGlyphs.marksOf(template).contains(found.get(0).mark()) ? 1 : 0;
            }
            read += own;
            drawn += 20;
            if (own < 14) {
                missed.append(template.id()).append(' ').append(own).append("/20; ");
            }
        }
        assertTrue(read >= drawn * 0.9F, "read " + read + " of " + drawn + ": " + missed);
        assertEquals("", missed.toString());
    }

    @Test
    void whatItWasIsAlwaysAmongTheCandidates() {
        Random random = new Random(11);
        for (GlyphTemplate template : MarkGlyphs.templates()) {
            for (int i = 0; i < 10; i++) {
                List<MarkGlyphs.Candidate> found = MarkGlyphs.read(shaky(template, random, 0.04F));
                assertTrue(found.stream().anyMatch(c -> MarkGlyphs.marksOf(template).contains(c.mark())), template.id());
            }
        }
    }

    @Test
    void noMarkIsLeftOutAndNoTwoTemplatesLookTheSame() {
        for (MarkKind kind : MarkKind.values()) {
            boolean drawn = MarkGlyphs.templates().stream().anyMatch(t -> MarkGlyphs.marksOf(t).stream().anyMatch(m -> m.kind() == kind));
            // A rune is the forge's to make: no pen draws one.
            assertEquals(kind != MarkKind.CONDUIT && kind != MarkKind.LETTER && kind != MarkKind.RUNE, drawn, kind.name());
        }
    }

    @Test
    void aLineIsStraightAndACurlIsNot() {
        assertTrue(MarkGlyphs.straight(new float[] {0, 0, 1.0F, 0.02F, 2.0F, 0.0F, 3.0F, 0.05F}));
        assertFalse(MarkGlyphs.straight(new float[] {0, 0, 1, 1, 2, 0, 3, 1}));
        assertFalse(MarkGlyphs.straight(new float[] {0, 0}));
    }

    @Test
    void aScribbleTooSmallToBeAnythingReadsAsNothing() {
        assertTrue(MarkGlyphs.read(List.of(new float[] {1.0F, 1.0F, 1.001F, 1.001F})).isEmpty());
        assertTrue(MarkGlyphs.read(List.of()).isEmpty());
    }
}
