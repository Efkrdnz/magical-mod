package com.efkrdnz.magical.magic.kinesis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.classes.MagicalClasses;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.PlayerMagicState;
import net.minecraft.SharedConstants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A wielder holds one rung of a path, whatever order the rungs arrive in, and its gestures come with it. */
class EsperLineTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static long rungsOwned(PlayerMagicState state) {
        return MagicContent.telekinesisRungs().stream().filter(rung -> state.hasUnlocked(rung.id())).count();
    }

    @Test
    void aHigherRungTakesTheLowerOnesPlaceInTheLoadout() {
        PlayerMagicState state = new PlayerMagicState();
        state.unlock(MagicContent.TELEKINESIS.id());
        state.equip(0, MagicContent.TELEKINESIS.id());
        assertTrue(state.unlock(MagicContent.TELEKINESIS_3.id()));
        assertTrue(state.hasUnlocked(MagicContent.TELEKINESIS_3.id()));
        assertFalse(state.hasUnlocked(MagicContent.TELEKINESIS.id()));
        assertEquals(MagicContent.TELEKINESIS_3.id(), state.equippedSkill(0), "the slot follows the climb");
        assertEquals(1, rungsOwned(state));
    }

    @Test
    void aLowerRungUnderAHigherOneChangesNothing() {
        PlayerMagicState state = new PlayerMagicState();
        state.unlock(MagicContent.TELEKINESIS_4.id());
        assertFalse(state.unlock(MagicContent.TELEKINESIS_2.id()));
        assertFalse(state.unlock(MagicContent.TELEKINESIS_4.id()));
        assertTrue(state.hasUnlocked(MagicContent.TELEKINESIS_4.id()));
        assertEquals(1, rungsOwned(state));
    }

    @Test
    void theGesturesOfTheRungOwnedAreUnlockedWithIt() {
        PlayerMagicState state = new PlayerMagicState();
        state.unlock(MagicContent.TELEKINESIS_2.id());
        for (MagicSkillDefinition mode : MagicContent.kinesisModeDefinitions(MagicContent.TELEKINESIS_2.id())) {
            assertTrue(state.hasUnlocked(mode.id()), mode.id() + " came without its rung");
        }
        assertTrue(state.hasUnlocked(MagicContent.TELEKINESIS_CLENCH.id()));
        assertFalse(state.hasUnlocked(MagicContent.TELEKINESIS_CLAP.id()), "Clap is Hundred Hands'");
        assertEquals(7, MagicContent.kinesisModeDefinitions(MagicContent.TELEKINESIS_2.id()).size());
        assertEquals(16, MagicContent.kinesisModeDefinitions(MagicContent.TELEKINESIS_5.id()).size());
    }

    @Test
    void noRungOpensAWheelAndEveryRungIsHeld() {
        for (MagicSkillDefinition rung : MagicContent.telekinesisRungs()) {
            assertTrue(MagicContent.wheelModes(rung.id()).isEmpty(), rung.id() + " still opens a wheel");
            assertTrue(MagicContent.isHeldKinesis(rung.id()), rung.id() + " does not tell the server its key is down");
        }
    }

    @Test
    void aSaveFromBeforeAGestureExistedIsGivenIt() {
        PlayerMagicState state = new PlayerMagicState();
        state.unlock(MagicContent.TELEKINESIS_3.id());
        state.removeSkill(MagicContent.TELEKINESIS_CLAP.id());
        assertFalse(state.hasUnlocked(MagicContent.TELEKINESIS_CLAP.id()));
        state.unlockClass(MagicalClasses.HUNDRED_HANDS);
        assertTrue(state.hasUnlocked(MagicContent.TELEKINESIS_CLAP.id()));
    }

    @Test
    void classesReGrantedInAnyOrderLeaveTheTopRung() {
        // Load re-grants every owned class in no particular order; the top rung must survive it.
        PlayerMagicState state = new PlayerMagicState();
        state.unlockClass(MagicalClasses.UNMOVED_MOVER);
        state.unlockClass(MagicalClasses.HUNDRED_HANDS);
        state.unlockClass(MagicalClasses.TELEKINETIC);
        assertTrue(state.hasUnlocked(MagicContent.TELEKINESIS_5.id()));
        assertEquals(1, rungsOwned(state));
        assertTrue(state.hasUnlocked(MagicContent.TELEKINESIS_LEVITATE.id()), "an extra stays with its rung's class");
        assertTrue(state.hasUnlocked(MagicContent.TELEKINESIS_GUARD.id()), "the Guard stance comes with its rung");
    }

    @Test
    void removingTheRungTakesItsGestures() {
        PlayerMagicState state = new PlayerMagicState();
        state.unlock(MagicContent.TELEKINESIS_3.id());
        assertTrue(state.removeSkill(MagicContent.TELEKINESIS_3.id()));
        for (MagicSkillDefinition mode : MagicContent.telekinesisModes()) {
            assertFalse(state.hasUnlocked(mode.id()), mode.id() + " outlived its rung");
        }
    }

    @Test
    void theOwnedRungIsReadBackByThePath() {
        PlayerMagicState state = new PlayerMagicState();
        assertEquals(-1, KinesisService.rung(state));
        state.unlock(MagicContent.TELEKINESIS_4.id());
        assertEquals(3, KinesisService.rung(state));
        ResourceLocation owned = state.ownedKinesisRung("telekinesis_clench");
        assertEquals(MagicContent.TELEKINESIS_4.id(), owned, "any id of the path names its rung");
    }

    @Test
    void noRewardRollTowerOrEnvyReachesTheLine() {
        for (ResourceLocation id : MagicContent.KINESIS_SKILLS) {
            MagicSkillDefinition skill = MagicContent.get(id);
            assertFalse(MagicContent.ALL_SKILLS.contains(id), id + " is in unlockall");
            assertFalse(MagicContent.envyMayAwaken(skill), id + " can be Envied");
            assertTrue(MagicContent.isClassRewardSkill(id) || MagicContent.isSubSkill(id),
                    id + " is neither a class reward nor a sub-skill, so a reward roll may reach it");
        }
    }
}
