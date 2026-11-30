package com.efkrdnz.magical.battle;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.golem.GolemEntity;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.magic.MagicAttribute;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Battle Wand's two claims: what it sets on each other really fights, and golems lose their alliance. */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class BattleWandGameTests {
    private BattleWandGameTests() {}

    @GameTest(template = "unwaking_empty", timeoutTicks = 200, batch = "battle_wand_1")
    public static void twoHusksSetOnEachOtherFight(GameTestHelper helper) {
        ServerPlayer player = GameTestPlayers.survival(helper, new BlockPos(0, 1, 0), "battle-wand-test");
        Husk first = helper.spawn(EntityType.HUSK, new BlockPos(1, 1, 3));
        Husk second = helper.spawn(EntityType.HUSK, new BlockPos(3, 1, 3));
        float before = first.getHealth() + second.getHealth();
        Feuds.choose(player, first);
        helper.assertTrue(Feuds.chosen(player) == first, "the left click chose the first husk");
        helper.assertTrue(first.getHealth() + second.getHealth() == before, "choosing deals no damage");
        helper.assertTrue(Feuds.pit(player, second), "the right click set them on each other");
        helper.assertTrue(Feuds.feuding(first, second) && Feuds.feuding(second, first), "both ways");
        helper.succeedWhen(() -> {
            helper.assertTrue(first.getTarget() == second && second.getTarget() == first || !first.isAlive() || !second.isAlive(),
                    "each must hunt the other: " + first.getTarget() + " / " + second.getTarget());
            helper.assertTrue(first.getHealth() + second.getHealth() < before || !first.isAlive() || !second.isAlive(),
                    "and land blows");
        });
    }

    @GameTest(template = "unwaking_empty", timeoutTicks = 40, batch = "battle_wand_2")
    public static void golemsSetOnEachOtherAreNoLongerAllies(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = GameTestPlayers.survival(helper, new BlockPos(0, 1, 0), "battle-wand-golems-test");
        GolemEntity fire = GolemEntity.make(level, MagicAttribute.FIRE, 1, Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 1, 3))), 0.0F);
        GolemEntity water = GolemEntity.make(level, MagicAttribute.WATER, 1, Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 1, 3))), 0.0F);
        level.addFreshEntity(fire);
        level.addFreshEntity(water);
        helper.assertTrue(fire.isAlliedTo(water), "golems are allies before");
        Feuds.choose(player, fire);
        Feuds.pit(player, water);
        helper.assertTrue(!fire.isAlliedTo(water) && !water.isAlliedTo(fire), "and enemies after");
        helper.assertTrue(fire.getTarget() == water && water.getTarget() == fire, "each hunting the other");
        helper.succeed();
    }
}
