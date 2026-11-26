package com.efkrdnz.magical.client.text;

import com.efkrdnz.magical.client.fx.primordial.BeforeNames;
import com.efkrdnz.magical.client.hud.MagicalClientConfig;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.visual.name.SkillNameStyle;
import com.efkrdnz.magical.magic.visual.name.SkillNames;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

/**
 * Every skill name a screen draws, lettered in its {@link SkillNameStyle}.
 *
 * <p>A skill with no style is drawn exactly as the site drew it before styles existed - the same
 * cut, the same colour, the same call - so converting a site changes nothing until a skill declares
 * a style. A styled one is a sequence with a style per letter, rebuilt every frame from the clock:
 * the name is cut to the width first, measured bold if the style is, and only the letters that are
 * left are styled, so a gradient always ends at the last letter shown.
 *
 * <p>While the watcher stands unnamed under Before's dome every name is drawn corrupted
 * ({@link BeforeNames#UNNAMED}), whatever style its skill declares.
 *
 * <p>The clock is wall time in ticks rather than the game's, so a name keeps moving on a paused
 * screen. Reduced motion holds every name on its first frame and never scrambles a letter.
 */
public final class SkillNameText {

    private SkillNameText() {}

    /** The skill's own style, or, while the watcher is unnamed under Before's dome, the corrupted one. */
    private static SkillNameStyle styleOf(MagicSkillDefinition skill) {
        return BeforeNames.unnamedHere() ? BeforeNames.UNNAMED : SkillNames.styleOf(skill);
    }

    /** The bare name, for a sentence that carries its own colour (a status line, a missing input). */
    public static MutableComponent plain(MagicSkillDefinition skill) {
        return Component.translatable(skill.nameKey());
    }

    /** A tooltip line: the name in {@code plainColor}, or lettered in its style at this frame. */
    public static MutableComponent line(MagicSkillDefinition skill, int plainColor) {
        SkillNameStyle style = styleOf(skill);
        if (style.plain()) {
            return plain(skill).withColor(plainColor);
        }
        int[] letters = plain(skill).getString().codePoints().toArray();
        float time = time();
        boolean scramble = scrambles();
        MutableComponent line = Component.empty();
        for (int i = 0; i < letters.length; i++) {
            line.append(Component.literal(Character.toString(letters[i])).withStyle(letter(style, i, letters.length, time, scramble)));
        }
        return line;
    }

    /** One line cut to {@code maxWidth}, without a shadow, the way every list in the mod draws a name. */
    public static void draw(GuiGraphics g, Font font, MagicSkillDefinition skill, int x, int y, int maxWidth, int plainColor) {
        SkillNameStyle style = styleOf(skill);
        String name = plain(skill).getString();
        if (style.plain()) {
            g.drawString(font, font.plainSubstrByWidth(name, maxWidth), x, y, plainColor, false);
            return;
        }
        String shown = font.getSplitter().plainHeadByWidth(name, maxWidth, Style.EMPTY.withBold(style.isBold()));
        if (style.kind() == SkillNameStyle.Kind.PRIMORDIAL) drawPrimordial(g, font, shown, style, x, y);
        else g.drawString(font, lettered(shown, style), x, y, plainColor, false);
    }

    /** Centred on {@code centreX} with vanilla's drop shadow, the way {@code drawCenteredString} draws. */
    public static void drawCentered(GuiGraphics g, Font font, MagicSkillDefinition skill, int centreX, int y, int plainColor) {
        SkillNameStyle style = styleOf(skill);
        if (style.plain()) {
            g.drawCenteredString(font, plain(skill), centreX, y, plainColor);
            return;
        }
        if (style.kind() == SkillNameStyle.Kind.PRIMORDIAL) {
            String name = plain(skill).getString();
            int width = font.width(Component.literal(name).withStyle(Style.EMPTY.withBold(true)));
            drawPrimordial(g, font, name, style, centreX - width / 2, y);
        } else g.drawCenteredString(font, lettered(plain(skill).getString(), style), centreX, y, plainColor);
    }

    /**
     * A translated sentence with the name as its one argument, cut to {@code maxWidth}, without a
     * shadow. The sentence is {@code color}; a styled name keeps its own letters inside it.
     */
    public static void drawSentence(GuiGraphics g, Font font, String key, MagicSkillDefinition skill, int x, int y, int maxWidth, int color) {
        SkillNameStyle style = styleOf(skill);
        if (style.plain()) {
            String sentence = Component.translatable(key, plain(skill).getString()).getString();
            g.drawString(font, font.plainSubstrByWidth(sentence, maxWidth), x, y, color, false);
            return;
        }
        Component sentence = Component.translatable(key, line(skill, color));
        g.drawString(font, Language.getInstance().getVisualOrder(font.substrByWidth(sentence, maxWidth)), x, y, color, false);
    }

    private static void drawPrimordial(GuiGraphics g, Font font, String name, SkillNameStyle style, int x, int y) {
        int[] letters = name.codePoints().toArray();
        float clock = time();
        boolean still = reducedMotion();
        int cursor = x;
        for (int i = 0; i < letters.length; i++) {
            Component glyph = Component.literal(Character.toString(letters[i])).withStyle(Style.EMPTY.withBold(true));
            if (!Character.isWhitespace(letters[i]) && !still) {
                int alpha = Math.round(style.echoAt(clock) * 255);
                g.drawString(font, glyph, cursor - 1, y + 1, alpha << 24 | style.secondary(), false);
                g.drawString(font, glyph, cursor + 1, y - 1, alpha << 24 | style.primary(), false);
            }
            g.pose().pushPose();
            if (!still) g.pose().translate(style.driftAt(i, clock, false), style.driftAt(i, clock, true), 0);
            g.drawString(font, glyph, cursor, y, 0xFF000000 | style.colorAt(i, letters.length, clock), false);
            g.pose().popPose();
            cursor += font.width(glyph);
        }
    }

    private static FormattedCharSequence lettered(String text, SkillNameStyle style) {
        int[] letters = text.codePoints().toArray();
        float time = time();
        boolean scramble = scrambles();
        return sink -> {
            for (int i = 0; i < letters.length; i++) {
                if (!sink.accept(i, letter(style, i, letters.length, time, scramble), letters[i])) {
                    return false;
                }
            }
            return true;
        };
    }

    private static Style letter(SkillNameStyle style, int index, int count, float time, boolean scramble) {
        return Style.EMPTY
                .withColor(style.colorAt(index, count, time))
                .withBold(style.isBold())
                .withObfuscated(scramble && style.scrambledAt(index, count, time));
    }

    private static float time() {
        return reducedMotion() ? 0.0F : (float) (Util.getMillis() / 50.0D);
    }

    private static boolean scrambles() {
        return !reducedMotion();
    }

    private static boolean reducedMotion() {
        return MagicalClientConfig.SPEC.isLoaded() && MagicalClientConfig.REDUCED_MOTION.get();
    }
}
