package com.efkrdnz.magical.magic.kinesis.puppet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.kinesis.puppet.LimbSwing.Kind;
import com.efkrdnz.magical.magic.kinesis.puppet.LimbSwing.Mode;
import org.junit.jupiter.api.Test;

class LimbSwingTest {
    @Test
    void partsAreKnownByTheirNames() {
        assertEquals(Kind.ARM, LimbSwing.kind("/left_arm"));
        assertEquals(Kind.LEG, LimbSwing.kind("/body/right_hind_leg"));
        assertEquals(Kind.WING, LimbSwing.kind("/body/left_wing"));
        assertEquals(Kind.TAIL, LimbSwing.kind("/tail"));
        assertEquals(Kind.OTHER, LimbSwing.kind("/body/armor_plate"), "armour is not an arm");
        assertEquals(-1, LimbSwing.side("/left_leg"));
        assertEquals(1, LimbSwing.side("/right_leg"));
        assertEquals(0, LimbSwing.side("/tail"));
    }

    @Test
    void legsGoInTurn() {
        float left = LimbSwing.phase("/left_leg");
        float right = LimbSwing.phase("/right_leg");
        assertEquals(Math.PI, right - left, 1.0E-6D);
        assertEquals(Math.PI * 0.5D, LimbSwing.phase("/left_hind_leg") - left, 1.0E-6D);
    }

    @Test
    void aWorkedBodyHasItsArmsUpOnTheStrings() {
        for (float age = 0.0F; age < 40.0F; age += 3.7F) {
            LimbSwing.Turn arm = LimbSwing.turn(Kind.ARM, -1, 0.0F, Mode.WORKED, age, 1.0F);
            float x = arm.x(0.0F);
            assertTrue(x < -1.9F, "an arm at " + age + " is not up: " + x);
            LimbSwing.Turn leg = LimbSwing.turn(Kind.LEG, 1, (float) Math.PI, Mode.WORKED, age, 1.0F);
            assertTrue(leg.x(0.0F) <= 0.0F, "a knee never goes back");
        }
        // As it is taken up, nothing yet.
        assertEquals(0.0F, LimbSwing.turn(Kind.ARM, 1, 0.0F, Mode.WORKED, 5.0F, 0.0F).weight());
    }

    @Test
    void slackLetsGoOfItAndAHungBodyKicks() {
        assertEquals(0.0F, LimbSwing.turn(Kind.ARM, 1, 0.0F, Mode.SLACK, 5.0F, 1.0F).weight(), 1.0E-6F);
        float most = 0.0F;
        for (float age = 0.0F; age < 20.0F; age += 0.5F) {
            most = Math.max(most, Math.abs(LimbSwing.turn(Kind.LEG, 1, 0.0F, Mode.HUNG, age, 1.0F).x(0.0F)));
        }
        assertTrue(most > 0.6F, "a hung body hardly kicks");
        assertEquals(LimbSwing.Turn.NONE, LimbSwing.turn(Kind.OTHER, 1, 0.0F, Mode.JERKED, 1.0F, 0.5F));
    }
}
