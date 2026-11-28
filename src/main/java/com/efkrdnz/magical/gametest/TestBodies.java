package com.efkrdnz.magical.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;

/**
 * Which test a body belongs to. Game tests run side by side, and a test that sweeps bodies away by distance - its own
 * when it ends, or an earlier test's leftovers when it begins - also took the bodies of whatever test stood beside it,
 * which then failed for want of the body it was striking. A body a test stands up carries {@link #mark} and a sweep
 * takes only {@link #isOurs}, or leaves alone what {@link #isAnotherTests}.
 */
public final class TestBodies {
    private static final String PREFIX = "magical_test_";

    private TestBodies() {}

    /** The tag naming this test, by where it stands: no two tests running at once share an origin. */
    public static String mark(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        return PREFIX + origin.getX() + "_" + origin.getY() + "_" + origin.getZ();
    }

    /** Marks {@code body} as this test's and hands it back. */
    public static <T extends Entity> T claim(GameTestHelper helper, T body) {
        body.addTag(mark(helper));
        return body;
    }

    /** Whether {@code body} was stood up by this test. */
    public static boolean isOurs(GameTestHelper helper, Entity body) {
        return body.getTags().contains(mark(helper));
    }

    /** Whether {@code body} was stood up by some other test, so is not this one's to sweep away. */
    public static boolean isAnotherTests(GameTestHelper helper, Entity body) {
        String ours = mark(helper);
        return body.getTags().stream().anyMatch(tag -> tag.startsWith(PREFIX) && !tag.equals(ours));
    }
}
