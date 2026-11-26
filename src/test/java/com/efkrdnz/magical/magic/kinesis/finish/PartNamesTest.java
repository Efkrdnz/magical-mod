package com.efkrdnz.magical.magic.kinesis.finish;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A head is found by name, the plain word first. */
class PartNamesTest {
    @Test
    void aFaceGoesWithItsHeadWhereverItHangs() {
        for (String path : new String[] {"/head_parts/upper_mouth", "/beak", "/red_thing", "/left_ear", "/rightEar", "/nose", "/horn2", "/body/tusks"}) {
            assertTrue(PartNames.isFace(path), path);
        }
        for (String path : new String[] {"/right_rear_leg", "/gear", "/body", "/forearm", "/spear", "/head_parts/mane", "/head_parts"}) {
            assertFalse(PartNames.isFace(path), path);
        }
    }

    @Test
    void thePlainWordIsTheSurest() {
        assertEquals(0, PartNames.headTier("/head"));
        assertEquals(0, PartNames.headTier("/bone/body/Head/left_ear"));
        assertEquals(1, PartNames.headTier("/head_parts/neck"));
        assertEquals(1, PartNames.headTier("/bipedHead"));
        assertEquals(1, PartNames.headTier("/root/center_head"));
        assertEquals(2, PartNames.headTier("/body/Skull"));
        assertEquals(3, PartNames.headTier("/body/neck2"));
    }

    @Test
    void whatIsWornIsNotAHeadAndNeitherIsABody() {
        for (String path : new String[] {"/headwear", "/headband", "/forehead_gem", "/body", "/left_arm", "/cube", "/tentacle3", ""}) {
            assertEquals(PartNames.NO_HEAD, PartNames.headTier(path), path);
        }
    }

    @Test
    void limbsStayWholeAndArmourIsNotAnArm() {
        assertTrue(PartNames.isLimb("/right_arm"));
        assertTrue(PartNames.isLimb("/body/right_hind_leg"));
        assertTrue(PartNames.isLimb("/wing0"));
        assertFalse(PartNames.isLimb("/body"));
        assertFalse(PartNames.isLimb("/armor_body"));
        assertFalse(PartNames.isLimb("/torso/ribs"));
    }

    @Test
    void aSleeveGoesWithItsArm() {
        assertEquals("/left_arm", PartNames.limbOf("/left_arm/left_sleeve"));
        assertEquals("/body/right_wing", PartNames.limbOf("/body/right_wing/right_wing_tip"));
        assertEquals("/tail", PartNames.limbOf("/tail/real_tail"));
        assertEquals(null, PartNames.limbOf("/body/armor_body"));
    }

    @Test
    void whatStandsOutOfAHeadSaysNothingOfItsSize() {
        assertTrue(PartNames.isTrimming("/head/left_ear"));
        assertTrue(PartNames.isTrimming("/head/nose"));
        assertTrue(PartNames.isTrimming("/bone/body/head/right_tendril"));
        assertFalse(PartNames.isTrimming("/head"));
        assertFalse(PartNames.isTrimming("/head/real_head"));
    }
}
