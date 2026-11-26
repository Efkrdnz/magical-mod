package com.efkrdnz.magical.magic.incantation;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.item.VerseItem;
import com.efkrdnz.magical.magic.AuthorityContent;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.registry.MagicalAttachments;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * A verse item through the real paths: a right-click reads the stack into the Library, the Grimoire's
 * ask writes free copies back out, and a save spends only what is owned. The Library's arithmetic is
 * held in {@code LibraryTest} and {@code GrimoireTest}; this is the binding to items and the player.
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class VerseLibraryGameTests {

    private static final String TEMPLATE = "unwaking_empty";
    private static final BlockPos STAND = new BlockPos(2, 2, 2);
    private static final ResourceLocation NEEDLE = ProjectileVerses.NEEDLE;

    private VerseLibraryGameTests() {}

    private static PlayerMagicState state(ServerPlayer player) {
        return player.getData(MagicalAttachments.MAGIC_STATE);
    }

    /** A survival player with an empty Grimoire, the Authority of Mana if {@code reader}. */
    private static ServerPlayer player(GameTestHelper helper, boolean reader) {
        ServerPlayer player = GameTestPlayers.survival(helper, STAND, "library-test");
        PlayerMagicState state = state(player);
        if (reader) {
            state.setAuthority(AuthorityContent.MANA);
        }
        state.grimoire().clear();
        player.getInventory().clearContent();
        return player;
    }

    private static int carried(ServerPlayer player, ResourceLocation id) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (id.equals(VerseItem.verseOf(stack))) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static void use(GameTestHelper helper, ServerPlayer player) {
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        held.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "verse_library_1")
    public static void absorbingAStackAddsItAll(GameTestHelper helper) {
        ServerPlayer player = player(helper, true);
        player.setItemInHand(InteractionHand.MAIN_HAND, VerseItem.stackOf(NEEDLE, 3));
        helper.runAtTickTime(1, () -> {
            use(helper, player);
            helper.assertTrue(state(player).grimoire().library().owned(NEEDLE) == 3, "three copies owned");
            helper.assertTrue(state(player).grimoire().knows(NEEDLE), "and the needle found");
            helper.assertTrue(player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty(), "the stack is spent");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "verse_library_2")
    public static void anyoneMayAbsorbAVerse(GameTestHelper helper) {
        ServerPlayer player = player(helper, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, VerseItem.stackOf(NEEDLE, 3));
        helper.runAtTickTime(1, () -> {
            use(helper, player);
            helper.assertTrue(state(player).authorityId() == null, "no Authority at all");
            helper.assertTrue(state(player).grimoire().library().owned(NEEDLE) == 3, "and still the three are read");
            helper.assertTrue(player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty(), "the stack is spent");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "verse_library_3")
    public static void anExtractPastTheFreeCountGivesNothing(GameTestHelper helper) {
        ServerPlayer player = player(helper, true);
        state(player).grimoire().library().add(NEEDLE, 1);
        helper.runAtTickTime(1, () -> {
            helper.assertTrue(IncantationService.setIncantation(player, 0, 1, List.of(NEEDLE)), "the one copy is written");
            int given = VerseLibraryService.extract(player, NEEDLE, false);
            helper.assertTrue(given == 0, "a written copy is not free: " + given);
            helper.assertTrue(carried(player, NEEDLE) == 0, "no item appeared");
            helper.assertTrue(state(player).grimoire().library().owned(NEEDLE) == 1, "and the copy is still owned");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "verse_library_4")
    public static void extractingAllGivesTheFreeCopiesAndKeepsTheWritten(GameTestHelper helper) {
        ServerPlayer player = player(helper, true);
        state(player).grimoire().library().add(NEEDLE, 5);
        helper.runAtTickTime(1, () -> {
            helper.assertTrue(IncantationService.setIncantation(player, 0, 1, List.of(NEEDLE, NEEDLE)), "two written");
            int given = VerseLibraryService.extract(player, NEEDLE, true);
            helper.assertTrue(given == 3, "the three free copies come out: " + given);
            helper.assertTrue(carried(player, NEEDLE) == 3, "as three items: " + carried(player, NEEDLE));
            helper.assertTrue(state(player).grimoire().library().owned(NEEDLE) == 2, "the written two stay owned");
            helper.assertTrue(state(player).grimoire().incantation(0).size() == 2, "and written");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "verse_library_5")
    public static void aSaveOverTheCountLeavesTheSlotAsItWas(GameTestHelper helper) {
        ServerPlayer player = player(helper, true);
        state(player).grimoire().library().add(NEEDLE, 2);
        helper.runAtTickTime(1, () -> {
            helper.assertTrue(IncantationService.setIncantation(player, 0, 1, List.of(NEEDLE)), "one written");
            boolean over = IncantationService.setIncantation(player, 0, 1, List.of(NEEDLE, NEEDLE, NEEDLE));
            helper.assertFalse(over, "three needles from two owned is refused");
            helper.assertTrue(state(player).grimoire().incantation(0).size() == 1, "the slot keeps its one");
            helper.succeed();
        });
    }
}
