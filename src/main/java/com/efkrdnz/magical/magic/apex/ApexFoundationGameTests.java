package com.efkrdnz.magical.magic.apex;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.MagicOpponentEntity;
import com.efkrdnz.magical.entity.fx.SpellBehavior;
import com.efkrdnz.magical.entity.fx.SpellBehaviors;
import com.efkrdnz.magical.entity.fx.SpellEffectEntity;
import com.efkrdnz.magical.entity.fx.SpiritWolfEntity;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicMobCastingService;
import com.efkrdnz.magical.magic.MagicPrice;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.registry.MagicalAttachments;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class ApexFoundationGameTests {
    private static final String TEMPLATE = "unwaking_empty";
    private static final String BATCH = "apex_foundations";

    private ApexFoundationGameTests() {}

    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) {
            helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        }
    }

    private static ApexTerrain terrain(GameTestHelper helper, ServerPlayer player, ApexTerrainMode mode, int cap) {
        return new ApexTerrain(helper.getLevel(), player, mode, cap);
    }

    private static int items(GameTestHelper helper, BlockPos absolute, net.minecraft.world.item.Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(absolute).inflate(4),
                entity -> item == null || entity.getItem().is(item)).size();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = BATCH)
    public static void lastingCarveKeepsEveryRefusalAndDropsNothing(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = GameTestPlayers.survival(helper, new BlockPos(0, 2, 0), "apex-terrain-test");
        ServerLevel level = helper.getLevel();
        BlockPos cut = helper.absolutePos(new BlockPos(2, 2, 2));
        BlockPos torch = cut.east();
        level.setBlock(cut, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(torch, Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.EAST), Block.UPDATE_ALL);
        BlockPos chest = helper.absolutePos(new BlockPos(5, 2, 2));
        level.setBlock(chest, Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        BlockPos byChest = chest.west();
        level.setBlock(byChest, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        BlockPos byWater = helper.absolutePos(new BlockPos(2, 2, 6));
        level.setBlock(byWater, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(byWater.east(), Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
        ApexTerrain terrain = terrain(helper, player, ApexTerrainMode.LASTING, 32);
        helper.assertTrue(terrain.carve(cut), "the ordinary stone was refused");
        helper.assertTrue(level.getBlockState(cut).isAir() && level.getBlockState(torch).isAir(), "the cut left its torch hanging");
        helper.assertFalse(terrain.carve(byChest), "a block beside a chest was carved");
        helper.assertFalse(terrain.carve(byWater), "a block beside water was carved");
        helper.assertTrue(level.getBlockState(byChest).is(Blocks.STONE), "the chest's neighbour changed");
        helper.assertTrue(items(helper, cut, null) == 0, "a lasting carve or its torch dropped an item");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = BATCH)
    public static void claimEventsCanRefuseCarveAndTransmute(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = GameTestPlayers.survival(helper, new BlockPos(0, 2, 0), "apex-claim-test");
        BlockPos carve = helper.absolutePos(new BlockPos(3, 2, 3));
        BlockPos transmute = helper.absolutePos(new BlockPos(4, 2, 3));
        helper.getLevel().setBlock(carve, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        helper.getLevel().setBlock(transmute, Blocks.DIRT.defaultBlockState(), Block.UPDATE_ALL);
        CancelClaims listener = new CancelClaims(carve, transmute);
        NeoForge.EVENT_BUS.register(listener);
        try {
            ApexTerrain terrain = terrain(helper, player, ApexTerrainMode.LASTING, 32);
            helper.assertFalse(terrain.carve(carve), "a cancelled BreakEvent carved its block");
            helper.assertFalse(terrain.transmute(transmute, Blocks.COARSE_DIRT.defaultBlockState()),
                    "a cancelled place event transmuted its block");
            helper.assertTrue(helper.getLevel().getBlockState(carve).is(Blocks.STONE), "cancelled carve changed the cell");
            helper.assertTrue(helper.getLevel().getBlockState(transmute).is(Blocks.DIRT), "cancelled transmute changed the cell");
        } finally {
            NeoForge.EVENT_BUS.unregister(listener);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = BATCH)
    public static void permanentMatterPaysNothingAndPistonsAndTntLeaveIt(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = GameTestPlayers.survival(helper, new BlockPos(0, 2, 0), "apex-matter-test");
        ServerLevel level = helper.getLevel();
        ApexTerrain terrain = terrain(helper, player, ApexTerrainMode.LASTING, 32);
        BlockPos hand = helper.absolutePos(new BlockPos(2, 2, 2));
        BlockPos blast = helper.absolutePos(new BlockPos(4, 2, 2));
        BlockPos pushed = helper.absolutePos(new BlockPos(6, 2, 2));
        helper.assertTrue(terrain.place(hand, Blocks.CALCITE.defaultBlockState()), "hand-test matter was not placed");
        helper.assertTrue(terrain.place(blast, Blocks.BRICKS.defaultBlockState()), "blast-test matter was not placed");
        helper.assertTrue(terrain.place(pushed, Blocks.STONE.defaultBlockState()), "piston-test matter was not placed");
        level.destroyBlock(hand, true);
        Vec3 at = Vec3.atCenterOf(blast.above());
        level.explode(null, at.x, at.y, at.z, 4.0F, Level.ExplosionInteraction.TNT);
        BlockPos piston = pushed.west();
        level.setBlock(piston, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST), Block.UPDATE_ALL);
        level.setBlock(piston.above(), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        helper.runAtTickTime(8, () -> {
            helper.assertTrue(items(helper, hand, net.minecraft.world.item.Items.CALCITE) == 0, "matter broken by hand paid out");
            helper.assertTrue(level.getBlockState(blast).is(Blocks.BRICKS), "TNT broke permanent matter");
            helper.assertTrue(items(helper, blast, net.minecraft.world.item.Items.BRICKS) == 0, "TNT paid out permanent matter");
            helper.assertTrue(level.getBlockState(pushed).is(Blocks.STONE), "a piston moved permanent matter");
            helper.assertFalse(level.getBlockState(piston).getValue(PistonBaseBlock.EXTENDED), "the piston extended");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = BATCH)
    public static void borrowedReturnsAndLiftsABodyWhileCosmeticDoesNothing(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = GameTestPlayers.survival(helper, new BlockPos(0, 2, 0), "apex-borrowed-test");
        ServerLevel level = helper.getLevel();
        BlockPos cell = helper.absolutePos(new BlockPos(3, 1, 3));
        ApexTerrain borrowed = terrain(helper, player, ApexTerrainMode.BORROWED, 32);
        helper.assertTrue(borrowed.carve(cell), "the borrowed floor did not carve");
        Husk husk = helper.spawn(EntityType.HUSK, new BlockPos(3, 1, 3));
        borrowed.finish(2, state -> state.isAir());
        BlockPos cosmeticCell = helper.absolutePos(new BlockPos(5, 1, 3));
        ApexTerrain cosmetic = terrain(helper, player, ApexTerrainMode.COSMETIC, 32);
        helper.assertFalse(cosmetic.carve(cosmeticCell), "cosmetic mode changed a block");
        helper.runAtTickTime(8, () -> {
            helper.assertTrue(level.getBlockState(cell).is(Blocks.STONE), "borrowed terrain did not return");
            helper.assertTrue(husk.getY() >= cell.getY() + 1.0D, "the returning floor buried the husk");
            helper.assertTrue(level.getBlockState(cosmeticCell).is(Blocks.STONE), "cosmetic terrain did not stay untouched");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = BATCH)
    public static void victimsSpareVanillaAndModOwnedCompanions(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = GameTestPlayers.survival(helper, new BlockPos(1, 2, 1), "apex-allies-test");
        Wolf wolf = helper.spawn(EntityType.WOLF, new BlockPos(2, 2, 2));
        wolf.tame(player);
        SpiritWolfEntity spirit = SpiritWolfEntity.create(helper.getLevel(), MagicContent.SPIRIT_WOLF,
                player, helper.absoluteVec(new Vec3(3.5, 2, 2.5)), 100, 1, 1, null);
        helper.getLevel().addFreshEntity(spirit);
        Husk husk = helper.spawn(EntityType.HUSK, new BlockPos(4, 2, 2));
        ApexCast cast = new ApexCast(java.util.UUID.randomUUID(), player, MagicContent.GABRIEL,
                new CatastropheTimeline(new CatastropheTimeline.Length("test", 20)),
                terrain(helper, player, ApexTerrainMode.COSMETIC, 0));
        List<net.minecraft.world.entity.LivingEntity> victims = ApexVictims.scan(helper.getLevel(), cast,
                new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16));
        helper.assertFalse(victims.contains(wolf), "the tamed wolf was a victim");
        helper.assertFalse(victims.contains(spirit), "the spirit wolf was a victim");
        helper.assertTrue(victims.contains(husk), "the hostile husk was not a victim");
        helper.assertFalse(SkillTargets.hostilesWithin(helper.getLevel(), player, player.position(), 16).contains(wolf),
                "the global hostility filter still targets a tamed wolf");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = BATCH)
    public static void behaviourCountersCanAcquitWithoutDiscarding(GameTestHelper helper) {
        ServerPlayer player = GameTestPlayers.survival(helper, new BlockPos(1, 2, 1), "apex-counter-test");
        SpellBehavior old = SpellBehaviors.get(MagicContent.GABRIEL_HOLY_FIELD.id());
        SpellBehavior test = new SpellBehavior() {
            @Override public void tick(SpellEffectEntity entity) {}
            @Override public boolean onCountered(SpellEffectEntity entity, ServerPlayer defender,
                    com.efkrdnz.magical.magic.MagicSkillDefinition counterSkill, Vec3 clash) {
                entity.serverData().putBoolean("Acquitted", true);
                return true;
            }
            @Override public boolean onGluttonyCountered(SpellEffectEntity entity, ServerPlayer defender, Vec3 clash) {
                entity.serverData().putBoolean("Devoured", true);
                return true;
            }
        };
        SpellBehaviors.register(MagicContent.GABRIEL_HOLY_FIELD, test);
        try {
            SpellEffectEntity effect = SpellEffectEntity.create(helper.getLevel(), MagicContent.GABRIEL_HOLY_FIELD,
                    MagicContent.GABRIEL_HOLY_FIELD.resolve(com.efkrdnz.magical.magic.MagicSkillTuning.DEFAULT),
                    player, player.position(), 40, 2, Vec3.ZERO, 1);
            helper.getLevel().addFreshEntity(effect);
            effect.onCountered(helper.getLevel(), player, MagicContent.GABRIEL_ULTIMATE_PROTECTION, player.position());
            effect.onGluttonyCountered(helper.getLevel(), player, player.position());
            helper.assertFalse(effect.isRemoved(), "a handled counter discarded the controller");
            helper.assertTrue(effect.serverData().getBoolean("Acquitted") && effect.serverData().getBoolean("Devoured"),
                    "the behaviour did not receive both counter kinds");
            effect.discard();
        } finally {
            SpellBehaviors.register(MagicContent.GABRIEL_HOLY_FIELD, old);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "apex_bucket")
    public static void noMobTierCanCastTierFiveAndTheServerBucketIsShared(GameTestHelper helper) {
        ServerPlayer player = GameTestPlayers.survival(helper, new BlockPos(1, 2, 1), "apex-mobs-test");
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        state.unlock(MagicContent.GABRIEL.id());
        MagicOpponentEntity clone = MagicOpponentEntity.cloneFrom(player, 3);
        MagicOpponentEntity ascendant = MagicOpponentEntity.ascendant(player.level(), 10);
        helper.assertFalse(MagicMobCastingService.canMobUse(clone, state, MagicContent.GABRIEL, 3),
                "a clone can cast a code-tier-4 skill");
        helper.assertFalse(MagicMobCastingService.canMobUse(ascendant, state, MagicContent.GABRIEL, 10),
                "an Ascendant can cast a code-tier-4 skill");
        ApexService.resetBlockBudgetForTests(helper.getLevel().getServer());
        long tick = helper.getLevel().getGameTime();
        helper.assertTrue(ApexService.takeBlockTokens(helper.getLevel().getServer(), tick, 96), "first session got no tokens");
        helper.assertTrue(ApexService.takeBlockTokens(helper.getLevel().getServer(), tick, 96), "second session got no tokens");
        helper.assertFalse(ApexService.takeBlockTokens(helper.getLevel().getServer(), tick, 1), "the shared 192-token cap was exceeded");
        int mana = state.mana();
        MagicPrice.waiving(player, () -> helper.assertTrue(MagicPrice.waived(player), "debug waiver was not scoped"));
        helper.assertFalse(MagicPrice.waived(player), "debug waiver leaked past its cast");
        helper.assertTrue(state.mana() == mana, "checking the debug waiver changed mana");
        helper.succeed();
    }

    private static final class CancelClaims {
        private final BlockPos breakAt;
        private final BlockPos placeAt;
        private CancelClaims(BlockPos breakAt, BlockPos placeAt) {
            this.breakAt = breakAt;
            this.placeAt = placeAt;
        }
        @SubscribeEvent public void onBreak(BlockEvent.BreakEvent event) {
            if (event.getPos().equals(breakAt)) event.setCanceled(true);
        }
        @SubscribeEvent public void onPlace(BlockEvent.EntityPlaceEvent event) {
            if (event.getPos().equals(placeAt)) event.setCanceled(true);
        }
    }
}
