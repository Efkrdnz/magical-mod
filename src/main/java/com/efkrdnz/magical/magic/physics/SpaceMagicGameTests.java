package com.efkrdnz.magical.magic.physics;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicDamageService;
import com.efkrdnz.magical.magic.SpaceAuthorityService;
import com.efkrdnz.magical.magic.SpaceRuleCategory;
import com.efkrdnz.magical.magic.SpaceRuleOperation;
import com.efkrdnz.magical.magic.SpaceTargetGroup;
import com.efkrdnz.magical.registry.MagicalAttachments;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Space laws acting on magic in a real level: a hit scaled by the laws round its target, whose
 * law reaches whose spell, a burning body smothered, a fireball put out or frozen where it flies,
 * and a cast refused before it is paid for. The table itself is {@code MagicPhysicsTest}.
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class SpaceMagicGameTests {
    private static final String TEMPLATE = "unwaking_empty";
    private static final BlockPos STAND = new BlockPos(2, 2, 2);
    private static final BlockPos VICTIM = new BlockPos(2, 2, 4);
    private static final float RADIUS = 6.0F;

    private SpaceMagicGameTests() {}

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "space_magic_1")
    public static void aVacuumForEveryoneButItsWriterPutsOutTheirFireAndNotTheWriters(GameTestHelper helper) {
        ServerPlayer mage = mage(helper);
        Zombie foe = husk(helper, VICTIM);
        Zombie other = husk(helper, VICTIM.east());
        helper.runAtTickTime(1, () -> {
            law(mage, SpaceRuleCategory.AIR_RESISTANCE, SpaceRuleOperation.VACUUM, SpaceTargetGroup.EVERYTHING_EXCEPT_USER);
            // Someone else's fire: nobody owns the source, so the law reaches it.
            MagicDamageService.hurt(foe, foe.damageSources().magic(), 6.0F, MagicContent.WILDFIRE.id());
            // The writer's own fire.
            MagicDamageService.hurt(other, mage.damageSources().indirectMagic(mage, mage), 6.0F, MagicContent.WILDFIRE.id());
        });
        helper.runAtTickTime(3, () -> {
            helper.assertTrue(foe.getHealth() == foe.getMaxHealth(), "a stranger's fire does nothing in the vacuum: " + foe.getHealth());
            helper.assertTrue(other.getHealth() < other.getMaxHealth(), "the writer's fire still burns: " + other.getHealth());
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "space_magic_2")
    public static void aVacuumForEverythingPutsOutTheWritersFireButNotTheirLight(GameTestHelper helper) {
        ServerPlayer mage = mage(helper);
        Zombie burnt = husk(helper, VICTIM);
        Zombie lit = husk(helper, VICTIM.east());
        helper.runAtTickTime(1, () -> {
            law(mage, SpaceRuleCategory.AIR_RESISTANCE, SpaceRuleOperation.VACUUM, SpaceTargetGroup.EVERYTHING);
            MagicDamageService.hurt(burnt, mage.damageSources().indirectMagic(mage, mage), 6.0F, MagicContent.WILDFIRE.id());
            MagicDamageService.hurt(lit, mage.damageSources().indirectMagic(mage, mage), 6.0F, MagicContent.CLEANSING_RAY.id());
            helper.assertTrue(SpaceMagic.refusesCast(mage, mage.getData(MagicalAttachments.MAGIC_STATE), MagicContent.WILDFIRE),
                    "a fire cast in a vacuum written for everything is refused before it is paid for");
            helper.assertFalse(SpaceMagic.refusesCast(mage, mage.getData(MagicalAttachments.MAGIC_STATE), MagicContent.CLEANSING_RAY),
                    "light is not");
        });
        helper.runAtTickTime(3, () -> {
            helper.assertTrue(burnt.getHealth() == burnt.getMaxHealth(), "Everything includes the writer: " + burnt.getHealth());
            helper.assertTrue(lit.getHealth() < lit.getMaxHealth(), "radiation crosses a vacuum: " + lit.getHealth());
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "space_magic_3")
    public static void theSunsHeatCannotReachABodyInAVacuumButTheBlackSunCan(GameTestHelper helper) {
        ServerPlayer mage = mage(helper);
        Zombie foe = husk(helper, VICTIM);
        helper.runAtTickTime(1, () -> {
            law(mage, SpaceRuleCategory.AIR_RESISTANCE, SpaceRuleOperation.VACUUM, SpaceTargetGroup.EVERYTHING_EXCEPT_USER);
            int noon = SpaceMagic.natures(MagicContent.DAWN.id(), "noon");
            int black = SpaceMagic.natures(MagicContent.DAWN.id(), "black_sun");
            helper.assertTrue(SpaceMagic.onBody(foe, null, noon) == 0.0D, "no air, no heat transfer");
            helper.assertTrue(SpaceMagic.onBody(foe, null, black) == 1.0D, "the Black Sun is not temperature");
            foe.igniteForSeconds(10.0F);
        });
        helper.runAtTickTime(12, () -> {
            helper.assertFalse(foe.isOnFire(), "a body cannot burn in air that is not there");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "space_magic_4")
    public static void aFireballGoesOutInAVacuumAndHangsInStasis(GameTestHelper helper) {
        ServerPlayer mage = mage(helper);
        Vec3 at = helper.absoluteVec(Vec3.atCenterOf(VICTIM).add(0.0D, 1.0D, 0.0D));
        SmallFireball[] balls = new SmallFireball[2];
        Vec3[] held = new Vec3[1];
        helper.runAtTickTime(1, () -> {
            law(mage, SpaceRuleCategory.TIME_FLOW, SpaceRuleOperation.STASIS_TIME, SpaceTargetGroup.PROJECTILES);
            balls[0] = new SmallFireball(helper.getLevel(), at.x, at.y, at.z, new Vec3(0.0D, 0.0D, 0.05D));
            helper.getLevel().addFreshEntity(balls[0]);
        });
        helper.runAtTickTime(4, () -> held[0] = balls[0].position());
        helper.runAtTickTime(8, () -> {
            helper.assertTrue(balls[0].isAlive() && balls[0].position().distanceTo(held[0]) < 1.0E-6D,
                    "a fireball in stasis hangs where it is");
            law(mage, SpaceRuleCategory.TIME_FLOW, SpaceRuleOperation.CLEAR_TIME_FLOW, SpaceTargetGroup.PROJECTILES);
            law(mage, SpaceRuleCategory.AIR_RESISTANCE, SpaceRuleOperation.VACUUM, SpaceTargetGroup.PROJECTILES);
            balls[1] = new SmallFireball(helper.getLevel(), at.x, at.y, at.z, new Vec3(0.0D, 0.0D, 0.05D));
            helper.getLevel().addFreshEntity(balls[1]);
        });
        helper.runAtTickTime(11, () -> {
            helper.assertFalse(balls[0].isAlive(), "and goes out the moment the air goes");
            helper.assertFalse(balls[1].isAlive(), "a fireball thrown into a vacuum goes out");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "space_magic_5")
    public static void aSealedBoundaryStopsMagicCrossingIt(GameTestHelper helper) {
        ServerPlayer mage = mage(helper);
        Zombie inside = husk(helper, VICTIM);
        helper.runAtTickTime(1, () -> {
            law(mage, SpaceRuleCategory.BOUNDARY, SpaceRuleOperation.SEAL_BOUNDARY, SpaceTargetGroup.EVERYTHING);
            Zombie outside = helper.spawnWithNoFreeWill(EntityType.HUSK,
                    helper.relativeVec(mage.position().add(0.0D, 0.0D, RADIUS + 4.0D)));
            MagicDamageService.hurt(inside, outside.damageSources().indirectMagic(outside, outside), 6.0F, MagicContent.LEAD_SHOT.id());
        });
        helper.runAtTickTime(3, () -> {
            helper.assertTrue(inside.getHealth() == inside.getMaxHealth(), "nothing physical crosses a sealed wall: " + inside.getHealth());
            helper.succeed();
        });
    }

    private static void law(ServerPlayer mage, SpaceRuleCategory category, SpaceRuleOperation operation, SpaceTargetGroup target) {
        if (!SpaceDomains.any(mage.level())) {
            SpaceAuthorityService.raiseDebugSubspace(mage, RADIUS, true);
        }
        SpaceAuthorityService.applyDebugRule(mage, category, operation, target);
    }

    private static Zombie husk(GameTestHelper helper, BlockPos at) {
        return helper.spawnWithNoFreeWill(EntityType.HUSK, helper.relativeVec(onFloor(helper, at)));
    }

    /** A survival player on the floor, after clearing the leftovers of earlier batches (as in {@code SpaceLawGameTests}). */
    private static ServerPlayer mage(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        for (ServerPlayer leftover : List.copyOf(helper.getLevel().players())) {
            if (leftover.getGameProfile().getName().endsWith("-test")) {
                SpaceAuthorityService.closeAllDomains(leftover, leftover.getData(MagicalAttachments.MAGIC_STATE), false);
                server.getPlayerList().remove(leftover);
            }
        }
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
                new com.mojang.authlib.GameProfile(UUID.randomUUID(), "physics-test"), false);
        var player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.setClientLoaded(true);
        Vec3 stand = onFloor(helper, STAND);
        player.teleportTo(stand.x, stand.y, stand.z);
        return player;
    }

    private static Vec3 onFloor(GameTestHelper helper, BlockPos at) {
        Vec3 above = helper.absoluteVec(Vec3.atBottomCenterOf(at));
        Vec3 floor = com.efkrdnz.magical.magic.cast.AimResolver.groundBelow(helper.getLevel(), above, 8);
        return floor != null ? floor : above;
    }
}
