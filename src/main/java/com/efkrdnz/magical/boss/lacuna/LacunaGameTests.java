package com.efkrdnz.magical.boss.lacuna;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.golem.GolemEntity;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalBlocks;
import com.efkrdnz.magical.registry.MagicalEntities;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Lacuna's arena, the Lacuna, and the pillars it drops, in a live level. */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class LacunaGameTests {
    private static final String TEMPLATE = "unwaking_empty";

    private LacunaGameTests() {}

    @GameTest(template = TEMPLATE, timeoutTicks = 140, batch = "lacuna_globe_1")
    public static void anArenaHoldsWhatIsInItAndGivesEverythingBack(GameTestHelper helper) {
        // The template is empty air over the world's own floor, so the arena stands on that floor.
        BlockPos ground = BlockPos.containing(GameTestPlayers.onFloor(helper, new BlockPos(2, 2, 2))).below();
        GlobeShape shape = new GlobeShape(GlobeShape.SMALLEST);
        BlockPos centre = ground.above(-shape.floorOffset());
        // The template is five blocks a side and the smallest arena nine across, so only the shell
        // cells inside the template are looked at; the rest lie in the padding round it.
        Map<BlockPos, BlockState> shellBefore = new HashMap<>();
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
        BlockState floorBefore = helper.getLevel().getBlockState(ground);
        Husk husk = helper.spawn(EntityType.HUSK, new BlockPos(2, 2, 2));
        husk.setNoAi(true);
        // Every test that makes a fake player first clears the level's leftover ones, and tests in
        // other batches start alongside this one; a player made a few ticks in is not cleared by them.
        ServerPlayer[] made = new ServerPlayer[1];
        LacunaGlobeEntity[] raised = new LacunaGlobeEntity[1];
        helper.runAtTickTime(3, () -> {
            made[0] = GameTestPlayers.another(helper, new BlockPos(2, 2, 2), "lacuna-globe-test");
            raised[0] = LacunaGlobeEntity.raise(helper.getLevel(), ground, GlobeShape.SMALLEST);
        });
        helper.runAtTickTime(3 + LacunaGlobeEntity.CLOUD_TICKS + 30, () -> {
            ServerPlayer player = made[0];
            LacunaGlobeEntity globe = raised[0];
            helper.assertTrue(globe.formed(), "the room was not made in time");
            helper.assertTrue(helper.getLevel().getBlockState(ground).is(MagicalBlocks.LACUNA_FLOOR.get()), "no floor");
            helper.assertTrue(!shellBefore.isEmpty(), "no shell cell falls in the template");
            shellBefore.keySet().forEach(at -> helper.assertTrue(helper.getLevel().getBlockState(at).is(MagicalBlocks.LACUNA_SHELL.get()), "no shell at " + at));
            helper.assertTrue(helper.getLevel().getBlockState(centre).isAir(), "the room was not emptied");
            helper.assertTrue(globe.holds(husk.getUUID()), "the husk is not held");
            helper.assertTrue(globe.holds(player.getUUID()), "the player is not held");
            helper.assertTrue(player.hasData(MagicalAttachments.LACUNA_RETURN), "nothing marks the player as held");
            globe.close();
            helper.assertTrue(helper.getLevel().getBlockState(ground) == floorBefore, "the floor's ground was not given back");
            shellBefore.forEach((at, state) -> helper.assertTrue(helper.getLevel().getBlockState(at) == state, "the shell's ground was not given back at " + at));
            helper.assertTrue(!player.hasData(MagicalAttachments.LACUNA_RETURN), "the mark outlived the arena");
            helper.assertTrue(!LacunaGlobeEntity.live().contains(globe), "the closed arena is still counted");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 260, batch = "lacuna_boss_1")
    public static void theLacunaLocksOnRaisesItsArenaPullsAGolemThroughAndCracksItWhenItFalls(GameTestHelper helper) {
        Vec3 floor = GameTestPlayers.onFloor(helper, new BlockPos(2, 2, 2));
        ServerPlayer[] made = new ServerPlayer[1];
        LacunaEntity[] boss = new LacunaEntity[1];
        GolemEntity[] pulled = new GolemEntity[1];
        helper.runAtTickTime(3, () -> {
            made[0] = GameTestPlayers.another(helper, new BlockPos(2, 2, 2), "lacuna-boss-test");
            LacunaEntity lacuna = MagicalEntities.LACUNA.get().create(helper.getLevel(), EntitySpawnReason.COMMAND);
            lacuna.setGlobeRadius(GlobeShape.SMALLEST);
            lacuna.setSummoner(made[0].getUUID());
            lacuna.setPos(floor.x + 3.0D, floor.y + 2.0D, floor.z);
            helper.getLevel().addFreshEntity(lacuna);
            boss[0] = lacuna;
        });
        helper.runAtTickTime(3 + LacunaEntity.LOCK_CAST / 2, () -> {
            helper.assertTrue(boss[0].seeking() && boss[0].casting(), "the Lacuna did not lock on and lift its arms");
            helper.assertTrue(boss[0].getTarget() == made[0], "it locked onto someone else");
        });
        int formed = 3 + LacunaEntity.LOCK_CAST + LacunaGlobeEntity.CLOUD_TICKS + 30;
        helper.runAtTickTime(formed, () -> {
            LacunaEntity lacuna = boss[0];
            LacunaGlobeEntity globe = lacuna.globe();
            helper.assertTrue(globe != null && globe.formed(), "the Lacuna raised no arena");
            helper.assertTrue(globe.holds(made[0].getUUID()), "the arena was not raised round the one it locked onto");
            helper.assertTrue(globe.holds(lacuna.position().add(0.0D, 0.5D, 0.0D)), "the Lacuna did not step into its arena");
            helper.assertTrue(!lacuna.hurtServer(helper.getLevel(), helper.getLevel().damageSources().fall(), 50.0F), "a fall hurt it");
            lacuna.force(LacunaPattern.Move.RIFT);
        });
        helper.runAtTickTime(formed + 4, () -> {
            List<GolemEntity> through = Bodies.of(helper.getLevel(), GolemEntity.class, boss[0].globe().getBoundingBox().inflate(8.0D),
                    g -> g.getTags().contains(LacunaGlobeEntity.WHOLE_TAG));
            helper.assertTrue(through.size() == 1, "no golem was pulled through the rift");
            pulled[0] = through.get(0);
            helper.assertTrue(!boss[0].hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(pulled[0]), 10.0F),
                    "what it pulled through turned on it");
            boss[0].kill(helper.getLevel());
            helper.assertTrue(boss[0].globe().ending(), "the arena did not start to crack");
        });
        helper.runAtTickTime(formed + 4 + Ending.LENGTH + 4, () -> {
            helper.assertTrue(boss[0].globe().isRemoved() && !LacunaGlobeEntity.live().contains(boss[0].globe()), "the arena outlived its Lacuna");
            helper.assertTrue(pulled[0].isRemoved(), "the golem outlived the arena");
            helper.assertTrue(!made[0].hasData(MagicalAttachments.LACUNA_RETURN), "the player is still marked as held");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "lacuna_boss_2")
    public static void aPillarCrushesWhatItLandsOnAndStands(GameTestHelper helper) {
        Husk husk = helper.spawn(EntityType.HUSK, new BlockPos(2, 2, 2));
        husk.setNoAi(true);
        // A husk with no AI hangs where it is put, so it is put on the floor.
        Vec3 floor = GameTestPlayers.onFloor(helper, new BlockPos(2, 2, 2));
        husk.setPos(floor.x, floor.y, floor.z);
        LacunaMonolithEntity pillar = LacunaMonolithEntity.drop(helper.getLevel(), floor.add(0.0D, 4.0D, 0.0D),
                Blocks.OBSIDIAN.defaultBlockState(), null);
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(pillar.landed() && pillar.isAlive(), "the pillar did not land and stand");
            helper.assertTrue(pillar.getBbHeight() > LacunaMonolithEntity.TALL - 0.1F, "the pillar is " + pillar.getBbHeight() + " tall");
            helper.assertTrue(husk.getHealth() < husk.getMaxHealth() - 8.0F || husk.isDeadOrDying(), "the pillar crushed nothing");
            helper.assertTrue(pillar.canBeCollidedWith(), "a standing pillar is no obstacle");
            pillar.discard();
            helper.succeed();
        });
    }
}
