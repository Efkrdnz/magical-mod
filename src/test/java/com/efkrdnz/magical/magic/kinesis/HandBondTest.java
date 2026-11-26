package com.efkrdnz.magical.magic.kinesis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.classes.MagicalClasses;
import com.efkrdnz.magical.magic.AuthorityContent;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.PlayerMagicState;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

final class HandBondTest {
    @Test
    void everyOneIsARealAuthorityAndItsSkillsAreHidden() {
        for (HandBond authority : HandBond.values()) {
            if (!authority.isAuthority()) {
                continue;
            }
            assertNotNull(AuthorityContent.get(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, authority.path())), authority.path());
            assertEquals(authority, HandBond.byPath(authority.path()));
            assertFalse(MagicContent.handSkills(authority).isEmpty(), authority + " has no skill");
            for (MagicSkillDefinition skill : MagicContent.handSkills(authority)) {
                assertTrue(MagicContent.SUB_SKILLS.contains(skill.id()) && MagicContent.isKinesis(skill.id()), skill.id().toString());
                assertEquals(HandBond.RUNG, skill.tier(), skill.id().toString());
            }
        }
        assertNull(HandBond.of(null));
        assertNull(HandBond.byPath("authority_of_mana"));
    }

    @Test
    void theSwordsWantBothHalvesAndNothingElse() {
        assertNull(HandBond.STEEL.path());
        assertFalse(HandStance.known(new HandBonds(0, null, -1)).contains(HandStance.SWORDHAND), "with no swords");
        assertFalse(HandStance.known(new HandBonds(-1, null, 3)).contains(HandStance.SWORDHAND), "with no hands");
        assertTrue(HandStance.known(new HandBonds(0, null, 0)).contains(HandStance.SWORDHAND));
        assertEquals(HandStance.SWORDHAND, HandStance.pick("SWORDHAND", new HandBonds(0, null, 0)));
        assertEquals(HandStance.BRAWL, HandStance.pick("SWORDHAND", new HandBonds(0, null, -1)));
        for (HandBond.Part part : HandBond.STEEL.parts()) {
            MagicSkillDefinition skill = MagicContent.get(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, part.skill()));
            assertNotNull(skill, part.skill());
            assertEquals(part.rung(), skill.tier(), part.skill());
            assertTrue(MagicContent.SUB_SKILLS.contains(skill.id()) && MagicContent.isKinesis(skill.id()), part.skill());
            assertTrue(new HandBonds(part.rung(), null, part.level()).has(part.skill()));
            assertFalse(new HandBonds(part.rung() - 1, null, part.level()).has(part.skill()));
            assertFalse(new HandBonds(part.rung(), null, part.level() - 1).has(part.skill()));
        }
    }

    @Test
    void aWielderMayHaveAnAuthorityAndTheSwordsAtOnce() {
        HandBonds both = new HandBonds(4, HandBond.SOUND, 3);
        assertTrue(HandStance.known(both).containsAll(List.of(HandStance.RESOUND, HandStance.SWORDHAND)));
        assertTrue(both.skills().containsAll(HandBond.SOUND.skills()) && both.skills().containsAll(HandBond.STEEL.skills()));
    }

    @Test
    void theSwordsComeAndGoWithTheClass() {
        PlayerMagicState state = new PlayerMagicState();
        state.unlock(MagicContent.TELEKINESIS.id());
        assertFalse(state.hasUnlocked(MagicContent.SWORDHAND_CUT.id()));
        state.unlockClass(MagicalClasses.SWORD_SUMMONER);
        assertTrue(state.hasUnlocked(MagicContent.SWORDHAND_CUT.id()), "the class came last");
        PlayerMagicState other = new PlayerMagicState();
        other.unlockClass(MagicalClasses.SWORD_SUMMONER);
        other.unlock(MagicContent.TELEKINESIS.id());
        assertTrue(other.hasUnlocked(MagicContent.SWORDHAND_CUT.id()), "the hands came last");
    }

    @Test
    void rendIsOnTheWheelOnlyWithTheLastRungAndSpace() {
        assertFalse(HandStance.known(HandBonds.of(4)).contains(HandStance.REND));
        assertFalse(HandStance.known(HandBonds.of(3, HandBond.SPACE)).contains(HandStance.REND));
        assertEquals(List.of(HandStance.BRAWL, HandStance.GUARD, HandStance.SKY, HandStance.REND), HandStance.known(HandBonds.of(4, HandBond.SPACE)));
        assertEquals(HandStance.REND, HandStance.pick("REND", HandBonds.of(4, HandBond.SPACE)));
        assertEquals(HandStance.GUARD, HandStance.pick("REND", HandBonds.of(4)));
    }

    @Test
    void reapIsOnTheWheelOnlyWithTheLastRungAndSoul() {
        assertFalse(HandStance.known(HandBonds.of(4, HandBond.SPACE)).contains(HandStance.REAP));
        assertFalse(HandStance.known(HandBonds.of(3, HandBond.SOUL)).contains(HandStance.REAP));
        assertEquals(List.of(HandStance.BRAWL, HandStance.GUARD, HandStance.SKY, HandStance.REAP), HandStance.known(HandBonds.of(4, HandBond.SOUL)));
        assertEquals(HandStance.GUARD, HandStance.pick("REAP", HandBonds.of(4, HandBond.SPACE)));
    }

    @Test
    void resoundIsOnTheWheelOnlyWithTheLastRungAndSound() {
        assertFalse(HandStance.known(HandBonds.of(4, HandBond.SOUL)).contains(HandStance.RESOUND));
        assertFalse(HandStance.known(HandBonds.of(3, HandBond.SOUND)).contains(HandStance.RESOUND));
        assertEquals(List.of(HandStance.BRAWL, HandStance.GUARD, HandStance.SKY, HandStance.RESOUND), HandStance.known(HandBonds.of(4, HandBond.SOUND)));
        assertEquals(HandStance.GUARD, HandStance.pick("RESOUND", HandBonds.of(4, HandBond.SOUL)));
    }

    @Test
    void puppeteerIsOnTheWheelOnlyWithTheLastRungAndMind() {
        assertFalse(HandStance.known(HandBonds.of(4, HandBond.SOUND)).contains(HandStance.PUPPETEER));
        assertFalse(HandStance.known(HandBonds.of(3, HandBond.MIND)).contains(HandStance.PUPPETEER));
        assertEquals(List.of(HandStance.BRAWL, HandStance.GUARD, HandStance.SKY, HandStance.PUPPETEER), HandStance.known(HandBonds.of(4, HandBond.MIND)));
        assertEquals(HandStance.GUARD, HandStance.pick("PUPPETEER", HandBonds.of(4, HandBond.SPACE)));
    }

    @Test
    void theSkillComesAndGoesWithEitherHalfAndKeepsItsTuning() {
        PlayerMagicState state = new PlayerMagicState();
        state.unlock(MagicContent.TELEKINESIS_5.id());
        assertFalse(state.hasUnlocked(MagicContent.REND_CRACK.id()), "the rung alone gives it");
        state.setAuthority(AuthorityContent.SPACE);
        assertTrue(state.hasUnlocked(MagicContent.REND_CRACK.id()), "the Authority did not bring it");
        state.clearAuthority();
        assertFalse(state.hasUnlocked(MagicContent.REND_CRACK.id()), "it outlived the Authority");
        assertNotNull(state.tuningFor(MagicContent.REND_CRACK.id()));
        state.setAuthority(AuthorityContent.SPACE);
        assertTrue(state.hasUnlocked(MagicContent.REND_CRACK.id()), "it did not come back");
        state.removeSkill(MagicContent.TELEKINESIS_5.id());
        assertFalse(state.hasUnlocked(MagicContent.REND_CRACK.id()), "it outlived the rung");
    }

    @Test
    void theAuthorityFirstAndThenTheRungIsTheSameAndALoadKeepsIt() {
        PlayerMagicState state = new PlayerMagicState();
        state.setAuthority(AuthorityContent.SPACE);
        state.unlock(MagicContent.TELEKINESIS_4.id());
        assertFalse(state.hasUnlocked(MagicContent.REND_CRACK.id()), "a lower rung gave it");
        state.unlock(MagicContent.TELEKINESIS_5.id());
        assertTrue(state.hasUnlocked(MagicContent.REND_CRACK.id()));
        PlayerMagicState loaded = PlayerMagicState.load(state.save());
        assertTrue(loaded.hasUnlocked(MagicContent.REND_CRACK.id()), "lost in a save");
    }
}
