package com.efkrdnz.magical.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.client.screen.CodexLayout.Rect;
import com.efkrdnz.magical.magic.MagicContent;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The codex laid out on paper, so a collision fails here instead of in the game.
 *
 * <p>Written after a real one: growing the cast row from three keys to four put the fourth card
 * straight through the panel beside it and under a label, and nothing caught it because every
 * coordinate was a bare number inside a draw call. These assertions are the cheap half of what a
 * screenshot would have told me.
 *
 * <p>What this does <em>not</em> check is text: a label still has to fit the box it is drawn in,
 * and only a running font knows how wide a string is. The screen caps every drawn string to the
 * widths pinned here, which is what keeps that from turning back into a collision.
 */
class CodexLayoutTest {

    private static void assertDisjoint(List<Rect> rects) {
        for (int i = 0; i < rects.size(); i++) {
            for (int j = i + 1; j < rects.size(); j++) {
                Rect a = rects.get(i);
                Rect b = rects.get(j);
                assertTrue(!a.overlaps(b), a.name() + " overlaps " + b.name()
                        + ": " + describe(a) + " vs " + describe(b));
            }
        }
    }

    private static void assertInside(Rect outer, List<Rect> rects) {
        for (Rect rect : rects) {
            assertTrue(outer.contains(rect), rect.name() + " escapes " + outer.name() + ": "
                    + describe(rect) + " outside " + describe(outer));
        }
    }

    private static String describe(Rect r) {
        return "[" + r.x() + "," + r.y() + " .. " + r.right() + "," + r.bottom() + "]";
    }

    private static double centreX(Rect r) {
        return r.x() + r.w() / 2.0;
    }

    private static double centreY(Rect r) {
        return r.y() + r.h() / 2.0;
    }

    // ---- the frame ------------------------------------------------------------------------------

    @Test
    void theTopStripAndTheTabsAreDisjointAndSitAboveTheBody() {
        List<Rect> chrome = new ArrayList<>(ScreenChrome.headerRects());
        chrome.addAll(ScreenChrome.tabRects(CodexLayout.TAB_COUNT));
        assertDisjoint(chrome);
        for (Rect rect : ScreenChrome.headerRects()) {
            assertTrue(rect.bottom() <= ScreenChrome.DIVIDER_Y, rect.name() + " crosses the hairline");
        }
        for (Rect rect : ScreenChrome.tabRects(CodexLayout.TAB_COUNT)) {
            assertTrue(rect.y() > ScreenChrome.DIVIDER_Y && rect.bottom() <= ScreenChrome.BODY_Y,
                    rect.name() + " is not between the hairline and the body");
        }
        assertTrue(ScreenChrome.panel().contains(ScreenChrome.body()));
    }

    @Test
    void everyTabAnswersToItsCentreAndTheGapsToNothing() {
        for (int index = 0; index < CodexLayout.TAB_COUNT; index++) {
            Rect tab = ScreenChrome.tab(index);
            assertEquals(index, CodexLayout.tabAt(centreX(tab), centreY(tab)));
            assertEquals(-1, CodexLayout.tabAt(tab.right() + 0.5, centreY(tab)), "the gap after tab " + index);
        }
        assertEquals(-1, CodexLayout.tabAt(ScreenChrome.TAB_X + 1, ScreenChrome.BODY_Y + 1));
    }

    // ---- the Skills tab -------------------------------------------------------------------------

    @Test
    void theSkillsTabFitsTheBodyUnderTheTallestPyramid() {
        List<Rect> rects = CodexLayout.skillsTabRects(CodexLayout.PYRAMID_MAX_ROWS);
        assertDisjoint(rects);
        assertInside(ScreenChrome.body(), rects);
    }

    @Test
    void theSkillsTabFitsTheBodyUnderTheShortestPyramid() {
        List<Rect> rects = CodexLayout.skillsTabRects(1);
        assertDisjoint(rects);
        assertInside(ScreenChrome.body(), rects);
    }

    @Test
    void theMagicAndAuthorityTogglesSitLeftOfBelowOnItsRow() {
        Rect below = CodexLayout.belowToggle();
        Rect authority = CodexLayout.authorityToggle();
        for (boolean authorityShown : new boolean[] {true, false}) {
            Rect magic = CodexLayout.magicToggle(authorityShown);
            Rect label = CodexLayout.pyramidLabel(authorityShown);
            assertDisjoint(authorityShown ? List.of(magic, authority, below, label) : List.of(magic, below, label));
            assertEquals(below.y(), magic.y());
            assertTrue(magic.right() < (authorityShown ? authority.x() : below.x()), "Magic sits left of its neighbour");
            assertTrue(label.w() > 0, "the label keeps some of the row");
        }
        assertEquals(below.y(), authority.y());
        assertTrue(authority.right() < below.x(), "Authority sits left of Below");
        assertEquals(CodexLayout.LEFT_X + CodexLayout.LEFT_W, below.right(), "Below ends the column");
        // a single Magic or Authority row hit-tests like any other one-row view
        Rect only = CodexLayout.tierBlock(0, 1, true);
        assertEquals(0, CodexLayout.tierRowAt(1, true, centreX(only), centreY(only)));
    }

    @Test
    void openGrimoireSitsInTheDetailHeaderClearOfTheEmblem() {
        Rect button = CodexLayout.openGrimoireButton();
        assertInside(CodexLayout.detailHeader(), List.of(button));
        assertTrue(button.x() > CodexLayout.detailEmblem().right(), "the button clears the emblem");
    }

    @Test
    void theSkillListKeepsRowsEvenUnderSixTiers() {
        assertTrue(CodexLayout.visibleSkillRows(CodexLayout.PYRAMID_MAX_ROWS) >= 4,
                "six tiers leave the skill list fewer than four rows");
        assertTrue(CodexLayout.visibleSkillRows(1) > CodexLayout.visibleSkillRows(CodexLayout.PYRAMID_MAX_ROWS),
                "a short pyramid should give the list more rows, not the same");
    }

    @Test
    void everyTierBlockNestsInsideThePyramidAreaWhicheverWayItPoints() {
        for (int rows = 1; rows <= CodexLayout.PYRAMID_MAX_ROWS; rows++) {
            for (boolean below : new boolean[] {false, true}) {
                List<Rect> blocks = new ArrayList<>();
                for (int row = 0; row < rows; row++) {
                    blocks.add(CodexLayout.tierBlock(row, rows, below));
                }
                assertDisjoint(blocks);
                assertInside(CodexLayout.pyramidArea(), blocks);
                Rect list = CodexLayout.skillList(rows);
                for (Rect block : blocks) {
                    assertTrue(block.bottom() < list.y(), block.name() + " runs into the skill list with " + rows + " rows");
                    assertEquals(blocks.indexOf(block), CodexLayout.tierRowAt(rows, below, centreX(block), centreY(block)));
                }
            }
        }
    }

    @Test
    void theSkillRowsAnswerToTheirCentresAndTheGapsToNothing() {
        int rows = CodexLayout.PYRAMID_MAX_ROWS;
        for (int row = 0; row < CodexLayout.visibleSkillRows(rows); row++) {
            Rect rect = CodexLayout.skillRow(rows, row);
            assertEquals(row, CodexLayout.skillRowAt(rows, centreX(rect), centreY(rect)));
            assertEquals(-1, CodexLayout.skillRowAt(rows, centreX(rect), rect.bottom() + 0.5), "the gap under row " + row);
            assertTrue(rect.contains(CodexLayout.skillEmblem(rows, row)), "the emblem escapes row " + row);
            assertTrue(CodexLayout.skillList(rows).contains(rect), "row " + row + " escapes the list");
        }
        assertEquals(-1, CodexLayout.skillRowAt(rows, CodexLayout.RIGHT_X + 1, centreY(CodexLayout.skillRow(rows, 0))));
    }

    @Test
    void theFourthCastCardStaysInsideTheRightColumn() {
        // The exact regression. LOADOUT_SIZE went from three to four and the new card landed on
        // top of the list that used to own that space.
        Rect last = CodexLayout.card(MagicContent.LOADOUT_SIZE - 1);
        assertTrue(last.right() <= CodexLayout.RIGHT_X + CodexLayout.RIGHT_W,
                "the last cast card runs past the column at " + last.right());
        for (int slot = 0; slot < MagicContent.LOADOUT_SIZE; slot++) {
            Rect card = CodexLayout.card(slot);
            assertEquals(slot, CodexLayout.cardAt(centreX(card), centreY(card)));
            assertTrue(card.contains(CodexLayout.cardEmblem(slot)), "the emblem escapes card " + slot);
        }
        assertEquals(-1, CodexLayout.cardAt(CodexLayout.card(0).right() + 1, centreY(CodexLayout.card(0))));
    }

    @Test
    void theDetailHeaderAndItsScrollingContentShareTheInsetWithoutTouching() {
        Rect detail = CodexLayout.detail();
        assertTrue(detail.contains(CodexLayout.detailHeader()));
        assertTrue(detail.contains(CodexLayout.detailContent()));
        assertTrue(detail.contains(CodexLayout.detailScrollbar()));
        assertTrue(CodexLayout.detailHeader().contains(CodexLayout.detailEmblem()));
        assertTrue(!CodexLayout.detailHeader().overlaps(CodexLayout.detailContent()));
        assertTrue(!CodexLayout.detailContent().overlaps(CodexLayout.detailScrollbar()));
    }

    // ---- the Loadouts tab -----------------------------------------------------------------------

    @Test
    void theFirstTuningRowSitsInTheFirstViewportForEverySkill() {
        // the rows lead the content now, so no description can push them below the fold
        int viewport = CodexLayout.detailContent().h();
        for (com.efkrdnz.magical.magic.MagicSkillDefinition skill : com.efkrdnz.magical.magic.MagicContent.allSkills()) {
            assertTrue(CodexLayout.firstTuningRowBottom() <= viewport, skill.id() + " has its first row below the fold");
        }
    }

    @Test
    void theValueColumnIsClearOfThePlusAndInsideTheContent() {
        Rect plus = CodexLayout.tunePlus(0);
        Rect effect = CodexLayout.tuneEffect(0);
        assertTrue(effect.x() > plus.right(), "the value column touches the plus button");
        assertTrue(effect.right() <= CodexLayout.DETAIL_CONTENT_W, "the value column runs out of the content");
        assertTrue(CodexLayout.DETAIL_X + CodexLayout.DETAIL_CONTENT_DX + effect.right() <= CodexLayout.DETAIL_SCROLL_X,
                "the value column runs under the scrollbar");
        assertTrue(!CodexLayout.tuneMinus(0).overlaps(effect) && !plus.overlaps(CodexLayout.tuneMinus(0)));
    }

    @Test
    void theLoadoutsTabFitsTheBody() {
        List<Rect> rects = CodexLayout.loadoutsTabRects();
        assertDisjoint(rects);
        assertInside(ScreenChrome.body(), rects);
    }

    @Test
    void everyBindAndClearButtonSitsInsideItsOwnKeySlot() {
        // These are hit-tested separately from the panel they are painted on, so a stride change
        // could slide them onto the neighbouring slot and silently bind the wrong key.
        for (int slot = 0; slot < MagicContent.LOADOUT_SIZE; slot++) {
            Rect panel = CodexLayout.keySlot(slot);
            Rect bind = CodexLayout.bindButton(slot);
            Rect clear = CodexLayout.clearButton(slot);
            Rect emblem = CodexLayout.keySlotEmblem(slot);
            assertTrue(panel.contains(bind), "bind " + slot + " escapes its slot");
            assertTrue(panel.contains(clear), "clear " + slot + " escapes its slot");
            assertTrue(panel.contains(emblem), "the emblem escapes slot " + slot);
            assertDisjoint(List.of(bind, clear, emblem));
            assertEquals(slot, CodexLayout.keySlotAt(centreX(panel), centreY(panel)));
        }
        assertEquals(-1, CodexLayout.keySlotAt(centreX(CodexLayout.keySlot(0)), CodexLayout.keySlot(0).bottom() + 0.5));
    }

    @Test
    void theLoadoutWindowFitsAboveTheNewDeleteRow() {
        // VISIBLE_LOADOUTS drives the window height and the New/Delete row below it; raising it
        // without raising the body would push the rename row off the screen.
        Rect last = CodexLayout.loadoutRow(CodexLayout.VISIBLE_LOADOUTS - 1);
        assertTrue(last.bottom() <= CodexLayout.newButton().y(), "the loadout rows run into the New/Delete row");
        assertTrue(last.bottom() <= CodexLayout.loadoutList().bottom(), "the last row hangs out of the scroll area");
        assertTrue(CodexLayout.nameBox().bottom() <= ScreenChrome.body().bottom(), "the rename row falls off the body");
        assertTrue(CodexLayout.loadoutScrollbar().right() < CodexLayout.keySlot(0).x(), "the scrollbar runs into the key slots");
        for (int index = 0; index < CodexLayout.VISIBLE_LOADOUTS; index++) {
            Rect row = CodexLayout.loadoutRow(index);
            assertEquals(index, CodexLayout.loadoutRowAt(centreX(row), centreY(row)));
        }
    }

    // ---- the Passives tab -----------------------------------------------------------------------

    @Test
    void thePassivesTabFitsTheBody() {
        List<Rect> rects = CodexLayout.passivesTabRects();
        assertDisjoint(rects);
        assertInside(ScreenChrome.body(), rects);
        int firstTop = CodexLayout.LISTS_Y;
        Rect card = CodexLayout.curseCard(firstTop);
        assertTrue(card.contains(CodexLayout.dispelButton(firstTop)), "the dispel button escapes its curse card");
        int lastTop = firstTop + (CodexLayout.visibleCurseRows() - 1) * CodexLayout.CURSE_ROW_STRIDE;
        assertTrue(CodexLayout.cursesList().contains(CodexLayout.curseCard(lastTop)),
                "the last visible curse card escapes the curses list");
        assertTrue(CodexLayout.passivesList().h() >= CodexLayout.visiblePassiveRows() * CodexLayout.PASSIVE_ROW_H);

        // Both headings plus the cards under them have to fit, or a pact would push its own
        // lasting section off the bottom of a column that cannot be scrolled back into view.
        int withHeadings = 2 * CodexLayout.CURSE_HEADER_H + 2 * CodexLayout.CURSE_ROW_STRIDE;
        assertTrue(withHeadings <= CodexLayout.cursesList().h(),
                "a heading over each half leaves room for fewer than two curse cards");

        // Both columns scroll by a row COUNT while their rows have two different heights, so the
        // last row is only reachable because a heading is never taller than a card: a window of
        // visibleRows() rows starting at the maximum offset is then never taller than the same
        // number of cards, which fits by the two assertions below. Let a heading grow past a card
        // and the bottom of a long list scrolls out of reach with nothing to say so.
        assertTrue(CodexLayout.CURSE_HEADER_H <= CodexLayout.CURSE_ROW_STRIDE,
                "a curses heading is taller than a curse card, so the last row cannot be scrolled to");
        assertTrue(CodexLayout.PASSIVE_HEADER_H <= CodexLayout.PASSIVE_ROW_H,
                "a passives heading is taller than a passive row, so the last row cannot be scrolled to");
        assertTrue(CodexLayout.visibleCurseRows() * CodexLayout.CURSE_ROW_STRIDE <= CodexLayout.cursesList().h(),
                "a full window of curse cards does not fit the column it is counted against");
        assertTrue(CodexLayout.visiblePassiveRows() * CodexLayout.PASSIVE_ROW_H <= CodexLayout.passivesList().h(),
                "a full window of passive rows does not fit the column it is counted against");
    }

    // ---- the Classes tab ------------------------------------------------------------------------

    @Test
    void theClassesTabFitsTheBodyWithEveryRootOwned() {
        List<Rect> rects = CodexLayout.classesTabRects(CodexLayout.CLASS_MAX_ROWS);
        assertDisjoint(rects);
        assertInside(ScreenChrome.body(), rects);
        List<Rect> empty = CodexLayout.emptyClassesRects();
        assertDisjoint(empty);
        assertInside(ScreenChrome.body(), empty);
        assertTrue(CodexLayout.emptyClasses().contains(CodexLayout.chooseClassButton()));
        for (int row = 0; row < CodexLayout.CLASS_MAX_ROWS; row++) {
            Rect rect = CodexLayout.classRow(row);
            assertEquals(row, CodexLayout.classRowAt(CodexLayout.CLASS_MAX_ROWS, centreX(rect), centreY(rect)));
        }
        assertEquals(-1, CodexLayout.classRowAt(CodexLayout.CLASS_MAX_ROWS, centreX(CodexLayout.classRow(0)), CodexLayout.classRow(0).bottom() + 0.5));
    }
}
