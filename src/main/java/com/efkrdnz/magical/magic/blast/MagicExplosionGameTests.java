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
        MagicExplosionService.explode(helper.getLevel(), centre, new BlastSpec(MagicAttribute.ARCANE, 0.0F, 1.0F, 1.2F, 0.3F), null);
        helper.runAfterDelay(6, () -> {
            helper.assertBlockPresent(Blocks.AIR, new BlockPos(2, 1, 2));
            helper.assertBlockPresent(Blocks.BEDROCK, new BlockPos(2, 1, 3));
            helper.succeed();
        });
    }
}
