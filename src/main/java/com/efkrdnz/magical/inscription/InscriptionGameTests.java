package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.MagicalConfig;
import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.classes.MagicalClasses;
import com.efkrdnz.magical.entity.ForgeStrikeEntity;
import com.efkrdnz.magical.forge.BlacksmithForgeService;
import com.efkrdnz.magical.forge.ForgeIds;
import com.efkrdnz.magical.forge.chain.ForgeGrade;
import com.efkrdnz.magical.forge.ForgedWeapon;
import com.efkrdnz.magical.forge.ForgedWeapons;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.inscription.core.Design;
import com.efkrdnz.magical.inscription.core.Drawing;
import com.efkrdnz.magical.inscription.core.Facing;
import com.efkrdnz.magical.inscription.core.Mark;
import com.efkrdnz.magical.inscription.core.PlateKind;
import com.efkrdnz.magical.inscription.core.Preset;
import com.efkrdnz.magical.inscription.core.Spell;
import com.efkrdnz.magical.item.VerseItem;
import com.efkrdnz.magical.magic.ForgeComboService;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.incantation.ProjectileVerses;
import com.efkrdnz.magical.forge.menu.BlacksmithForgeMenu;
import com.efkrdnz.magical.network.ForgeStrikePayload;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalDataComponents;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The table's server half, and where it stands in front of the forge. What a design does is held by the unit tests. */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class InscriptionGameTests {
    private static final String TEMPLATE = "unwaking_empty";
    private static final BlockPos STAND = new BlockPos(2, 2, 2);
    private static final ResourceLocation NEEDLE = ProjectileVerses.NEEDLE;
    private static final int SLOT = 0;

    private InscriptionGameTests() {
    }

    private static PlayerMagicState state(ServerPlayer player) {
        return player.getData(MagicalAttachments.MAGIC_STATE);
    }

    private static ServerPlayer holding(GameTestHelper helper, ItemStack stack) {
        ServerPlayer player = GameTestPlayers.survival(helper, STAND, "inscription-test");
        state(player).grimoire().clear();
        player.getInventory().selected = SLOT;
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlacksmithForgeService.forget(player);
        return player;
    }

    private static InscriptionService.Result cut(ServerPlayer player, Drawing drawing) {
        return InscriptionService.cut(player, SLOT, BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()), drawing);
    }

    private static Drawing caster(int level, Spell spell) {
        return Drawing.blank(PlateKind.BLADE).with(Design.empty(PlateKind.BLADE).put(PlateKind.BLADE.cell(8, 2), Mark.caster(level, spell, Facing.EAST)));
    }

    private static int needles(ServerPlayer player) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            count += NEEDLE.equals(VerseItem.verseOf(stack)) ? stack.getCount() : 0;
        }
        return count;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "inscription_1")
    public static void cuttingTakesItsVersesAndScrapingGivesThemBack(GameTestHelper helper) {
        ServerPlayer player = holding(helper, new ItemStack(Items.IRON_SWORD));
        helper.runAtTickTime(1, () -> {
            helper.assertTrue(cut(player, Preset.SPARK_EDGE.drawing()).key().endsWith("no_copy"), "no needle, nothing cut");
            helper.assertFalse(Inscription.has(player.getMainHandItem()), "and the sword is as it was");
            int wants = EngraverBook.copies(Preset.SPARK_EDGE.drawing().design()).get(NEEDLE);
            state(player).grimoire().library().add(NEEDLE, wants);
            InscriptionService.Result result = cut(player, Preset.SPARK_EDGE.drawing());
            helper.assertTrue(result.cut(), "it is cut: " + result.key());
            helper.assertTrue(state(player).grimoire().library().owned(NEEDLE) == 0, "the needles are in the sword");
            helper.assertTrue(cut(player, Preset.SPARK_EDGE.drawing().named("Again")).cut(), "cut over itself it needs no more");
            helper.assertTrue(needles(player) == 0, "and gives none back");
            helper.assertTrue(cut(player, Drawing.blank(PlateKind.BLADE)).key().endsWith("scraped"), "scraped");
            helper.assertFalse(Inscription.has(player.getMainHandItem()), "clean");
            helper.assertTrue(needles(player) == wants, "the needles are back, in the hand");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "inscription_2")
    public static void aSkillHasToBeHadAndBeOfItsLevel(GameTestHelper helper) {
        ServerPlayer player = holding(helper, new ItemStack(Items.NETHERITE_SWORD));
        helper.runAtTickTime(1, () -> {
            ResourceLocation id = com.efkrdnz.magical.magic.MagicContent.allSkills().stream()
                    .filter(skill -> skill.tier() == 0 && EngraverBook.castable(skill)).findFirst().orElseThrow().id();
            Spell spell = Spell.skill(id.toString());
            helper.assertTrue(cut(player, caster(1, spell)).key().endsWith("no_skill"), "not had");
            state(player).unlock(id);
            helper.assertTrue(cut(player, caster(2, spell)).key().endsWith("wrong_level"), "not of that level");
            helper.assertTrue(cut(player, caster(1, spell)).cut(), "had, and of its level");
            helper.assertTrue(cut(player, caster(1, Spell.skill("magical:manipulate_space"))).key().endsWith("not_castable"), "no Authority");
            helper.assertTrue(cut(player, caster(1, Spell.skill("magical:nothing_at_all"))).key().endsWith("not_castable"), "nor what is not there");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "inscription_3")
    public static void whatTheMaterialCannotCarryIsNotCut(GameTestHelper helper) {
        ServerPlayer player = holding(helper, new ItemStack(Items.WOODEN_SWORD));
        helper.runAtTickTime(1, () -> {
            helper.assertTrue(cut(player, caster(3, Spell.NONE)).key().endsWith("level_too_high"), "wood does not carry III");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_SWORD));
            helper.assertTrue(cut(player, caster(3, Spell.NONE)).cut(), "netherite does");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "inscription_4")
    public static void theItemHasToBeTheOneThatWasAskedFor(GameTestHelper helper) {
        ServerPlayer player = holding(helper, new ItemStack(Items.IRON_SWORD));
        ResourceLocation sword = BuiltInRegistries.ITEM.getKey(Items.IRON_SWORD);
        helper.runAtTickTime(1, () -> {
            Drawing drawing = caster(1, Spell.NONE);
            helper.assertFalse(InscriptionService.cut(player, 4, sword, drawing).cut(), "nothing in that slot");
            helper.assertFalse(InscriptionService.cut(player, -1, sword, drawing).cut(), "no such slot");
            helper.assertFalse(InscriptionService.cut(player, 9999, sword, drawing).cut(), "no such slot either");
            helper.assertFalse(InscriptionService.cut(player, SLOT, BuiltInRegistries.ITEM.getKey(Items.BOW), drawing).cut(), "another item");
            helper.assertTrue(cut(player, Drawing.blank(PlateKind.BOSS)).key().endsWith("wrong_plate"), "another plate");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
            helper.assertFalse(cut(player, drawing).cut(), "a stick takes nothing");
            ItemStack many = new ItemStack(Items.IRON_SWORD);
            many.setCount(2);
            player.setItemInHand(InteractionHand.MAIN_HAND, many);
            helper.assertFalse(cut(player, drawing).cut(), "nor does more than one at once");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "inscription_5")
    public static void anInscriptionIsSavedWithItsItem(GameTestHelper helper) {
        ServerPlayer player = holding(helper, new ItemStack(Items.SHIELD));
        helper.runAtTickTime(1, () -> {
            player.getMainHandItem().set(MagicalDataComponents.INSCRIPTION.get(),
                    new Inscription(UUID.randomUUID(), "someone", Preset.RING_OF_ANSWER.drawing()));
            RegistryOps<net.minecraft.nbt.Tag> ops = RegistryOps.create(NbtOps.INSTANCE, helper.getLevel().registryAccess());
            ItemStack read = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, player.getMainHandItem()).getOrThrow()).getOrThrow();
            Inscription back = Inscription.of(read);
            helper.assertTrue(back != null && back.drawing().equals(Preset.RING_OF_ANSWER.drawing()), "as it was cut");
            helper.assertTrue("someone".equals(back.engraver()), "and by whom");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "inscription_8")
    public static void anInscriptionNobodyCanReadDoesNotTakeItsItemWithIt(GameTestHelper helper) {
        ServerPlayer player = holding(helper, new ItemStack(Items.IRON_SWORD));
        helper.runAtTickTime(1, () -> {
            player.getMainHandItem().set(MagicalDataComponents.INSCRIPTION.get(),
                    new Inscription(UUID.randomUUID(), "", Preset.SPARK_EDGE.drawing()));
            RegistryOps<net.minecraft.nbt.Tag> ops = RegistryOps.create(NbtOps.INSTANCE, helper.getLevel().registryAccess());
            net.minecraft.nbt.CompoundTag saved = (net.minecraft.nbt.CompoundTag) ItemStack.CODEC.encodeStart(ops, player.getMainHandItem()).getOrThrow();
            saved.getCompound("components").getCompound("magical:inscription").putString("design", "{\"magical_inscription\": 99}");
            ItemStack read = ItemStack.CODEC.parse(ops, saved).getOrThrow();
            helper.assertTrue(read.is(Items.IRON_SWORD), "the sword is there");
            helper.assertFalse(Inscription.has(read), "with nothing on it that counts");
            String again = ItemStack.CODEC.encodeStart(ops, read).getOrThrow().toString();
            helper.assertTrue(again.contains("99"), "and what is written is written back as it was: " + again);
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "inscription_6")
    public static void theTableStandsWhereTheForgeDidWhileTheConfigSaysSo(GameTestHelper helper) {
        ServerPlayer player = holding(helper, ItemStack.EMPTY);
        state(player).unlockClass(MagicalClasses.BLACKSMITH);
        helper.runAtTickTime(1, () -> {
            helper.assertTrue(InscriptionService.replacesForge(), "it stands there to begin with");
            BlacksmithForgeService.open(player);
            helper.assertTrue(player.containerMenu == player.inventoryMenu, "no forge opens");
            MagicalConfig.INSCRIPTION_REPLACES_FORGE.set(false);
            try {
                BlacksmithForgeService.forget(player);
                BlacksmithForgeService.open(player);
                helper.assertTrue(player.containerMenu instanceof BlacksmithForgeMenu, "and with it off the forge is back");
                player.closeContainer();
            } finally {
                MagicalConfig.INSCRIPTION_REPLACES_FORGE.set(true);
            }
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "inscription_7")
    public static void anInscribedWeaponPlaysNoForgedForm(GameTestHelper helper) {
        ItemStack stack = new ItemStack(Items.IRON_SWORD);
        ForgedWeapons.write(stack, new ForgedWeapon(ForgeIds.id("fire"), ForgeGrade.values()[0], Optional.empty(),
                List.of(ForgeIds.id("slash")), List.of(), List.of(), 50, 0L));
        ServerPlayer player = holding(helper, stack);
        stack.set(MagicalDataComponents.INSCRIPTION.get(), new Inscription(UUID.randomUUID(), "", Preset.SPARK_EDGE.drawing()));
        ForgeStrikePayload press = new ForgeStrikePayload(ForgeStrikePayload.PRESS, true, 0);
        helper.runAtTickTime(2, () -> {
            ForgeComboService.onStrike(player, press);
            helper.assertTrue(strikes(helper, player) == 0, "the forge is quiet");
            player.getMainHandItem().remove(MagicalDataComponents.INSCRIPTION.get());
        });
        helper.runAtTickTime(20, () -> {
            ForgeComboService.onStrike(player, press);
            helper.assertTrue(strikes(helper, player) > 0, "and is heard again once it is scraped");
            helper.succeed();
        });
    }

    private static int strikes(GameTestHelper helper, ServerPlayer player) {
        return helper.getLevel().getEntitiesOfClass(ForgeStrikeEntity.class, player.getBoundingBox().inflate(16.0D)).size();
    }
}
