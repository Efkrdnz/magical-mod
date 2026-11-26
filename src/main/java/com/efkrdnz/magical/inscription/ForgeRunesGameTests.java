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
import com.efkrdnz.magical.inscription.core.Spell;
import com.efkrdnz.magical.entity.verse.VerseBodyEntity;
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

    /** A slash whose trigger, after the last form, runs into a cantrip caster that throws a needle. */
    private static Design striking() {
        return line(rune("high"), rune("fire"), rune("slash"), rune("reach"), rune("reach"), rune("trigger"),
                Mark.caster(0, Spell.verses("magical:needle"), Facing.EAST), Mark.of(MarkKind.END, Facing.EAST, 0));
    }

    private static ForgedWeapon striker() {
        return new ForgedWeapon(ForgeIds.id("fire"), ForgeGrade.HIGH, Optional.empty(), List.of(ForgeIds.id("slash")),
                List.of(ForgeIds.id("reach")), List.of(ForgeIds.id("reach"), ForgeIds.id("reach"), ForgeIds.id("slash"),
                        ForgeIds.id("trigger")), 60, 0L);
    }

    private static ServerPlayer armed(GameTestHelper helper, String name) {
        ItemStack stack = new ItemStack(Items.NETHERITE_SWORD);
        ForgedWeapons.write(stack, striker());
        stack.set(MagicalDataComponents.INSCRIPTION.get(), new Inscription(UUID.randomUUID(), "",
                new Drawing(striking(), "", Drawing.LIGHT, Flourish.NONE), true));
        ServerPlayer player = holding(helper, stack, name);
        player.setYRot(0.0F);
        player.setXRot(0.0F);
        InscriptionRuntimes.forget(player);
        if (!player.server.getPlayerList().getPlayers().contains(player)) {
            helper.onEachTick(() -> InscriptionRuntimes.tick(player));
        }
        return player;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "forge_runes_6")
    public static void aSlashThatLandsSetsOffTheCasterBehindItsTrigger(GameTestHelper helper) {
        ServerPlayer player = armed(helper, "forge-runes-6");
        java.util.Set<Integer> seen = new java.util.HashSet<>();
        helper.onEachTick(() -> VerseBodyEntity.ownedBy(helper.getLevel(), player, player.getBoundingBox().inflate(24.0D))
                .forEach(body -> seen.add(body.getId())));
        helper.runAtTickTime(10, () -> {
            helper.assertTrue(seen.isEmpty(), "nothing struck, nothing cast");
            net.minecraft.world.entity.monster.Husk husk = helper.spawn(net.minecraft.world.entity.EntityType.HUSK,
                    STAND.offset(0, 0, 2));
            husk.setNoAi(true);
            husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(500.0D);
            husk.setHealth(500.0F);
        });
        int[] pulsed = {0};
        int[] thrown = {0};
        int[] cast = {0};
        helper.onEachTick(() -> {
            InscriptionHolder holder = InscriptionRuntimes.of(player);
            Working working = holder == null ? null : holder.running.get(Place.MAIN);
            if (working != null) {
                for (com.efkrdnz.magical.inscription.core.Part part : working.run.circuit().parts()) {
                    if (working.run.circuit().event(part) && working.run.state().pulsing(part.index())) {
                        pulsed[0]++;
                    }
                    if (part.kind() == com.efkrdnz.magical.inscription.core.MarkKind.CASTER && working.run.state().firing(part.index())) {
                        cast[0]++;
                    }
                }
            }
            thrown[0] = Math.max(thrown[0], strikes(helper, player));
        });
        helper.runAtTickTime(14, () -> ForgeComboService.onStrike(player, PRESS));
        helper.runAtTickTime(50, () -> {
            float health = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class,
                    player.getBoundingBox().inflate(8.0D)).stream().map(h -> h.getHealth()).findFirst().orElse(-1.0F);
            String what = "thrown " + thrown[0] + ", husk at " + health + ", pulsed " + pulsed[0] + " ticks, cast "
                    + cast[0] + " ticks, needles seen " + seen.size();
            helper.assertTrue(thrown[0] > 0, "the slash was thrown: " + what);
            helper.assertTrue(health < 500.0F, "the slash landed: " + what);
            helper.assertTrue(pulsed[0] > 0, "its trigger passed charge: " + what);
            // The needle itself lands on the husk two blocks off within the tick it is thrown, so the caster is watched.
            helper.assertTrue(cast[0] > 0, "and the caster behind it fired: " + what);
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "forge_runes_7")
    public static void aSlashThatMissesSetsOffNothing(GameTestHelper helper) {
        ServerPlayer player = armed(helper, "forge-runes-7");
        java.util.Set<Integer> seen = new java.util.HashSet<>();
        helper.onEachTick(() -> VerseBodyEntity.ownedBy(helper.getLevel(), player, player.getBoundingBox().inflate(24.0D))
                .forEach(body -> seen.add(body.getId())));
        helper.runAtTickTime(14, () -> ForgeComboService.onStrike(player, PRESS));
        helper.runAtTickTime(50, () -> {
            helper.assertTrue(seen.isEmpty(), "a swing at the air lands on nothing, and a trigger waits on a landing");
            InscriptionHolder holder = InscriptionRuntimes.of(player);
            Working working = holder == null ? null : holder.running.get(Place.MAIN);
            helper.assertTrue(working != null, "the plate runs");
            helper.succeed();
        });
    }

    private static com.efkrdnz.magical.inscription.core.DesignFile.Entry example(GameTestHelper helper, String key) {
        return com.efkrdnz.magical.inscription.examples.ExampleShelf
                .find(com.efkrdnz.magical.inscription.examples.ExampleShelf.server(), key)
                .orElseThrow(() -> new IllegalStateException("no shipped example " + key)).entry();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "forge_runes_8")
    public static void aRuneExampleOfItsOwnComesForgedFromItsPlateAndSwings(GameTestHelper helper) {
        helper.runAtTickTime(1, () -> {
            ItemStack given = com.efkrdnz.magical.inscription.examples.ExampleItems.cut(example(helper, "runes_01_sneak_reach"));
            ForgedWeapon weapon = ForgedWeapons.get(given).orElse(null);
            helper.assertTrue(weapon != null, "the example's own sword is forged");
            helper.assertTrue(weapon.grade() == ForgeGrade.HIGH && weapon.element().getPath().equals("fire"),
                    "from its hilt and its element: " + weapon);
            helper.assertTrue(ForgeRunes.forged(weapon).equals(java.util.Map.of("high", 1, "fire", 1, "slash", 1, "reach", 2)),
                    "with exactly the runes on its plate: " + ForgeRunes.forged(weapon));
            ServerPlayer player = holding(helper, given, "forge-runes-8");
            ForgeComboService.onStrike(player, PRESS);
            helper.assertTrue(strikes(helper, player) > 0, "and it swings as forged");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "forge_runes_9")
    public static void aRuneExampleCutIntoAForgedWeaponKeepsThatWeaponsRunes(GameTestHelper helper) {
        helper.runAtTickTime(1, () -> {
            ItemStack stack = new ItemStack(Items.IRON_SWORD);
            ForgedWeapon frost = new ForgedWeapon(ForgeIds.id("frost"), ForgeGrade.MASTER, Optional.empty(),
                    List.of(ForgeIds.id("thrust")), List.of(), List.of(ForgeIds.id("thrust")), 70, 0L);
            ForgedWeapons.write(stack, frost);
            com.efkrdnz.magical.inscription.examples.ExampleItems.cut(stack, example(helper, "runes_01_sneak_reach"), "test",
                    UUID.randomUUID());
            Design plate = Inscription.of(stack).design();
            java.util.Map<String, Integer> laid = new java.util.HashMap<>();
            for (int cell : plate.cellsOf(MarkKind.RUNE)) {
                laid.merge(RuneIndex.id(plate.at(cell).value()), 1, Integer::sum);
            }
            helper.assertTrue(laid.equals(java.util.Map.of("master", 1, "frost", 1, "thrust", 1)),
                    "the plate holds the weapon's own runes and no others: " + laid);
            helper.assertTrue(ForgeRunes.forged(ForgedWeapons.get(stack).orElseThrow()).equals(laid),
                    "and the weapon is what its plate says");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "forge_runes_10")
    public static void aFormBurnsWithItsOwnCoreAndNotTheBlades(GameTestHelper helper) {
        // A fire blade whose slash was drawn with a frost core of its own: on the plate, frost after the slash.
        ForgedWeapon weapon = new ForgedWeapon(ForgeIds.id("fire"), ForgeGrade.HIGH, Optional.empty(),
                List.of(ForgeIds.id("slash"), ForgeIds.id("spin")), List.of(),
                List.of(ForgeIds.id("frost"), ForgeIds.id("slash"), ForgeIds.id("spin")), 60, 0L);
        ItemStack stack = new ItemStack(Items.IRON_SWORD);
        ForgedWeapons.write(stack, weapon);
        ServerPlayer player = holding(helper, stack, "forge-runes-10");
        ForgeRunes.inscribe(player, player.getMainHandItem(), weapon);
        helper.runAtTickTime(2, () -> {
            java.util.Map<String, Integer> laid = new java.util.HashMap<>();
            Design plate = Inscription.of(player.getMainHandItem()).design();
            for (int cell : plate.cellsOf(MarkKind.RUNE)) {
                laid.merge(RuneIndex.id(plate.at(cell).value()), 1, Integer::sum);
            }
            helper.assertTrue(laid.getOrDefault("fire", 0) == 1 && laid.getOrDefault("frost", 0) == 1,
                    "the forge lays both cores: " + laid);
            ForgeComboService.onStrike(player, PRESS);
            List<ForgeStrikeEntity> struck = helper.getLevel().getEntitiesOfClass(ForgeStrikeEntity.class,
                    player.getBoundingBox().inflate(16.0D));
            helper.assertTrue(!struck.isEmpty(), "the slash swings");
            helper.assertTrue(struck.get(0).element() == com.efkrdnz.magical.forge.ForgeElementKind.FROST,
                    "the slash burns with its own frost, not the blade's fire: " + struck.get(0).element());
            helper.succeed();
        });
    }
}
