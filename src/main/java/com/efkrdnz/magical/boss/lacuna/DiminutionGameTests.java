package com.efkrdnz.magical.boss.lacuna;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalBlocks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A body shrunk the way the Lacuna's globe shrinks it, in a live level. */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class DiminutionGameTests {
    private static final String TEMPLATE = "unwaking_empty";

    private DiminutionGameTests() {}

    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "lacuna_diminution_1")
    public static void aBodyShrinksWholeAndComesBackWhole(GameTestHelper helper) {
        Husk husk = helper.spawn(EntityType.HUSK, new BlockPos(2, 2, 2));
        husk.setNoAi(true);
        float height = husk.getBbHeight();
        double speed = husk.getAttributeValue(Attributes.MOVEMENT_SPEED);
        double gravity = husk.getAttributeValue(Attributes.GRAVITY);

        DiminutionService.apply(husk, Diminution.GLOBE);
        helper.assertTrue(Math.abs(husk.getBbHeight() - height * Diminution.GLOBE) < 1.0E-3, "the body is " + husk.getBbHeight() + " tall");
        helper.assertTrue(Math.abs(husk.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed * Diminution.GLOBE) < 1.0E-6, "its stride was not scaled");
        helper.assertTrue(Math.abs(husk.getAttributeValue(Attributes.GRAVITY) - gravity * Diminution.GLOBE) < 1.0E-6, "its gravity was not scaled");
        helper.assertTrue(Math.abs(DiminutionService.factor(husk) - Diminution.GLOBE) < 1.0E-9, "the factor does not read back");

        // A second factor replaces the first rather than stacking on it.
        DiminutionService.apply(husk, 0.5);
        helper.assertTrue(Math.abs(husk.getBbHeight() - height * 0.5) < 1.0E-3, "a second factor stacked on the first");

        DiminutionService.clear(husk);
        helper.assertTrue(Math.abs(husk.getBbHeight() - height) < 1.0E-3, "it did not come back whole");
        helper.assertTrue(Math.abs(husk.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed) < 1.0E-9, "its stride did not come back");
        helper.assertTrue(DiminutionService.factor(husk) == Diminution.WHOLE, "a whole body reads as shrunk");
        helper.succeed();
    }

    /**
     * A globe's whole life: it shuts and empties the room, shrinks a husk and a player in it, and on
     * closing gives the ground back and sets the player down whole where it took them.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "lacuna_globe_1")
    public static void aGlobeShrinksWhatItHoldsAndGivesEverythingBack(GameTestHelper helper) {
        // The template is empty air over the world's own floor, so the globe stands on that floor.
        BlockPos ground = BlockPos.containing(GameTestPlayers.onFloor(helper, new BlockPos(2, 2, 2))).below();
        GlobeShape shape = new GlobeShape(GlobeShape.SMALLEST);
        BlockPos centre = ground.above(-shape.floorOffset());
        BlockPos floorCell = ground;
        // The template is five blocks a side and the smallest globe is nine across, so only the
        // shell cells inside the template are looked at; the rest lie in the padding round it.
        java.util.Map<BlockPos, BlockState> shellBefore = new java.util.HashMap<>();
        for (int x = 0; x < 5; x++) {
            for (int y = 0; y < 5; y++) {
                for (int z = 0; z < 5; z++) {
                    BlockPos at = helper.absolutePos(new BlockPos(x, y, z));
                    BlockState state = helper.getLevel().getBlockState(at);
                    if (shape.at(at.getX() - centre.getX(), at.getY() - centre.getY(), at.getZ() - centre.getZ()) == GlobeShape.Cell.SHELL
                            && state.getDestroySpeed(helper.getLevel(), at) >= 0.0F) {
                        shellBefore.put(at, state);
                    }
                }
            }
        }
        BlockState floorBefore = helper.getLevel().getBlockState(floorCell);

        Husk husk = helper.spawn(EntityType.HUSK, new BlockPos(2, 2, 2));
        husk.setNoAi(true);
        // Every test that makes a fake player first clears the level's leftover ones, and tests in
        // other batches start alongside this one; a player made a few ticks in is not cleared by them.
        ServerPlayer[] made = new ServerPlayer[1];
        LacunaGlobeEntity[] raised = new LacunaGlobeEntity[1];
        helper.runAtTickTime(3, () -> {
            made[0] = GameTestPlayers.another(helper, new BlockPos(2, 2, 2), "lacuna-globe-test");
            raised[0] = LacunaGlobeEntity.raise(helper.getLevel(), ground, GlobeShape.SMALLEST, Diminution.GLOBE);
        });

        helper.runAtTickTime(70, () -> {
            ServerPlayer player = made[0];
            LacunaGlobeEntity globe = raised[0];
            helper.assertTrue(globe.formed(), "the room was not made in time");
            helper.assertTrue(helper.getLevel().getBlockState(floorCell).is(MagicalBlocks.LACUNA_FLOOR.get()), "no floor");
            helper.assertTrue(!shellBefore.isEmpty(), "no shell cell falls in the template");
            shellBefore.keySet().forEach(at -> helper.assertTrue(helper.getLevel().getBlockState(at).is(MagicalBlocks.LACUNA_SHELL.get()), "no shell at " + at));
            helper.assertTrue(helper.getLevel().getBlockState(centre).isAir(), "the room was not emptied");
            helper.assertTrue(Math.abs(DiminutionService.factor(husk) - Diminution.GLOBE) < 1.0E-4, "the husk is not shrunk");
            helper.assertTrue(Math.abs(DiminutionService.factor(player) - Diminution.GLOBE) < 1.0E-4, "the player is not shrunk");
            helper.assertTrue(player.hasData(MagicalAttachments.LACUNA_RETURN), "nothing remembers where the player was taken");
            globe.close();
            helper.assertTrue(helper.getLevel().getBlockState(floorCell) == floorBefore, "the floor's ground was not given back");
            shellBefore.forEach((at, state) -> helper.assertTrue(helper.getLevel().getBlockState(at) == state, "the shell's ground was not given back at " + at));
            helper.assertTrue(DiminutionService.factor(husk) == Diminution.WHOLE, "the husk was not set whole");
            helper.assertTrue(DiminutionService.factor(player) == Diminution.WHOLE, "the player was not set whole");
            helper.assertTrue(!player.hasData(MagicalAttachments.LACUNA_RETURN), "the return point outlived the globe");
            helper.assertTrue(!LacunaGlobeEntity.live().contains(globe), "the closed globe is still counted");
            helper.succeed();
        });
    }
}
