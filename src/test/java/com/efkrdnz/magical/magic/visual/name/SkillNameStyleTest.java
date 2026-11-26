package com.efkrdnz.magical.magic.visual.name;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.visual.MagicVisualContent;
import com.efkrdnz.magical.magic.visual.Palette;
import com.efkrdnz.magical.magic.visual.VisualProfiles;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Every lettering a skill name can take, on exact values, used or not.
 *
 * <p>Only Gabriel declares a style today, so most of these kinds have no skill wearing them; they
 * are pinned anyway, because the first skill to declare one should get the lettering this test
 * describes and not whatever a later edit left behind. The two promises that matter to a player
 * are held for every declared style: it reads on the codex list in every frame it can take, and a
 * corruption never scrambles enough of a name to stop it being one.
 */
class SkillNameStyleTest {

    /** The codex list rows a name is drawn on: idle top and bottom, then hovered or selected. */
    private static final int[] CODEX_GROUNDS = {0x1E2737, 0x161E2C, 0x2A4A63, 0x1D3549};

    /** WCAG AA for body text. */
    private static final double READABLE = 4.5;

    /** Long enough for every name in the mod, and for a band or a gradient to have room to run. */
    private static final int LONGEST_NAME = 32;

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        MagicVisualContent.init();
    }

    @Test
    void plainHasNoColourOfItsOwnAndNeverMoves() {
        SkillNameStyle plain = SkillNameStyle.PLAIN;
        assertTrue(plain.plain());
        assertFalse(plain.animated());
        assertFalse(plain.isBold());
        assertEquals(0xFFFFFF, plain.signature());
        assertEquals(0, plain.scrambledCount(12));
        assertFalse(plain.scrambledAt(0, 12, 0.0F));
    }

    @Test
    void aSolidNameIsOneColourAndBoldOnlyWhereAsked() {
        SkillNameStyle gold = SkillNameStyle.solid(0xFFD700);
        assertFalse(gold.isBold(), "bold is asked for, never assumed");
        assertTrue(gold.bold().isBold());
        assertEquals(gold.kind(), gold.bold().kind(), "bold changes the weight and nothing else");
        assertEquals(0xFFD700, gold.bold().colorAt(0, 7, 0.0F));
        assertEquals(0xFFD700, gold.bold().colorAt(6, 7, 1234.5F));
        assertEquals(0xFFD700, gold.signature());
        assertFalse(gold.animated());
        assertEquals(0xFFD700, SkillNameStyle.solid(0xFFFFD700).primary(), "an alpha byte is not a colour");
    }

    @Test
    void aGradientRunsFromTheFirstLetterToTheLast() {
        SkillNameStyle gradient = SkillNameStyle.gradient(0xFF0000, 0x0000FF);
        assertEquals(0xFF0000, gradient.colorAt(0, 5, 0.0F));
        assertEquals(0x800080, gradient.colorAt(2, 5, 0.0F));
        assertEquals(0x0000FF, gradient.colorAt(4, 5, 0.0F));
        assertEquals(0xFF0000, gradient.colorAt(0, 1, 0.0F), "one letter is the first letter");
        assertEquals(0xFF0000, gradient.signature(), "chat writes it in its first colour");
        assertFalse(gradient.animated());
    }

    @Test
    void aCycleIsAPaleHueThatMovesAlongTheNameAndOverTime() {
        SkillNameStyle cycle = SkillNameStyle.cycle(40, 0.1F);
        assertEquals(0xFFB3B3, cycle.colorAt(0, 1, 0.0F), "a pale red at the start of the wheel");
        assertEquals(0xFFE0B3, cycle.colorAt(1, 5, 0.0F), "a tenth of a turn along for the next letter");
        assertEquals(0xD9FFB3, cycle.colorAt(0, 5, 10.0F), "a quarter of a turn on, a quarter of a period later");
        assertEquals(cycle.colorAt(0, 5, 0.0F), cycle.colorAt(0, 5, 40.0F), "one period is one turn");
        assertEquals(0xFFB3B3, cycle.signature(), "chat writes its first frame");
        assertTrue(cycle.animated());
    }

    @Test
    void aPulseBreathesOncePerPeriod() {
        SkillNameStyle pulse = SkillNameStyle.pulse(0x204060, 0xE0C0A0, 40);
        assertEquals(0x204060, pulse.colorAt(0, 5, 0.0F));
        assertEquals(0x808080, pulse.colorAt(0, 5, 10.0F));
        assertEquals(0xE0C0A0, pulse.colorAt(3, 5, 20.0F), "the whole name breathes together");
        assertEquals(0x204060, pulse.colorAt(0, 5, 40.0F));
        assertEquals(0x204060, pulse.signature());
        assertTrue(pulse.animated());
    }

    @Test
    void aSweepIsABandCrossingTheName() {
        SkillNameStyle sweep = SkillNameStyle.sweep(0x404040, 0xFFFFFF, 40, 1.0F);
        for (int letter = 0; letter < 5; letter++) {
            assertEquals(0x404040, sweep.colorAt(letter, 5, 0.0F), "the band starts off the name");
        }
        // Half a period on, the band is centred between the third and fourth letters.
        int[] halfway = {0x404040, 0x404040, 0xA0A0A0, 0xA0A0A0, 0x404040};
        for (int letter = 0; letter < 5; letter++) {
            assertEquals(halfway[letter], sweep.colorAt(letter, 5, 20.0F), "letter " + letter);
        }
        assertEquals(0x404040, sweep.signature());
        assertTrue(sweep.animated());
    }

    @Test
    void aCorruptionScramblesAnExactMinorityThatChangesEachPeriod() {
        SkillNameStyle corrupted = SkillNameStyle.corrupted(0xC0C0C0, 0xFF00FF, 10, 0.25F);
        assertEquals(3, corrupted.scrambledCount(12), "a quarter of twelve letters");
        String first = scrambled(corrupted, 12, 0.0F);
        assertEquals("101000000010", first);
        assertEquals(first, scrambled(corrupted, 12, 9.0F), "the set holds for the whole period");
        assertEquals("100001000100", scrambled(corrupted, 12, 10.0F), "and is a new one the next");
        assertEquals(0xFF00FF, corrupted.colorAt(0, 12, 0.0F), "a scrambled letter is the glitch colour");
        assertEquals(0xC0C0C0, corrupted.colorAt(1, 12, 0.0F), "the rest stay the name's");
        assertEquals(0xC0C0C0, corrupted.signature());
        assertTrue(corrupted.animated());
    }

    @Test
    void aCorruptionNeverScramblesMoreThanAThird() {
        assertEquals(SkillNameStyle.MAX_SCRAMBLED_SHARE, SkillNameStyle.corrupted(0, 0, 10, 0.9F).rate(),
                "a share past a third is clamped where the style is made");
        for (float share : new float[] {0.1F, 0.25F, 1.0F / 3.0F, 0.9F}) {
            SkillNameStyle corrupted = SkillNameStyle.corrupted(0xC0C0C0, 0xFF00FF, 7, share);
            for (int count = 0; count <= 40; count++) {
                int cap = count / 3;
                for (int tick = 0; tick < 7 * 30; tick += 7) {
                    int scrambled = scrambled(corrupted, count, tick).replace("0", "").length();
                    assertEquals(corrupted.scrambledCount(count), scrambled, "share " + share + ", " + count + " letters, tick " + tick);
                    assertTrue(scrambled <= cap, "share " + share + " scrambled " + scrambled + " of " + count);
                }
            }
        }
    }

    @Test
    void everyDeclaredNameReadsOnTheCodexListInEveryFrame() {
        List<SkillNameStyle> declared = new ArrayList<>();
        for (ResourceLocation id : MagicContent.orderedSkillIds()) {
            SkillNameStyle style = VisualProfiles.of(id).nameStyle();
            if (!style.plain()) {
                declared.add(style);
            }
        }
        assertEquals(java.util.Set.of(
                        SkillNameStyle.solid(0xFFD700).bold(),
                        SkillNameStyle.sweep(0xFFE08A, 0xFFFFFF, 50, 2.5F).bold(),
                        SkillNameStyle.corrupted(0xC9A6FF, 0xC4B0FF, 5, 0.25F),
                        SkillNameStyle.pulse(0xFFB347, 0x9ED8FF, 80).bold(),
                        SkillNameStyle.cycle(100, 0.06F).bold(),
                        SkillNameStyle.gradient(0xB7C9A6, 0xD8B994),
                        SkillNameStyle.sweep(0xDDB84A, 0xFFF1C2, 60, 2.0F).bold(),
                        SkillNameStyle.gradient(0xF2EDFF, 0xC9BEF5).bold(),
                        SkillNameStyle.primordial(0xD7B3D5, 0xBDD3F0, 103),
                        SkillNameStyle.primordial(0xB8E6BC, 0xA7D7E9, 122),
                        SkillNameStyle.primordial(0xFFE3A3, 0xD8D8CF, 141),
                        SkillNameStyle.primordial(0xBDD3F0, 0xD7B3D5, 160),
                        SkillNameStyle.primordial(0xA7D7E9, 0xB8E6BC, 179),
                        SkillNameStyle.primordial(0xD8D8CF, 0xFFE3A3, 198)),
                new java.util.HashSet<>(declared),
                "all Tier 5 and Primordial names have deliberate distinct styles");
        // The cycle is held too: its saturation is a promise about every hue on the wheel.
        declared.add(SkillNameStyle.cycle(40, 0.07F));
        for (SkillNameStyle style : declared) {
            assertReadsInEveryFrame(style);
        }
    }

    @Test
    void chatGivesAPlainSkillExactlyTheTranslatableItAlwaysGot() {
        MagicSkillDefinition starter = MagicContent.get(MagicContent.STARTER_SKILL);
        assertTrue(SkillNames.styleOf(starter).plain());
        assertEquals(Component.translatable(starter.nameKey()), SkillNames.chat(starter));
        assertEquals(Component.translatable(starter.nameKey()), SkillNames.chat(starter, SkillNameStyle.PLAIN));
    }

    @Test
    void chatWritesGabrielInGoldAndBold() {
        MutableComponent name = SkillNames.chat(MagicContent.GABRIEL);
        assertEquals(TextColor.fromRgb(0xFFD700), name.getStyle().getColor());
        assertTrue(name.getStyle().isBold());
        assertEquals(Component.translatable(MagicContent.GABRIEL.nameKey()).getString(), name.getString());
        assertEquals(SkillNames.LETTERED_TIER, MagicContent.GABRIEL.tier(), "the guard and the roster agree on the row");
    }

    @Test
    void chatBracketsACorruptionRatherThanScramblingTheNameForGood() {
        MagicSkillDefinition starter = MagicContent.get(MagicContent.STARTER_SKILL);
        MutableComponent name = SkillNames.chat(starter, SkillNameStyle.corrupted(0xC0C0C0, 0xFF00FF, 10, 0.25F));
        List<Component> parts = name.getSiblings();
        assertEquals(3, parts.size());
        assertTrue(parts.get(0).getStyle().isObfuscated());
        assertTrue(parts.get(2).getStyle().isObfuscated());
        assertFalse(parts.get(1).getStyle().isObfuscated(), "the name itself is never scrambled in a line that never redraws");
        assertEquals(TextColor.fromRgb(0xC0C0C0), parts.get(1).getStyle().getColor());
        assertNotEquals(name.getString(), Component.translatable(starter.nameKey()).getString());
    }

    private static void assertReadsInEveryFrame(SkillNameStyle style) {
        int period = Math.max(1, style.periodTicks());
        for (int count = 1; count <= LONGEST_NAME; count++) {
            for (int tick = 0; tick <= period; tick++) {
                for (int letter = 0; letter < count; letter++) {
                    int colour = style.colorAt(letter, count, tick);
                    for (int ground : CODEX_GROUNDS) {
                        double contrast = Palette.contrast(colour, ground);
                        assertTrue(contrast >= READABLE, style + ": letter " + letter + " of " + count + " at tick " + tick
                                + " is " + Integer.toHexString(colour) + ", " + contrast + ":1 on " + Integer.toHexString(ground));
                    }
                }
            }
        }
    }

    private static String scrambled(SkillNameStyle style, int count, float tick) {
        StringBuilder letters = new StringBuilder(count);
        for (int letter = 0; letter < count; letter++) {
            letters.append(style.scrambledAt(letter, count, tick) ? '1' : '0');
        }
        return letters.toString();
    }
}
