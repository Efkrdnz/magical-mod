package com.efkrdnz.magical.magic.blast;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.MagicAttribute;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * What only a live level can say about a blast: that it lands on a body through the real damage
 * path, that no destruction means no blocks whatever else the blast is, and that destruction breaks
 * the ground under it and never what may not be broken. Destructions are kept small, because a
 * crater does not know where a test's template ends and the next one's begins.
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class MagicExplosionGameTests {
    private MagicExplosionGameTests() {}

    @GameTest(template = "unwaking_empty", timeoutTicks = 60, batch = "magic_blast_1")
    public static void aBlastHurtsWhatItReachesAndSparesWhatItDoesNot(GameTestHelper helper) {
        Pig near = helper.spawn(EntityType.PIG, new BlockPos(1, 1, 2));
        Pig far = helper.spawn(EntityType.PIG, new BlockPos(4, 1, 4));
        near.setNoAi(true);
        far.setNoAi(true);
        float before = near.getHealth();
        Vec3 centre = helper.absoluteVec(new Vec3(1.5D, 1.5D, 2.5D));
        MagicExplosionService.explode(helper.getLevel(), centre, new BlastSpec(MagicAttribute.WATER, 6.0F, 2.0F, 0.0F, 1.0F), null);
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(near.getHealth() < before, "a body at the heart must be hurt: " + near.getHealth());
            helper.assertTrue(far.getHealth() == far.getMaxHealth(), "a body past the radius must not be: " + far.getHealth());
            helper.succeed();
        });
    }

    @GameTest(template = "unwaking_empty", timeoutTicks = 60, batch = "magic_blast_2")
    public static void noDestructionLeavesTheGroundWhereItIs(GameTestHelper helper) {
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.DIRT);
            }
        }
        Vec3 centre = helper.absoluteVec(new Vec3(2.5D, 2.2D, 2.5D));
        // A blast that looks enormous and hits hard, with no destruction at all.
        MagicExplosionService.explode(helper.getLevel(), centre, new BlastSpec(MagicAttribute.FIRE, 40.0F, 4.0F, 0.0F, 12.0F), null);
        helper.runAfterDelay(6, () -> {
            for (int x = 0; x < 5; x++) {
                for (int z = 0; z < 5; z++) {
                    helper.assertBlockPresent(Blocks.DIRT, new BlockPos(x, 1, z));
                }
            }
            helper.succeed();
        });
    }

    @GameTest(template = "unwaking_empty", timeoutTicks = 60, batch = "magic_blast_3")
    public static void destructionBreaksTheGroundAndNeverBedrock(GameTestHelper helper) {
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.DIRT);
            }
        }
        helper.setBlock(new BlockPos(2, 1, 3), Blocks.BEDROCK);
        Vec3 centre = helper.absoluteVec(new Vec3(2.5D, 2.2D, 2.5D));
        // Tiny on screen and harmless to bodies, and it still digs.
        MagicExplosionService.explode(helper.getLevel(), centre, new BlastSpec(MagicAttribute.ARCANE, 0.0F, 1.0F, 2.0F, 0.3F), null);
        helper.runAfterDelay(8, () -> {
            helper.assertBlockPresent(Blocks.AIR, new BlockPos(2, 1, 2));
            helper.assertBlockPresent(Blocks.BEDROCK, new BlockPos(2, 1, 3));
            helper.succeed();
        });
    }

    @GameTest(template = "unwaking_empty", timeoutTicks = 140, batch = "magic_blast_4")
    public static void aCollapseDrawsABodyInAndStrikesItAtTheSnap(GameTestHelper helper) {
        Pig pig = helper.spawn(EntityType.PIG, new BlockPos(4, 1, 2));
        // Not NoAI: a mob with no AI does not move by its own velocity, so nothing could draw it in.
        // A pig that cannot walk stays put on its own and is still thrown.
        pig.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0.0D);
        pig.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200.0D);
        pig.setHealth(200.0F);
        Vec3 centre = helper.absoluteVec(new Vec3(1.5D, 1.5D, 2.5D));
        BlastSpec spec = new BlastSpec(MagicAttribute.DARK, 20.0F, 4.0F, 0.0F, 1.0F);
        BlastTimeline t = BlastTimeline.of(spec);
        MagicExplosionService.explode(helper.getLevel(), centre, spec, null);
        double[] start = new double[1];
        float[] afterFront = new float[1];
        helper.runAfterDelay(t.collapseStart(), () -> {
            start[0] = pig.position().distanceTo(centre);
            afterFront[0] = pig.getHealth();
        });
        helper.runAfterDelay(t.snapAge() + 3, () -> {
            helper.assertTrue(pig.position().distanceTo(centre) < start[0] - 0.3D,
                    "the collapse must draw it in: " + start[0] + " -> " + pig.position().distanceTo(centre));
            helper.assertTrue(pig.getHealth() < afterFront[0], "the snap must strike it: " + afterFront[0] + " -> " + pig.getHealth());
            helper.succeed();
        });
    }

    @GameTest(template = "unwaking_empty", timeoutTicks = 60, batch = "magic_blast_5")
    public static void lightDoesNotReachBehindAWall(GameTestHelper helper) {
        for (int y = 1; y <= 3; y++) {
            for (int z = 0; z < 5; z++) {
                helper.setBlock(new BlockPos(2, y, z), Blocks.STONE);
            }
        }
        Pig hidden = helper.spawn(EntityType.PIG, new BlockPos(3, 1, 2));
        Pig open = helper.spawn(EntityType.PIG, new BlockPos(0, 1, 4));
        hidden.setNoAi(true);
        open.setNoAi(true);
        Vec3 centre = helper.absoluteVec(new Vec3(0.5D, 1.5D, 1.5D));
        MagicExplosionService.explode(helper.getLevel(), centre, new BlastSpec(MagicAttribute.DIVINE, 8.0F, 5.0F, 0.0F, 1.0F), null);
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(open.getHealth() < open.getMaxHealth(), "a body in the open must be struck");
            helper.assertTrue(hidden.getHealth() == hidden.getMaxHealth(), "a body behind stone must not be: " + hidden.getHealth());
            helper.succeed();
        });
    }
}
