package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.ForgeStrikeEntity;
import com.efkrdnz.magical.forge.BlacksmithForgeService;
import com.efkrdnz.magical.forge.ForgeIds;
import com.efkrdnz.magical.forge.ForgedWeapon;
import com.efkrdnz.magical.forge.ForgedWeapons;
import com.efkrdnz.magical.forge.chain.ForgeGrade;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.inscription.core.Design;
import com.efkrdnz.magical.inscription.core.Drawing;
import com.efkrdnz.magical.inscription.core.Facing;
import com.efkrdnz.magical.inscription.core.Flourish;
import com.efkrdnz.magical.inscription.core.Mark;
import com.efkrdnz.magical.inscription.core.MarkKind;
import com.efkrdnz.magical.inscription.core.PlateKind;
import com.efkrdnz.magical.inscription.core.Preset;
import com.efkrdnz.magical.inscription.core.RuneIndex;
import com.efkrdnz.magical.inscription.core.Trigger;
import com.efkrdnz.magical.magic.ForgeComboService;
import com.efkrdnz.magical.network.ForgeStrikePayload;
import com.efkrdnz.magical.registry.MagicalDataComponents;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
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

/** A forged weapon's runes on its plate: laid by the forge, fired as wired, kept by the table. */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class ForgeRunesGameTests {
    private static final String TEMPLATE = "unwaking_empty";
    private static final BlockPos STAND = new BlockPos(2, 2, 2);
    private static final int SLOT = 0;
    private static final ForgeStrikePayload PRESS = new ForgeStrikePayload(ForgeStrikePayload.PRESS, true, 0);

    private ForgeRunesGameTests() {
    }

    private static ForgedWeapon forged() {
        return new ForgedWeapon(ForgeIds.id("fire"), ForgeGrade.HIGH, Optional.empty(), List.of(ForgeIds.id("slash")),
                List.of(ForgeIds.id("reach")), List.of(ForgeIds.id("reach"), ForgeIds.id("reach"), ForgeIds.id("slash")), 60, 0L);
    }

    private static ServerPlayer holding(GameTestHelper helper, ItemStack stack, String name) {
        ServerPlayer player = GameTestPlayers.survival(helper, STAND, name);
        player.getInventory().selected = SLOT;
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlacksmithForgeService.forget(player);
        return player;
    }

    private static int strikes(GameTestHelper helper, ServerPlayer player) {
        return helper.getLevel().getEntitiesOfClass(ForgeStrikeEntity.class, player.getBoundingBox().inflate(16.0D)).size();
    }

    private static InscriptionService.Result cut(ServerPlayer player, Design design) {
        return InscriptionService.cut(player, SLOT, BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()),
                new Drawing(design, "", Drawing.LIGHT, Flourish.NONE));
    }

    /** These marks side by side along the blade's middle row. */
    private static Design line(Mark... marks) {
        PlateKind plate = PlateKind.BLADE;
        Mark[] cells = new Mark[plate.cells()];
        for (int x = 0; x < marks.length; x++) {
            cells[plate.cell(x, 2)] = marks[x];
        }
        return Design.of(plate, cells);
    }

    private static Mark rune(String id) {
        return RuneIndex.mark(id, Facing.EAST);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "forge_runes_1")
    public static void aForgedPlateSwingsAsDrawn(GameTestHelper helper) {
        ItemStack stack = new ItemStack(Items.IRON_SWORD);
        ForgedWeapons.write(stack, forged());
        ServerPlayer player = holding(helper, stack, "forge-runes-1");
        ForgeRunes.inscribe(player, player.getMainHandItem(), forged());
        helper.runAtTickTime(2, () -> {
            helper.assertTrue(ForgeRunes.carries(player.getMainHandItem()), "the forge laid the runes on the plate");
            helper.assertTrue(ForgeRunes.blankForTheForge(player.getMainHandItem()), "and the forge may work it again as it is");
            ForgeComboService.onStrike(player, PRESS);
            helper.assertTrue(strikes(helper, player) > 0, "a plate as laid swings what was drawn");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "forge_runes_2")
    public static void aGateOnTheElementSwingsOnlyWhileItIsShut(GameTestHelper helper) {
        ItemStack stack = new ItemStack(Items.IRON_SWORD);
        ForgedWeapons.write(stack, forged());
        ServerPlayer player = holding(helper, stack, "forge-runes-2");
        Design gated = line(rune("high"), Mark.contact(Trigger.SNEAK, false, Facing.EAST), rune("fire"), rune("slash"),
                rune("reach"), rune("reach"), Mark.of(MarkKind.END, Facing.EAST, 0));
        helper.runAtTickTime(1, () -> {
            InscriptionService.Result result = cut(player, gated);
            helper.assertTrue(result.cut(), "the runes are rewired: " + result.key());
        });
        helper.runAtTickTime(4, () -> {
            ForgeComboService.onStrike(player, PRESS);
            helper.assertTrue(strikes(helper, player) == 0, "standing, the element is cut off and the swing is plain");
            player.setShiftKeyDown(true);
        });
        helper.runAtTickTime(40, () -> {
            ForgeComboService.onStrike(player, PRESS);
            helper.assertTrue(strikes(helper, player) > 0, "sneaking shuts the contact and the forged swing comes back");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "forge_runes_3")
    public static void theTableTakesRunesAwayAndAddsNone(GameTestHelper helper) {
        ItemStack stack = new ItemStack(Items.IRON_SWORD);
        ForgedWeapons.write(stack, forged());
        ServerPlayer player = holding(helper, stack, "forge-runes-3");
        Mark end = Mark.of(MarkKind.END, Facing.EAST, 0);
        helper.runAtTickTime(1, () -> {
            InscriptionService.Result more = cut(player, line(rune("high"), rune("fire"), rune("slash"), rune("reach"),
                    rune("reach"), rune("reach"), end));
            helper.assertFalse(more.cut(), "a third reach was never forged");
            InscriptionService.Result noForm = cut(player, line(rune("high"), rune("fire"), rune("reach"), end));
            helper.assertFalse(noForm.cut(), "a forged weapon keeps a form");
            InscriptionService.Result fewer = cut(player, line(rune("high"), rune("fire"), rune("slash"), rune("reach"), end));
            helper.assertTrue(fewer.cut(), "one reach taken off: " + fewer.key());
            ForgedWeapon now = ForgedWeapons.get(player.getMainHandItem()).orElseThrow();
            helper.assertTrue(now.program().stream().filter(id -> id.getPath().equals("reach")).count() == 1,
                    "the weapon is rewritten to the plate: " + now.program());
            InscriptionService.Result back = cut(player, line(rune("high"), rune("fire"), rune("slash"), rune("reach"),
                    rune("reach"), end));
            helper.assertFalse(back.cut(), "and what was taken off does not come back");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "forge_runes_4")
    public static void theForgeWantsTheTablesWorkOffFirst(GameTestHelper helper) {
        ItemStack inscribed = new ItemStack(Items.IRON_SWORD);
        inscribed.set(MagicalDataComponents.INSCRIPTION.get(), new Inscription(UUID.randomUUID(), "", Preset.SPARK_EDGE.drawing()));
        ItemStack plain = new ItemStack(Items.IRON_SWORD);
        helper.runAtTickTime(1, () -> {
            helper.assertFalse(ForgeRunes.blankForTheForge(inscribed), "a sword with a circuit on it is not blank");
            helper.assertTrue(ForgeRunes.blankForTheForge(plain), "a plain sword is");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "forge_runes_5")
    public static void aWeaponForgedBeforeRunesGetsThemAtTheTable(GameTestHelper helper) {
        ItemStack stack = new ItemStack(Items.IRON_SWORD);
        ForgedWeapons.write(stack, forged());
        helper.runAtTickTime(1, () -> {
            Design laid = ForgeRunes.forTable(stack);
            helper.assertTrue(laid != null && ForgeRunes.carries(laid), "its runes are laid for the table");
            helper.assertTrue(ForgeRunes.forged(forged()).equals(java.util.Map.of("high", 1, "fire", 1, "reach", 2, "slash", 1)),
                    "and counted as forged: " + ForgeRunes.forged(forged()));
            helper.succeed();
        });
    }
}
