package com.efkrdnz.magical.magic.incantation;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.item.StaffItem;
import com.efkrdnz.magical.magic.MagicCastingService;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalDataComponents;
import com.efkrdnz.magical.registry.MagicalItems;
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
 * A staff through the real paths: socketing spends a copy and unsocketing gives it back, a staff
 * refuses what its tier cannot hold, and a held staff imbues a press of Incantation I. What an
 * imbuement does to a plan is held in {@code ImbuementTest}; this is the binding to the item and the player.
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class StaffGameTests {

    private static final String TEMPLATE = "unwaking_empty";
    private static final BlockPos STAND = new BlockPos(2, 2, 2);
    private static final ResourceLocation WEIGHT = ModifierVerses.WEIGHT;
    private static final ResourceLocation SKILL = MagicContent.INCANTATION_1.id();

    private StaffGameTests() {}

    private static PlayerMagicState state(ServerPlayer player) {
        return player.getData(MagicalAttachments.MAGIC_STATE);
    }

    private static ServerPlayer holding(GameTestHelper helper, StaffTier tier) {
        ServerPlayer player = GameTestPlayers.survival(helper, STAND, "staff-test");
        player.setYRot(-90.0F);
        player.setXRot(0.0F);
        PlayerMagicState state = state(player);
        state.grimoire().clear();
        state.grantBaseMagic();
        state.refillMana();
        IncantationService.forget(player.getUUID());
        player.setItemInHand(InteractionHand.MAIN_HAND, tier == null ? ItemStack.EMPTY : new ItemStack(MagicalItems.staff(tier).get()));
        return player;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "staff_1")
    public static void socketingSpendsACopyAndUnsocketingGivesItBack(GameTestHelper helper) {
        ServerPlayer player = holding(helper, StaffTier.GOLDEN);
        state(player).grimoire().library().add(WEIGHT, 1);
        helper.runAtTickTime(1, () -> {
            helper.assertTrue(StaffService.setSockets(player, InteractionHand.MAIN_HAND, List.of(WEIGHT)), "the weight goes in");
            helper.assertTrue(state(player).grimoire().library().owned(WEIGHT) == 0, "its copy left the Library");
            helper.assertTrue(StaffItem.socketsOf(player.getMainHandItem()).equals(List.of(WEIGHT)), "and lives in the staff");
            helper.assertTrue(StaffService.setSockets(player, InteractionHand.MAIN_HAND, List.of()), "and comes out");
            helper.assertTrue(state(player).grimoire().library().owned(WEIGHT) == 1, "back in the Library");
            helper.assertTrue(StaffItem.socketsOf(player.getMainHandItem()).isEmpty(), "the socket is empty");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "staff_2")
    public static void aStaffRefusesWhatItCannotHold(GameTestHelper helper) {
        ServerPlayer player = holding(helper, StaffTier.WOODEN);
        state(player).grimoire().library().add(WEIGHT, 2);
        state(player).grimoire().library().add(ProjectileVerses.NEEDLE, 1);
        helper.runAtTickTime(1, () -> {
            helper.assertFalse(StaffService.setSockets(player, InteractionHand.MAIN_HAND, List.of(WEIGHT)), "a wooden staff has no socket");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MagicalItems.staff(StaffTier.NETHERITE).get()));
            helper.assertFalse(StaffService.setSockets(player, InteractionHand.MAIN_HAND, List.of(ProjectileVerses.NEEDLE)),
                    "a needle is no imbuement");
            helper.assertFalse(StaffService.setSockets(player, InteractionHand.MAIN_HAND, List.of(WEIGHT, WEIGHT, WEIGHT)),
                    "three in two sockets");
            state(player).grimoire().library().take(WEIGHT, 1);
            helper.assertFalse(StaffService.setSockets(player, InteractionHand.MAIN_HAND, List.of(WEIGHT, WEIGHT)),
                    "two weights from one copy");
            helper.assertTrue(state(player).grimoire().library().owned(WEIGHT) == 1, "and a refusal moves nothing");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "staff_3")
    public static void aHeldStaffShortensTheCooldownAndPaysItsSockets(GameTestHelper helper) {
        ServerPlayer player = holding(helper, null);
        ResourceLocation ballast = VerseIds.of("ballast");
        state(player).grimoire().library().add(ProjectileVerses.NEEDLE, 1);
        state(player).grimoire().library().add(ballast, 1);
        helper.runAtTickTime(1, () -> {
            // Ballast's heavy beat gives the cooldown room to be shortened; a lone needle cools in a tick.
            helper.assertTrue(IncantationService.setIncantation(player, 0, 1, List.of(ballast, ProjectileVerses.NEEDLE)),
                    "a ballasted needle written");
            int before = state(player).mana();
            MagicCastingService.castById(player, SKILL, false);
            int bareCost = before - state(player).mana();
            int bareCooldown = state(player).skillCooldown(SKILL);
            helper.assertTrue(bareCost > 0 && bareCooldown > 1, "a bare press costs and cools: " + bareCost + ", " + bareCooldown);

            state(player).setSkillCooldown(SKILL, 0);
            state(player).refillMana();
            IncantationService.forget(player.getUUID());
            ItemStack staff = new ItemStack(MagicalItems.staff(StaffTier.NETHERITE).get());
            staff.set(MagicalDataComponents.STAFF_SOCKETS.get(), List.of(WEIGHT));
            player.setItemInHand(InteractionHand.MAIN_HAND, staff);
            before = state(player).mana();
            MagicCastingService.castById(player, SKILL, false);
            int staffCost = before - state(player).mana();
            int staffCooldown = state(player).skillCooldown(SKILL);
            helper.assertTrue(staffCooldown < bareCooldown, "the staff recharges faster: " + staffCooldown + " < " + bareCooldown);
            helper.assertTrue(staffCost > bareCost, "and the weight in its socket is paid for: " + staffCost + " > " + bareCost);
            helper.succeed();
        });
    }
}
