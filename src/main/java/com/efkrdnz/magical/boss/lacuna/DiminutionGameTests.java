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

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "lacuna_boss_1")
    public static void theLacunaRaisesItsGlobeLetsInWholeThingsAndCracksItWhenItFalls(GameTestHelper helper) {
        BlockPos ground = BlockPos.containing(GameTestPlayers.onFloor(helper, new BlockPos(2, 2, 2))).below();
        ServerPlayer[] made = new ServerPlayer[1];
        LacunaEntity[] boss = new LacunaEntity[1];
        net.minecraft.world.entity.LivingEntity[] kaiju = new net.minecraft.world.entity.LivingEntity[1];
        helper.runAtTickTime(3, () -> {
            made[0] = GameTestPlayers.another(helper, new BlockPos(2, 2, 2), "lacuna-boss-test");
            LacunaEntity lacuna = com.efkrdnz.magical.registry.MagicalEntities.LACUNA.get().create(helper.getLevel(),
                    net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            lacuna.setGlobeRadius(GlobeShape.SMALLEST);
            lacuna.setPos(ground.getX() + 0.5D, ground.getY() + 1.0D, ground.getZ() + 0.5D);
            helper.getLevel().addFreshEntity(lacuna);
            boss[0] = lacuna;
        });
        helper.runAtTickTime(70, () -> {
            LacunaEntity lacuna = boss[0];
            LacunaGlobeEntity globe = lacuna.globe();
            helper.assertTrue(globe != null && globe.formed(), "the Lacuna raised no globe");
            helper.assertTrue(Math.abs(DiminutionService.factor(lacuna) - LacunaEntity.SIZE) < 1.0E-4, "the Lacuna is not its own size");
            helper.assertTrue(Math.abs(DiminutionService.factor(made[0]) - Diminution.GLOBE) < 1.0E-4, "the player is not shrunk");
            helper.assertTrue(!lacuna.hurtServer(helper.getLevel(), helper.getLevel().damageSources().fall(), 50.0F), "a fall hurt a hole in the world");
            lacuna.force(LacunaPattern.Move.KAIJU);
        });
        helper.runAtTickTime(74, () -> {
            java.util.List<net.minecraft.world.entity.monster.Husk> whole = com.efkrdnz.magical.magic.service.Bodies.of(helper.getLevel(),
                    net.minecraft.world.entity.monster.Husk.class, boss[0].globe().getBoundingBox().inflate(6.0D),
                    h -> h.getTags().contains(LacunaGlobeEntity.WHOLE_TAG));
            helper.assertTrue(whole.size() == 1, "no kaiju was let in");
            kaiju[0] = whole.get(0);
            helper.assertTrue(DiminutionService.factor(kaiju[0]) == Diminution.WHOLE, "the kaiju was shrunk");
            boss[0].kill(helper.getLevel());
            helper.assertTrue(boss[0].globe().ending(), "the globe did not start to crack");
        });
        helper.runAtTickTime(74 + Ending.LENGTH + 4, () -> {
            helper.assertTrue(boss[0].globe().isRemoved() && !LacunaGlobeEntity.live().contains(boss[0].globe()), "the globe outlived its Lacuna");
            helper.assertTrue(DiminutionService.factor(made[0]) == Diminution.WHOLE, "the player was not grown back");
            helper.assertTrue(kaiju[0].isRemoved(), "the kaiju outlived the globe");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "lacuna_boss_2")
    public static void aMonolithCrushesWhatItLandsOnAndStands(GameTestHelper helper) {
        Husk husk = helper.spawn(EntityType.HUSK, new BlockPos(2, 2, 2));
        husk.setNoAi(true);
        // A husk with no AI hangs where it is put, so it is put on the floor.
        net.minecraft.world.phys.Vec3 floor = GameTestPlayers.onFloor(helper, new BlockPos(2, 2, 2));
        husk.setPos(floor.x, floor.y, floor.z);
        net.minecraft.world.phys.Vec3 at = floor.add(0.0D, 3.5D, 0.0D);
        LacunaMonolithEntity monolith = LacunaMonolithEntity.drop(helper.getLevel(), at,
                net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState(), null);
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(monolith.landed() && monolith.isAlive(), "the monolith did not land and stand");
            helper.assertTrue(husk.getHealth() < husk.getMaxHealth() - LacunaMonolithEntity.CRUSH * 0.5F, "the monolith crushed nothing");
            helper.assertTrue(monolith.canBeCollidedWith(), "a standing monolith is no obstacle");
            monolith.discard();
            helper.succeed();
        });
    }
}
