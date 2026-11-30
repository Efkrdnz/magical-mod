package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.verse.VerseBodyEntity;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.inscription.core.Charge;
import com.efkrdnz.magical.inscription.core.Circuit;
import com.efkrdnz.magical.inscription.core.Design;
import com.efkrdnz.magical.inscription.core.Drawing;
import com.efkrdnz.magical.inscription.core.Facing;
import com.efkrdnz.magical.inscription.core.Mark;
import com.efkrdnz.magical.inscription.core.MarkKind;
import com.efkrdnz.magical.inscription.core.Part;
import com.efkrdnz.magical.inscription.core.PlateKind;
import com.efkrdnz.magical.inscription.core.Preset;
import com.efkrdnz.magical.inscription.core.Spell;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.status.MagicStatus;
import com.efkrdnz.magical.magic.status.MagicStatusService;
import com.efkrdnz.magical.network.InscriptionActPayload.Act;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalDataComponents;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Inscribed items at work in a live level. What a circuit does with charge is held by the unit tests. */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class InscriptionRunGameTests {
    private static final String TEMPLATE = "unwaking_empty";
    private static final BlockPos STAND = new BlockPos(3, 2, 3);

    private InscriptionRunGameTests() {
    }

    private static PlayerMagicState state(ServerPlayer player) {
        return player.getData(MagicalAttachments.MAGIC_STATE);
    }

    /** A player with this cut into what they hold. Nobody ticks a test's player, so this does. */
    private static ServerPlayer holding(GameTestHelper helper, Drawing drawing) {
        ServerPlayer player = GameTestPlayers.survival(helper, STAND, "inscription-run-test");
        InscriptionRuntimes.forget(player);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.MAIN_HAND, inscribed(drawing));
        boolean ticked = player.server.getPlayerList().getPlayers().contains(player);
        if (!ticked) {
            helper.onEachTick(() -> InscriptionRuntimes.tick(player));
        }
        return player;
    }

    private static ItemStack inscribed(Drawing drawing) {
        ItemStack stack = new ItemStack(Items.NETHERITE_SWORD);
        stack.set(MagicalDataComponents.INSCRIPTION.get(), new Inscription(UUID.randomUUID(), "", drawing));
        return stack;
    }

    private static void fill(ItemStack stack) {
        ChargeCodec.set(stack, Charge.EMPTY.filled(ChargeCodec.circuit(stack)));
    }

    private static Part battery(ItemStack stack) {
        return ChargeCodec.circuit(stack).parts().stream().filter(Part::holdsSlots).findFirst().orElseThrow();
    }

    private static int full(ItemStack stack) {
        return ChargeCodec.of(stack).full(battery(stack));
    }

    private static int bodies(GameTestHelper helper, ServerPlayer player) {
        return VerseBodyEntity.ownedBy(helper.getLevel(), player, player.getBoundingBox().inflate(24.0D)).size();
    }

    /** Two level III slots straight into a level I caster. */
    private static Drawing wrong() {
        PlateKind blade = PlateKind.BLADE;
        Design design = Design.empty(blade)
                .put(blade.cell(0, 2), Mark.of(MarkKind.END, Facing.EAST, 0))
                .put(blade.cell(1, 2), Mark.of(MarkKind.CAPACITOR, Facing.EAST, 3))
                .put(blade.cell(2, 2), Mark.of(MarkKind.CAPACITOR, Facing.EAST, 3))
                .put(blade.cell(3, 2), Mark.caster(1, Spell.verses("magical:needle"), Facing.EAST))
                .put(blade.cell(4, 2), Mark.of(MarkKind.END, Facing.EAST, 0));
        return Drawing.blank(blade).with(design);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "inscription_run_1")
    public static void aSwingFiresANeedleAndNothingElseDoes(GameTestHelper helper) {
        ServerPlayer player = holding(helper, Preset.SPARK_EDGE.drawing());
        player.setXRot(-60.0F);
        java.util.Set<Integer> seen = new java.util.HashSet<>();
        helper.onEachTick(() -> VerseBodyEntity.ownedBy(helper.getLevel(), player, player.getBoundingBox().inflate(24.0D))
                .forEach(body -> seen.add(body.getId())));
        helper.runAtTickTime(16, () -> {
            helper.assertTrue(seen.isEmpty(), "it fired by itself");
            InscriptionKey.act(player, Act.SWING);
        });
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(seen.size() == 1, "one swing, one needle: " + seen.size());
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "inscription_run_2")
    public static void aTapThrowsTheSwitchAndASlotIsSpent(GameTestHelper helper) {
        ServerPlayer player = holding(helper, Preset.BANKED_EDGE.drawing());
        ItemStack stack = player.getMainHandItem();
        fill(stack);
        helper.runAtTickTime(10, () -> {
            helper.assertTrue(full(stack) == 3, "it spent one with its switch open");
            InscriptionKey.act(player, Act.DOWN);
        });
        helper.runAtTickTime(12, () -> InscriptionKey.act(player, Act.UP));
        helper.runAtTickTime(50, () -> {
            helper.assertTrue(ChargeCodec.of(stack).switched(), "the switch is not thrown");
            helper.assertTrue(full(stack) < 3, "nothing was spent");
            helper.assertTrue(bodies(helper, player) > 0, "and nothing was cast");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "inscription_run_8")
    public static void aKeyPressedBeforeItsFirstTickIsHeard(GameTestHelper helper) {
        ServerPlayer player = holding(helper, Preset.BANKED_EDGE.drawing());
        InscriptionKey.act(player, Act.DOWN);
        InscriptionKey.act(player, Act.UP);
        helper.assertTrue(ChargeCodec.of(player.getMainHandItem()).switched(), "the first tap was lost");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "inscription_run_3")
    public static void aBurstEmptiesItAndKillsNobodyAndBreaksNothing(GameTestHelper helper) {
        ServerPlayer player = holding(helper, wrong());
        ItemStack stack = player.getMainHandItem();
        player.setHealth(4.0F);
        state(player).setBarrier(0);
        BlockPos stone = STAND.offset(1, 0, 0);
        helper.setBlock(stone, Blocks.GLASS);
        Husk near = helper.spawnWithNoFreeWill(EntityType.HUSK, STAND.offset(0, 0, 1));
        float before = near.getHealth();
        fill(stack);
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(ChargeCodec.of(stack).mana().isEmpty(), "there is charge left in it");
            helper.assertTrue(ChargeCodec.of(stack).scorched().contains(PlateKind.BLADE.cell(3, 2)), "nothing is scorched");
            helper.assertTrue(player.isAlive() && player.getHealth() == 1.0F, "the holder has " + player.getHealth());
            helper.assertTrue(near.getHealth() < before, "it hurt nobody near");
            helper.assertBlockPresent(Blocks.GLASS, stone);
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "inscription_run_4")
    public static void itIsPouredWithManaWhileTheKeyIsHeld(GameTestHelper helper) {
        ServerPlayer player = holding(helper, Preset.BANKED_EDGE.drawing());
        ItemStack stack = player.getMainHandItem();
        state(player).setMana(60);
        helper.runAtTickTime(4, () -> InscriptionKey.act(player, Act.DOWN_SNEAKING));
        helper.runAtTickTime(24, () -> {
            InscriptionKey.act(player, Act.UP);
            int poured = ChargeCodec.of(stack).mana(battery(stack));
            helper.assertTrue(poured >= 20 && poured <= 36, "a second poured " + poured);
            helper.assertTrue(state(player).mana() <= 60 - poured + 4, "and cost " + (60 - state(player).mana()));
        });
        helper.runAtTickTime(30, () -> InscriptionKey.act(player, Act.DOWN_SNEAKING));
        helper.runAtTickTime(80, () -> {
            helper.assertTrue(state(player).mana() < InscriptionKey.POUR_A_TICK, "it stopped with mana left: " + state(player).mana());
            helper.assertTrue(full(stack) >= 1, "nothing filled");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "inscription_run_5")
    public static void nothingRunsForWhoMayDoNoMagicAndItEndsWithTheItem(GameTestHelper helper) {
        ServerPlayer player = holding(helper, Preset.SPARK_EDGE.drawing());
        helper.runAtTickTime(6, () -> {
            helper.assertTrue(InscriptionRuntimes.of(player) != null, "it does not run in the hand");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        });
        helper.runAtTickTime(9, () -> {
            helper.assertTrue(InscriptionRuntimes.of(player) == null, "it runs when it is away");
            player.setItemInHand(InteractionHand.MAIN_HAND, inscribed(Preset.SPARK_EDGE.drawing()));
            MagicStatusService.apply(player, MagicStatus.SOULLESS, 40, MagicContent.STARTER_SKILL, player);
        });
        helper.runAtTickTime(14, () -> {
            helper.assertFalse(InscriptionRuntimes.allows(player), "a body with no soul works it");
            helper.assertTrue(InscriptionRuntimes.of(player) == null, "and it ran");
            player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
            helper.assertFalse(InscriptionRuntimes.allows(player), "a spectator works it");
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "inscription_run_6")
    public static void cuttingItAgainMendsItAndKeepsWhatIsInIt(GameTestHelper helper) {
        ServerPlayer player = holding(helper, Preset.BANKED_EDGE.drawing());
        ItemStack stack = player.getMainHandItem();
        EngraverBook.copies(Preset.BANKED_EDGE.drawing().design()).forEach((verse, count) -> state(player).grimoire().library().add(verse, count));
        helper.runAtTickTime(2, () -> {
            Part battery = battery(stack);
            ChargeCodec.set(stack, new Charge(java.util.Map.of(battery.first(), 70), true, true, java.util.Set.of(15)));
            player.getInventory().selected = 0;
            helper.assertTrue(InscriptionService.cut(player, 0, net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()),
                    Preset.BANKED_EDGE.drawing()).cut(), "it is not cut");
            Charge charge = ChargeCodec.of(player.getMainHandItem());
            helper.assertTrue(charge.scorched().isEmpty() && !charge.pulled(), "it is not mended");
            helper.assertTrue(charge.mana(battery) == 70, "it lost what was in it");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "inscription_run_7")
    public static void aChargeIsSavedAndReadAgain(GameTestHelper helper) {
        ItemStack stack = inscribed(Preset.BANKED_EDGE.drawing());
        fill(stack);
        ChargeCodec.set(stack, ChargeCodec.of(stack).switched(true));
        ItemStack again = ItemStack.parse(helper.getLevel().registryAccess(), stack.save(helper.getLevel().registryAccess())).orElseThrow();
        Circuit circuit = ChargeCodec.circuit(again);
        helper.assertTrue(circuit != null && ChargeCodec.of(again).equals(ChargeCodec.of(stack)), "what came back is " + ChargeCodec.of(again));
        helper.succeed();
    }

    /**
     * A blow the barrier takes whole still lands: nothing reaches health, so no damage event
     * carries a number, and Struck used to hear nothing at all. Riposte answers a husk's blow
     * on a full barrier, and the wielder's health never moves.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "inscription_run_9")
    public static void aBlowTheBarrierTakesIsStillABlow(GameTestHelper helper) {
        com.efkrdnz.magical.inscription.core.DesignText.Read riposte;
        try (java.io.InputStream in = InscriptionRunGameTests.class.getResourceAsStream("/data/magical/inscription_designs/riposte.json")) {
            riposte = com.efkrdnz.magical.inscription.core.DesignText.read(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
        } catch (java.io.IOException | NullPointerException missing) {
            helper.fail("riposte.json is not shipped");
            return;
        }
        helper.assertTrue(riposte.ok(), "riposte.json does not read: " + riposte.problem());
        ServerPlayer player = holding(helper, riposte.drawing());
        fill(player.getMainHandItem());
        PlayerMagicState state = state(player);
        Husk husk = helper.spawn(EntityType.HUSK, new BlockPos(3, 2, 6));
        husk.setNoAi(true);
        int[] before = new int[1];
        helper.runAtTickTime(10, () -> {
            before[0] = full(player.getMainHandItem());
            state.setBarrier(1000);
            float health = player.getHealth();
            helper.assertTrue(state.barrier() > 4, "the barrier did not fill: " + state.barrier());
            player.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(husk), 4.0F);
            helper.assertTrue(player.getHealth() == health, "the barrier did not take the blow");
        });
        helper.runAtTickTime(60, () -> {
            // The shard flies into the husk and is gone long before this, so the slot it spent is the proof.
            helper.assertTrue(full(player.getMainHandItem()) < before[0], "a blow on the barrier did not trip Struck");
            helper.succeed();
        });
    }
}
