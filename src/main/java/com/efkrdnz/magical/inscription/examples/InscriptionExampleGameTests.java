package com.efkrdnz.magical.inscription.examples;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.inscription.Inscription;
import com.efkrdnz.magical.inscription.Plates;
import com.efkrdnz.magical.inscription.core.Circuit;
import com.efkrdnz.magical.inscription.core.Examples;
import com.efkrdnz.magical.inscription.core.MaterialRow;
import com.efkrdnz.magical.inscription.core.Review;
import com.efkrdnz.magical.registry.MagicalCreativeTabs;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The shipped examples as a server holds them: read from data, cut into their own items, handed out by command. */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class InscriptionExampleGameTests {
    private static final String TEMPLATE = "unwaking_empty";
    private static final BlockPos STAND = new BlockPos(2, 2, 2);
    private static final int SHIPPED = 61;

    private InscriptionExampleGameTests() {
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "inscription_examples_1")
    public static void everyExampleIsReadAndFitsTheItemItIsCutInto(GameTestHelper helper) {
        List<ExampleShelf.Shelved> shelf = ExampleShelf.server();
        helper.assertTrue(shelf.size() >= SHIPPED, "the data pack holds " + shelf.size());
        for (ExampleShelf.Shelved shelved : shelf) {
            ItemStack stack = ExampleItems.cut(shelved.entry());
            String key = shelved.key();
            helper.assertTrue(Plates.of(stack) == shelved.entry().plate(), key + " is not cut into its plate");
            MaterialRow material = Plates.material(stack);
            helper.assertTrue(material == Examples.material(shelved.entry().plate()), key + " is " + material);
            Inscription inscription = Inscription.of(stack);
            helper.assertTrue(inscription != null && inscription.drawing().equals(shelved.entry().drawing()), key + " is cut whole");
            Circuit circuit = inscription.circuit();
            List<Review.Problem> refused = Review.refusals(circuit, material, Review.Book.OPEN);
            helper.assertTrue(refused.isEmpty(), key + " cannot be carried: " + refused);
            helper.assertTrue(ItemStack.isSameItemSameComponents(stack, ExampleItems.cut(shelved.entry())), key + " is cut the same each time");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "inscription_examples_2")
    public static void theTabShowsEveryExampleCut(GameTestHelper helper) {
        CreativeModeTab tab = MagicalCreativeTabs.INSCRIPTION_EXAMPLES.get();
        tab.buildContents(new CreativeModeTab.ItemDisplayParameters(helper.getLevel().enabledFeatures(), false,
                helper.getLevel().registryAccess()));
        helper.assertTrue(tab.getDisplayItems().size() == ExampleShelf.server().size(), "the tab holds " + tab.getDisplayItems().size());
        for (ItemStack stack : tab.getDisplayItems()) {
            helper.assertTrue(Inscription.of(stack) != null, stack + " is not inscribed");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "inscription_examples_3")
    public static void theCommandCutsWhatIsHeldOrGivesTheExampleItsOwnItem(GameTestHelper helper) {
        ServerPlayer player = GameTestPlayers.survival(helper, STAND, "inscription-example-test");
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        run(helper, player, "magical inscription example spark_edge");
        Inscription held = Inscription.of(player.getMainHandItem());
        helper.assertTrue(held != null && held.drawing().name().equals("Spark Edge"), "the sword in the hand is cut");
        run(helper, player, "magical inscription example night_lamp");
        boolean given = false;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            given |= stack.is(Items.NETHERITE_HELMET) && Inscription.of(stack) != null;
        }
        helper.assertTrue(given, "a helmet is given, since a sword is no helm");
        helper.assertTrue(Inscription.of(player.getMainHandItem()).drawing().name().equals("Spark Edge"), "and the sword is left alone");
        helper.succeed();
    }

    private static void run(GameTestHelper helper, ServerPlayer player, String command) {
        helper.getLevel().getServer().getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(2), command);
    }
}
