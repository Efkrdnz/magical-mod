package com.efkrdnz.magical.magic.kinesis.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.sound.Family;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class SoundPoseTest {
    private static final Vec3 POST = new Vec3(1.0D, -0.6D, 1.35D);
    private static final Vec3 OTHER_POST = new Vec3(-1.0D, -0.6D, 1.35D);
    private static final double REST = 0.5D;
    private static final SoundGesture[] ONE_HANDED = {SoundGesture.SNAP, SoundGesture.SLAP, SoundGesture.KNOCK, SoundGesture.FLICK, SoundGesture.PLUCK};

    private static SoundPose pose(SoundGesture gesture, float t) {
        return SoundPose.of(gesture, t, new SoundPose.Frame(POST, REST, gesture.total(), false), true);
    }

    @Test
    void everyFamilyHasItsOwnGesture() {
        Set<SoundGesture> all = new HashSet<>();
        for (Family family : Family.values()) {
            all.add(SoundGesture.of(family));
        }
        assertEquals(Family.values().length, all.size());
    }

    @Test
    void aGestureStartsAndEndsAtItsPost() {
        for (SoundGesture gesture : ONE_HANDED) {
            assertEquals(0.0D, pose(gesture, 0.0F).at().distanceTo(POST), 1.0E-6D, gesture + " began elsewhere");
            assertEquals(0.0D, pose(gesture, gesture.total()).at().distanceTo(POST), 1.0E-6D, gesture + " ended elsewhere");
            assertTrue(pose(gesture, gesture.lands() + 0.5F).at().distanceTo(POST) > 0.3D, gesture + " never left");
        }
        assertEquals(0.0D, pose(SoundGesture.NONE, 8.0F).at().distanceTo(POST), 1.0E-6D);
    }

    @Test
    void theFingersGoWhenTheSoundDoes() {
        SoundPose before = pose(SoundGesture.SNAP, 1.0F);
        SoundPose after = pose(SoundGesture.SNAP, 2.0F);
        assertNotEquals(before.joints(), after.joints());
        assertEquals(0.0D, before.tremble());
        assertTrue(after.tremble() > 0.0D, "it made a sound and did not ring");
    }

    @Test
    void theHandsAreMirroredAndKeepOffTheLens() {
        for (SoundGesture gesture : ONE_HANDED) {
            for (float t = 0.0F; t < 16.0F; t += 0.5F) {
                SoundPose right = pose(gesture, t);
                SoundPose left = SoundPose.of(gesture, t, new SoundPose.Frame(OTHER_POST, REST, gesture.total(), false), false);
                assertEquals(-right.at().x, left.at().x, 1.0E-9D, gesture + " is not mirrored");
                assertTrue(right.at().x > 0.0D);
                assertTrue(right.at().z > 0.7D, gesture + " came at the lens");
            }
        }
    }

    @Test
    void theyDrawApartRingAndMeet() {
        assertEquals(0.0D, SoundPose.draw(0.0F, POST, REST, true).at().distanceTo(POST), 1.0E-6D);
        SoundPose open = SoundPose.draw(Feedback.APART, POST, REST, true);
        assertTrue(open.at().distanceTo(SoundPose.ring(0.0F, REST, true).at()) < 0.12D, "it jumped as it began to ring");
        SoundPose met = SoundPose.clap(SoundGesture.CLAP.lands(), POST, REST, 1.0D, true);
        assertTrue(met.at().x < 0.12D, "they stopped " + met.at().x + " short");
        assertEquals(0.0D, SoundPose.clap(SoundGesture.CLAP.total(), POST, REST, 1.0D, true).at().distanceTo(POST), 1.0E-6D);
        assertTrue(SoundPose.ring(Feedback.BREAKS, REST, true).tremble() > SoundPose.ring(20.0F, REST, true).tremble());
    }
}
