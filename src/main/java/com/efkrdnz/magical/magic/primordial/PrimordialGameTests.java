package com.efkrdnz.magical.magic.primordial;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.fx.SpellEffectEntity;
import com.efkrdnz.magical.entity.fx.ThrownSpellEntity;
import com.efkrdnz.magical.magic.MagicCastingService;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillTuning;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.magic.service.ConjuredTerrainService;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The catastrophes against a real level. The arithmetic is pinned by the unit tests beside the
 * pure core; what only a level shows is the gate in a storm's eye, the ground a chasm or a plate
 * takes coming back, and a star that will not fall on a roof. Every test lays its own stone floor
 * on the bottom row of the template, so the ground it carves is known.
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class PrimordialGameTests {

    private static final String TEMPLATE = "unwaking_empty";
    private static final BlockPos STAND = new BlockPos(0, 2, 2);
    private static final BlockPos TARGET = new BlockPos(3, 1, 2);

    private PrimordialGameTests() {}

    private static PlayerMagicState state(ServerPlayer player) {
        return player.getData(MagicalAttachments.MAGIC_STATE);
    }

    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
    }

    /** A survival mage standing on the floor at the west edge, looking east at the target. */
    private static ServerPlayer mage(GameTestHelper helper, ResourceLocation skill) {
        var server = helper.getLevel().getServer();
        for (ServerPlayer leftover : List.copyOf(helper.getLevel().players())) {
            if (leftover.getGameProfile().getName().endsWith("-test")) {
                server.getPlayerList().remove(leftover);
            }
        }
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
                new com.mojang.authlib.GameProfile(UUID.randomUUID(), "primordial-test"), false);
        var player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.setClientLoaded(true);
        Vec3 stand = helper.absoluteVec(Vec3.atBottomCenterOf(STAND));
        player.teleportTo(stand.x, stand.y, stand.z);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, helper.absoluteVec(Vec3.atCenterOf(TARGET).add(0.0D, 0.5D, 0.0D)));
        state(player).unlockAll(Set.of(skill));
        state(player).refillMana();
        return player;
    }

    private static List<SpellEffectEntity> effects(GameTestHelper helper, ResourceLocation skill) {
        AABB around = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(24.0D);
        return helper.getLevel().getEntitiesOfClass(SpellEffectEntity.class, around, e -> skill.equals(e.skillId()) && !(e instanceof ThrownSpellEntity));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "primordial_5")
    public static void borrowedGroundDropsNothingCarriesWhatHangsOnItAndBuriesNobody(GameTestHelper helper) {
        floor(helper);
        ServerLevel level = helper.getLevel();
        BlockPos cell = helper.absolutePos(new BlockPos(2, 1, 2));
        BlockPos torch = cell.above();
        BlockPos underSand = helper.absolutePos(new BlockPos(1, 1, 2));
        level.setBlockAndUpdate(torch, Blocks.TORCH.defaultBlockState());
        level.setBlockAndUpdate(underSand.above(), Blocks.SAND.defaultBlockState());
        ConjuredTerrainService.Edit edit = ConjuredTerrainService.begin(level);

        helper.assertTrue(PrimordialService.carve(level, edit, underSand, Blocks.AIR.defaultBlockState()) == null,
                "ground under sand is never cut: the sand would fall and never come back");
        helper.assertTrue(level.getBlockState(underSand).is(Blocks.STONE), "and it is left as it stood");

        helper.assertTrue(PrimordialService.carve(level, edit, cell, Blocks.SMOOTH_BASALT.defaultBlockState()) != null,
                "plain stone with a torch on it is cut");
        helper.assertTrue(level.getBlockState(torch).isAir(), "and the torch goes with it into the edit");
        helper.assertTrue(PrimordialService.isMatter(level, cell), "what stands in the cut is conjured matter");

        level.destroyBlock(cell, true);
        AABB round = new AABB(cell).inflate(3.0D);
        helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, round).isEmpty(),
                "neither the torch nor the matter dropped anything");

        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 2));
        husk.setPos(cell.getX() + 0.5D, cell.getY(), cell.getZ() + 0.5D);
        PrimordialService.giveBack(level, edit, s -> s.isAir() || s.canBeReplaced() || s.is(Blocks.SMOOTH_BASALT));

        helper.assertTrue(level.getBlockState(cell).is(Blocks.STONE), "the stone comes back");
        helper.assertTrue(level.getBlockState(torch).is(Blocks.TORCH), "and the torch on it");
        helper.assertTrue(!PrimordialService.isMatter(level, cell), "and the cell is plain ground again");
        helper.assertTrue(husk.getY() >= cell.getY() + 1.0D, "and the husk stood in the hole is on top, not in the rock: y "
                + (husk.getY() - cell.getY()));
        helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, round).isEmpty(), "and still nothing dropped");
        helper.succeed();
    }
}
