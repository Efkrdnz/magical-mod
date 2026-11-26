package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.MagicalConfig;
import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.inscription.core.Cost;
import com.efkrdnz.magical.inscription.core.Drawing;
import com.efkrdnz.magical.inscription.core.PlateKind;
import com.efkrdnz.magical.inscription.core.Preset;
import com.efkrdnz.magical.magic.incantation.ProjectileVerses;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalBlocks;
import com.efkrdnz.magical.registry.MagicalItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The craft: what an engraving takes when costs are on, what it gives back, and where a table has to be. */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class InscriptionCraftGameTests {
    private static final String TEMPLATE = "unwaking_empty";
    private static final BlockPos STAND = new BlockPos(2, 2, 2);
    private static final int SLOT = 0;

    private InscriptionCraftGameTests() {
    }

    private static ServerPlayer holding(GameTestHelper helper) {
        ServerPlayer player = GameTestPlayers.survival(helper, STAND, "inscription-craft-test");
        player.getData(MagicalAttachments.MAGIC_STATE).grimoire().clear();
        player.getData(MagicalAttachments.MAGIC_STATE).grimoire().library().add(ProjectileVerses.NEEDLE, 8);
        player.getInventory().clearContent();
        player.getInventory().selected = SLOT;
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        InscriptionService.forget(player);
        return player;
    }

    private static InscriptionService.Result cut(ServerPlayer player, Drawing drawing) {
        return InscriptionService.cut(player, SLOT, BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()), drawing);
    }

    private static int dust(ServerPlayer player) {
        return InscriptionMaterials.count(player.getInventory(), MagicalItems.ETCHING_DUST.get());
    }

    private static int stones(ServerPlayer player) {
        return InscriptionMaterials.count(player.getInventory(), MagicalItems.CASTER_STONE.get());
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "inscription_craft_1")
    public static void withCostsOnACutTakesItsMaterialsAndAScrapeGivesBackTheStones(GameTestHelper helper) {
        ServerPlayer player = holding(helper);
        helper.runAtTickTime(1, () -> {
            boolean was = MagicalConfig.INSCRIPTION_COSTS.get();
            MagicalConfig.INSCRIPTION_COSTS.set(true);
            try {
                Drawing spark = Preset.SPARK_EDGE.drawing();
                Cost bill = Cost.recut(null, false, spark.design());
                helper.assertTrue(cut(player, spark).key().endsWith("short"), "nothing in the pack, nothing cut");
                player.getInventory().add(new ItemStack(MagicalItems.ETCHING_DUST.get(), bill.dust() + 2));
                player.getInventory().add(new ItemStack(MagicalItems.CASTER_STONE.get(), bill.stones()));
                InscriptionService.Result result = cut(player, spark);
                helper.assertTrue(result.cut(), "it is cut: " + result.key());
                helper.assertTrue(dust(player) == 2, "the dust is spent: " + dust(player));
                helper.assertTrue(stones(player) == 0, "the stone is in the sword");
                helper.assertTrue(Inscription.of(player.getMainHandItem()).paid(), "and it was paid for");
                helper.assertTrue(cut(player, spark.named("Renamed")).cut(), "a new name cuts no cell");
                helper.assertTrue(dust(player) == 2, "and takes no dust");
                helper.assertTrue(cut(player, Drawing.blank(PlateKind.BLADE)).cut(), "scraped");
                helper.assertTrue(stones(player) == bill.stones(), "the stone comes back out");
                helper.assertTrue(dust(player) == 2, "dust once spent is gone");
            } finally {
                MagicalConfig.INSCRIPTION_COSTS.set(was);
            }
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "inscription_craft_2")
    public static void whatWasCutForFreeGivesNothingBack(GameTestHelper helper) {
        ServerPlayer player = holding(helper);
        helper.runAtTickTime(1, () -> {
            boolean was = MagicalConfig.INSCRIPTION_COSTS.get();
            try {
                MagicalConfig.INSCRIPTION_COSTS.set(false);
                Drawing lettered = Drawing.blank(PlateKind.BLADE).written(new com.efkrdnz.magical.inscription.core.Flourish("ONLY WORDS", com.efkrdnz.magical.inscription.core.Flourish.Edge.TOP));
                helper.assertTrue(cut(player, lettered).key().endsWith("letters_only"), "lettering alone is refused, not scraped");
                helper.assertTrue(cut(player, Preset.SPARK_EDGE.drawing()).cut(), "with costs off it takes nothing");
                helper.assertFalse(Inscription.of(player.getMainHandItem()).paid(), "and is not paid for");
                MagicalConfig.INSCRIPTION_COSTS.set(true);
                helper.assertTrue(cut(player, Drawing.blank(PlateKind.BLADE)).cut(), "scraped");
                helper.assertTrue(stones(player) == 0, "no stone comes out of what was never paid for");
            } finally {
                MagicalConfig.INSCRIPTION_COSTS.set(was);
            }
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "inscription_craft_3")
    public static void aTableBlockHasToBeStoodAt(GameTestHelper helper) {
        ServerPlayer player = holding(helper);
        BlockPos table = new BlockPos(1, 2, 1);
        helper.setBlock(table, MagicalBlocks.INSCRIPTION_TABLE.get());
        helper.runAtTickTime(1, () -> {
            helper.assertFalse(InscriptionService.atTable(player), "nobody opened it");
            InscriptionService.openAt(player, helper.absolutePos(table));
            helper.assertTrue(InscriptionService.atTable(player), "at the table");
            player.teleportTo(player.getX() + 20, player.getY(), player.getZ());
            helper.assertFalse(InscriptionService.atTable(player), "walked away from it");
            player.teleportTo(player.getX() - 20, player.getY(), player.getZ());
            helper.assertTrue(InscriptionService.atTable(player), "back at it");
            helper.setBlock(table, net.minecraft.world.level.block.Blocks.AIR);
            helper.assertFalse(InscriptionService.atTable(player), "the table is gone");
            InscriptionService.open(player);
            helper.assertTrue(InscriptionService.atTable(player), "the door or a command opens it anywhere");
            InscriptionService.forget(player);
            helper.succeed();
        });
    }
}
