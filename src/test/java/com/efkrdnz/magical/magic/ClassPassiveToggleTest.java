package com.efkrdnz.magical.magic;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.classes.MagicalClasses;
import net.minecraft.SharedConstants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * A passive a class hands out can be switched off and stays off. Every class re-grants its rewards
 * on each load, and the client loads every sync, so a re-grant that cleared the checkbox put the
 * passive straight back on.
 */
class ClassPassiveToggleTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static ResourceLocation apprenticePassive() {
        return MagicPassiveContent.BELLOWS_RHYTHM.id();
    }

    @Test
    void aClassPassiveSwitchedOffStaysOffThroughASaveAndLoad() {
        PlayerMagicState state = new PlayerMagicState();
        state.unlockClass(MagicalClasses.APPRENTICE);
        assertTrue(state.isPassiveEnabled(apprenticePassive()), "the class grants it switched on");

        state.togglePassive(apprenticePassive());
        PlayerMagicState loaded = PlayerMagicState.load(state.save());

        assertTrue(loaded.hasPassive(apprenticePassive()), "the class still owns it");
        assertFalse(loaded.isPassiveEnabled(apprenticePassive()), "and the load did not switch it back on");
    }

    @Test
    void grantingAnOwnedPassiveAgainLeavesItsCheckboxAlone() {
        PlayerMagicState state = new PlayerMagicState();
        state.unlockPassive(MagicPassiveContent.MANA_SKIN.id());
        state.togglePassive(MagicPassiveContent.MANA_SKIN.id());

        assertFalse(state.unlockPassive(MagicPassiveContent.MANA_SKIN.id()), "it was already owned");
        assertFalse(state.isPassiveEnabled(MagicPassiveContent.MANA_SKIN.id()));
    }

    @Test
    void aSinSwitchedOffStaysOffThroughASaveAndLoad() {
        PlayerMagicState state = new PlayerMagicState();
        state.unlockPassive(MagicPassiveContent.SIN_WRATH.id());
        state.togglePassive(MagicPassiveContent.SIN_WRATH.id());

        PlayerMagicState loaded = PlayerMagicState.load(state.save());

        assertFalse(loaded.isPassiveEnabled(MagicPassiveContent.SIN_WRATH.id()));
        assertTrue(loaded.disabledPassives().contains(MagicPassiveContent.SIN_WRATH.id()),
                "the curse's dispel clock reads the disabled set, so the sin must still be in it");
    }
}
