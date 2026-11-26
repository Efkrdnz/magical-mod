package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.verse.VerseBodyEntity;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.inscription.core.Charge;
import com.efkrdnz.magical.inscription.core.Design;
import com.efkrdnz.magical.inscription.core.Drawing;
import com.efkrdnz.magical.inscription.core.Facing;
import com.efkrdnz.magical.inscription.core.Mark;
import com.efkrdnz.magical.inscription.core.MarkKind;
import com.efkrdnz.magical.inscription.core.Part;
import com.efkrdnz.magical.inscription.core.PlateKind;
import com.efkrdnz.magical.inscription.core.Preset;
import com.efkrdnz.magical.inscription.core.Spell;
import com.efkrdnz.magical.inscription.core.Trigger;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.SpaceAuthorityService;
import com.efkrdnz.magical.magic.SpaceRuleCategory;
import com.efkrdnz.magical.magic.SpaceRuleOperation;
import com.efkrdnz.magical.magic.SpaceTargetGroup;
import com.efkrdnz.magical.magic.physics.SpaceDomains;
import com.efkrdnz.magical.magic.physics.SpaceMagic;
import com.efkrdnz.magical.network.InscriptionActPayload.Act;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalBlocks;
import com.efkrdnz.magical.registry.MagicalDataComponents;
import com.efkrdnz.magical.registry.MagicalEntities;
import com.efkrdnz.magical.registry.MagicalItems;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What is cut into things that are not weapons, and skills kept in anything. */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class InscriptionCarryGameTests {
    private static final String TEMPLATE = "unwaking_empty";
    private static final BlockPos STAND = new BlockPos(3, 2, 3);
    private static final ResourceLocation GLINT = MagicContent.GLINT.id();

    private InscriptionCarryGameTests() {
    }

    private static PlayerMagicState state(ServerPlayer player) {
        return player.getData(MagicalAttachments.MAGIC_STATE);
    }

    /** A player with nothing on them. The server's own tick runs their items. */
    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = GameTestPlayers.survival(helper, STAND, "inscription-carry-test");
        InscriptionRuntimes.forget(player);
        player.getInventory().clearContent();
        player.getInventory().selected = 0;
        return player;
    }

    private static ItemStack cut(Item item, Drawing drawing) {
        ItemStack stack = new ItemStack(item);
        stack.set(MagicalDataComponents.INSCRIPTION.get(), new Inscription(UUID.randomUUID(), "", drawing));
        return stack;
    }

    private static ItemStack filled(Item item, Preset preset) {
        return filled(cut(item, preset.drawing()));
    }

    private static ItemStack filled(ItemStack stack) {
        ChargeCodec.set(stack, Charge.EMPTY.filled(ChargeCodec.circuit(stack)));
        return stack;
    }

    private static int full(ItemStack stack) {
        Part battery = ChargeCodec.circuit(stack).parts().stream().filter(Part::holdsSlots).findFirst().orElseThrow();
        return ChargeCodec.of(stack).full(battery);
    }

    /** Every body of verse they have fired since, by id. */
    private static Set<Integer> fired(GameTestHelper helper, ServerPlayer player) {
        Set<Integer> seen = new HashSet<>();
        helper.onEachTick(() -> VerseBodyEntity.ownedBy(helper.getLevel(), player, player.getBoundingBox().inflate(24.0D))
                .forEach(body -> seen.add(body.getId())));
        return seen;
    }

    private static List<ThrownShellEntity> shells(GameTestHelper helper, ServerPlayer player) {
        AABB round = player.getBoundingBox().inflate(32.0D);
        return helper.getLevel().getEntities(MagicalEntities.THROWN_SHELL.get(), round, shell -> shell.isOwnedBy(player));
    }

    /** A slot of this level, behind the key, and one skill. */
    private static Drawing keeping(String skill, int level) {
        PlateKind blade = PlateKind.BLADE;
        Design design = Design.empty(blade)
                .put(blade.cell(0, 2), Mark.of(MarkKind.END, Facing.EAST, 0))
                .put(blade.cell(1, 2), Mark.of(MarkKind.CAPACITOR, Facing.EAST, level))
                .put(blade.cell(2, 2), Mark.of(MarkKind.CONTACT, Facing.EAST, Trigger.BUTTON.ordinal()))
                .put(blade.cell(3, 2), Mark.caster(level, Spell.skill(skill), Facing.EAST))
                .put(blade.cell(4, 2), Mark.of(MarkKind.END, Facing.EAST, 0));
        return Drawing.blank(blade).with(design);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "inscription_carry_1")
    public static void aSkillNobodyKnowsIsCastForASlotAndSetsTheOneClock(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack staff = filled(Items.BOW, Preset.KEPT_GLINT);
        player.setItemInHand(InteractionHand.MAIN_HAND, staff);
        state(player).setMana(3);
        helper.assertFalse(state(player).hasUnlocked(GLINT), "this player knows it");
        helper.runAtTickTime(6, () -> InscriptionKey.act(player, Act.DOWN));
        helper.runAtTickTime(26, () -> {
            helper.assertTrue(state(player).isSkillOnCooldown(GLINT), "the clock of it was not set");
            helper.assertTrue(full(staff) == 3, "one slot is a cast, and the clock holds the next: " + full(staff));
            helper.assertTrue(state(player).mana() >= 3, "it took mana");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "inscription_carry_2")
    public static void aSkillThatComesToNothingGivesItsSlotBack(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack sword = filled(cut(Items.NETHERITE_SWORD, keeping("magical:wildfire", 1)));
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        helper.runAtTickTime(2, () -> {
            SpaceAuthorityService.raiseDebugSubspace(player, 6.0F, true);
            SpaceAuthorityService.applyDebugRule(player, SpaceRuleCategory.AIR_RESISTANCE, SpaceRuleOperation.VACUUM, SpaceTargetGroup.EVERYTHING);
            helper.assertTrue(SpaceMagic.refusesCast(player, state(player), MagicContent.WILDFIRE), "there was air here from the first");
        });
        helper.runAtTickTime(6, () -> InscriptionKey.act(player, Act.DOWN));
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(SpaceMagic.refusesCast(player, state(player), MagicContent.WILDFIRE), "there is air here: "
                    + SpaceDomains.any(player.level()));
            helper.assertTrue(full(sword) == 1, "a fire that cannot burn here cost its slot");
            helper.assertFalse(state(player).isSkillOnCooldown(MagicContent.WILDFIRE.id()), "and set the clock");
            SpaceAuthorityService.closeAllDomains(player, state(player), false);
        });
        helper.runAtTickTime(76, () -> {
            helper.assertTrue(full(sword) == 0, "and in air it does not burn: " + full(sword));
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "inscription_carry_3")
    public static void aChestplateRunsWhileItIsWornAndNotInTheHand(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack chest = filled(Items.NETHERITE_CHESTPLATE, Preset.LAST_DOOR);
        Set<Integer> fired = fired(helper, player);
        player.setItemInHand(InteractionHand.MAIN_HAND, chest);
        player.setHealth(2.0F);
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(fired.isEmpty() && full(chest) == 1, "it ran in the hand");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.setItemSlot(EquipmentSlot.CHEST, chest);
            player.setHealth(2.0F);
        });
        helper.runAtTickTime(60, () -> {
            helper.assertTrue(full(chest) == 0, "its door is shut");
            helper.assertTrue(!fired.isEmpty(), "and it cast nothing");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "inscription_carry_4")
    public static void aCharmIsWorkedByTheKeyFromTheHotbar(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack charm = filled(MagicalItems.INSCRIBED_CHARM.get(), Preset.STEPPING_STONE);
        player.getInventory().setItem(5, charm);
        player.getInventory().setItem(20, filled(MagicalItems.INSCRIBED_CHARM.get(), Preset.STEPPING_STONE));
        player.setYRot(135.0F);
        helper.runAtTickTime(6, () -> InscriptionKey.act(player, Act.DOWN));
        helper.runAtTickTime(14, () -> InscriptionKey.act(player, Act.UP));
        helper.runAtTickTime(36, () -> {
            helper.assertTrue(full(charm) == 1, "a press is a slot: " + full(charm));
            helper.assertTrue(full(player.getInventory().getItem(20)) == 2, "one in the pack ran");
            helper.succeed();
        });
    }

    private static InscribedSlabBlockEntity slab(GameTestHelper helper, BlockPos at, ServerPlayer placer, Preset preset) {
        BlockPos floor = BlockPos.containing(GameTestPlayers.onFloor(helper, at));
        helper.getLevel().setBlockAndUpdate(floor,
                MagicalBlocks.INSCRIBED_SLAB.get().defaultBlockState().setValue(InscribedSlabBlock.FACING, Direction.UP));
        InscribedSlabBlockEntity slab = (InscribedSlabBlockEntity) helper.getLevel().getBlockEntity(floor);
        slab.place(filled(MagicalItems.INSCRIBED_SLAB.get(), preset), placer);
        return slab;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 260, batch = "inscription_carry_5")
    public static void aSlabRunsWhenItIsSteppedOnAndItsPlacerIsThere(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        BlockPos near = new BlockPos(1, 2, 1);
        BlockPos far = new BlockPos(1, 2, 4);
        InscribedSlabBlockEntity own = slab(helper, near, player, Preset.METRONOME);
        InscribedSlabBlockEntity nobodys = slab(helper, far, null, Preset.METRONOME);
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(full(own.stack()) == 6, "it ran with nothing on it");
            helper.spawnWithNoFreeWill(EntityType.HUSK, near);
            helper.spawnWithNoFreeWill(EntityType.HUSK, far);
        });
        helper.runAtTickTime(200, () -> {
            helper.assertTrue(full(own.stack()) < 6, "it was stepped on and did nothing");
            helper.assertTrue(full(nobodys.stack()) == 6, "one whose placer is away ran");
            int left = full(own.stack());
            BlockPos at = own.getBlockPos();
            helper.getLevel().destroyBlock(at, true);
            List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(2.0D));
            helper.assertTrue(dropped.size() == 1 && full(dropped.getFirst().getItem()) == left, "it did not drop as it was");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 140, batch = "inscription_carry_6")
    public static void aFuseLitInTheHandGoesOnInTheAir(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack shell = filled(MagicalItems.INSCRIBED_SHELL.get(), Preset.SLOW_FRUIT);
        player.setItemInHand(InteractionHand.MAIN_HAND, shell);
        player.setXRot(80.0F);
        helper.runAtTickTime(4, () -> InscriptionKey.act(player, Act.DOWN_SNEAKING));
        helper.runAtTickTime(6, () -> InscriptionKey.act(player, Act.UP));
        helper.runAtTickTime(56, () -> {
            helper.assertTrue(ChargeCodec.of(shell).pulled(), "its pin is in");
            shell.getItem().releaseUsing(shell, helper.getLevel(), player, 0);
            helper.assertTrue(player.getMainHandItem().isEmpty(), "it is still in the hand");
            helper.assertTrue(shells(helper, player).size() == 1, "nothing was thrown");
        });
        helper.runAtTickTime(64, () -> helper.assertTrue(shells(helper, player).size() == 1, "it was gone at once"));
        helper.runAtTickTime(104, () -> {
            helper.assertTrue(shells(helper, player).isEmpty(), "its fuse began again when it was thrown: "
                    + shells(helper, player).stream().map(one -> one.position() + " " + one.tickCount + " " + ChargeCodec.of(one.getItem())).toList());
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 140, batch = "inscription_carry_7")
    public static void thrownWithItsPinItLiesThereAndIsPickedUp(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack shell = filled(MagicalItems.INSCRIBED_SHELL.get(), Preset.SLOW_FRUIT);
        player.setItemInHand(InteractionHand.MAIN_HAND, shell);
        player.setXRot(80.0F);
        helper.runAtTickTime(4, () -> shell.getItem().releaseUsing(shell, helper.getLevel(), player, 0));
        helper.runAtTickTime(110, () -> {
            List<ThrownShellEntity> lying = shells(helper, player);
            helper.assertTrue(lying.size() == 1 && lying.getFirst().isLying(), "it does not lie there");
            lying.getFirst().playerTouch(player);
            ItemStack back = player.getInventory().getItem(0);
            helper.assertTrue(back.is(MagicalItems.INSCRIBED_SHELL.get()) && full(back) == 1, "it is not back with its slot");
            helper.assertTrue(shells(helper, player).isEmpty(), "and is there still");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "inscription_carry_8")
    public static void aShellSpentInTheHandIsGoneFromIt(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, filled(MagicalItems.INSCRIBED_SHELL.get(), Preset.SLOW_FRUIT));
        player.setInvulnerable(true);
        helper.runAtTickTime(4, () -> InscriptionKey.act(player, Act.DOWN_SNEAKING));
        helper.runAtTickTime(6, () -> InscriptionKey.act(player, Act.UP));
        helper.runAtTickTime(94, () -> {
            helper.assertTrue(player.getMainHandItem().isEmpty(), "it went off and is there still");
            helper.succeed();
        });
    }
}
