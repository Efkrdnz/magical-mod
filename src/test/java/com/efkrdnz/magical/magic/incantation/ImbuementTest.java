package com.efkrdnz.magical.magic.incantation;

import static com.efkrdnz.magical.magic.incantation.ReciteFixtures.PLENTY;
import static com.efkrdnz.magical.magic.incantation.ReciteFixtures.id;
import static com.efkrdnz.magical.magic.incantation.ReciteFixtures.session;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * A staff holds no verses: it imbues every body a press makes. Its potency and spread and each socketed
 * modifier are stamped onto every body, in every frame, without drawing a card, so the deck reads as it
 * would bare-handed.
 */
class ImbuementTest {

    private static RecitePlan press(ReciteSession session, Imbuement imbuement) {
        return Reciter.recite(session, 1, PLENTY, 1.0D, new FixedWorld(), imbuement::stamp);
    }

    @Test
    void aSocketedModifierLandsOnEveryBody() {
        Imbuement imbuement = Imbuement.of(StaffTier.NETHERITE, List.of(id("weight")));
        RecitePlan plan = press(session("couplet", "needle", "needle"), imbuement);
        assertEquals(2, plan.root().bodies().size());
        double expected = 2.5D + StaffTier.NETHERITE.damage();
        for (ProjectilePlan body : plan.root().bodies()) {
            assertEquals(expected, body.stamped().damageAdd(), 1.0e-9, "weight and the staff's potency on each needle");
        }
    }

    @Test
    void anImbuementDrawsNothing() {
        ReciteSession bare = session("needle", "needle");
        ReciteSession imbued = session("needle", "needle");
        Reciter.recite(bare, 1, PLENTY, 1.0D, new FixedWorld());
        press(imbued, Imbuement.of(StaffTier.NETHERITE, List.of(id("weight"), id("haste"))));
        assertEquals(ReciteFixtures.unread(bare), ReciteFixtures.unread(imbued), "the deck moves as it would bare-handed");
    }

    @Test
    void noStaffIsNoChange() {
        RecitePlan plan = press(session("needle"), Imbuement.NONE);
        assertEquals(0.0D, plan.root().bodies().get(0).stamped().damageAdd(), 1.0e-9);
        assertEquals(0, Imbuement.NONE.extraBreath());
        assertEquals(1.0D, Imbuement.NONE.manaScale(), 1.0e-9);
        assertEquals(0, Imbuement.NONE.socketMana(VerseContent.CATALOGUE));
    }

    @Test
    void socketsCostTheirMana() {
        Imbuement imbuement = Imbuement.of(StaffTier.NETHERITE, List.of(id("weight"), id("haste")));
        assertEquals(VerseContent.CATALOGUE.get(id("weight")).mana() + VerseContent.CATALOGUE.get(id("haste")).mana(),
                imbuement.socketMana(VerseContent.CATALOGUE));
    }

    @Test
    void onlyPlainModifiersFitASocket() {
        assertTrue(ModifierVerses.socketable(id("weight")));
        assertTrue(ModifierVerses.socketable(id("seeker")));
        assertFalse(ModifierVerses.socketable(id("needle")), "a projectile is no imbuement");
        assertFalse(ModifierVerses.socketable(id("couplet")), "nor a multicast");
    }

    @Test
    void anUnsocketableIdIsIgnoredWhenStamping() {
        Imbuement imbuement = Imbuement.of(StaffTier.NETHERITE, List.of(id("needle")));
        RecitePlan plan = press(session("needle"), imbuement);
        assertEquals(StaffTier.NETHERITE.damage(), plan.root().bodies().get(0).stamped().damageAdd(), 1.0e-9);
        assertEquals(0, imbuement.socketMana(VerseContent.CATALOGUE));
    }
}
