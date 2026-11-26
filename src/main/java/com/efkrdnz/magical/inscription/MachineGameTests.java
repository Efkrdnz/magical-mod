package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.inscription.core.Charge;
import com.efkrdnz.magical.inscription.examples.ExampleItems;
import com.efkrdnz.magical.inscription.examples.ExampleShelf;
import com.efkrdnz.magical.machine.ManaCellBlockEntity;
import com.efkrdnz.magical.machine.ManaKilnBlock;
import com.efkrdnz.magical.machine.ManaKilnBlockEntity;
import com.efkrdnz.magical.registry.MagicalBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Arcane machinery in a level: a kiln filling a cell, a turret firing at what it sees, a relay passing a signal on. */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class MachineGameTests {
    private static final String TEMPLATE = "unwaking_empty";
    private static final BlockPos STAND = new BlockPos(3, 2, 3);
    private static final float TOUGH = 500.0F;

    private MachineGameTests() {
    }

    private static ServerPlayer owner(GameTestHelper helper) {
        ServerPlayer player = GameTestPlayers.survival(helper, STAND, "machine-test");
        player.getInventory().clearContent();
        return player;
    }

    /** A shipped example, cut into a fresh core. */
    private static ItemStack core(GameTestHelper helper, String name) {
        ExampleShelf.Shelved shelved = ExampleShelf.server().stream().filter(one -> one.key().endsWith(name)).findFirst().orElse(null);
        helper.assertTrue(shelved != null, "no example " + name + " on the shelf");
        return ExampleItems.cut(shelved.entry());
    }

    private static MachineBlockEntity machine(GameTestHelper helper, BlockPos at, net.minecraft.world.level.block.Block block, Direction facing, ItemStack core, ServerPlayer owner) {
        helper.setBlock(at, block.defaultBlockState().setValue(MachineBlock.FACING, facing));
        MachineBlockEntity machine = (MachineBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(at));
        machine.insert(core, owner);
        return machine;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "machine_1")
    public static void aKilnFillsACellThroughAConduit(GameTestHelper helper) {
        BlockPos kilnAt = new BlockPos(1, 2, 1);
        BlockPos cellAt = new BlockPos(3, 2, 1);
        helper.setBlock(kilnAt, MagicalBlocks.MANA_KILN.get().defaultBlockState().setValue(ManaKilnBlock.FACING, Direction.SOUTH));
        helper.setBlock(new BlockPos(2, 2, 1), MagicalBlocks.MANA_CONDUIT.get());
        helper.setBlock(cellAt, MagicalBlocks.MANA_CELL.get());
        ManaKilnBlockEntity kiln = (ManaKilnBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(kilnAt));
        ManaCellBlockEntity cell = (ManaCellBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(cellAt));
        helper.assertTrue(kiln.load(new ItemStack(Items.LAPIS_LAZULI, 4), false) == 4, "the kiln took no lapis");
        helper.assertTrue(kiln.load(new ItemStack(Items.DIRT), false) == 0, "the kiln took dirt");
        helper.runAtTickTime(60, () -> {
            int held = cell.store().held();
            helper.assertTrue(held >= 80 && held <= 160, "the cell holds " + held);
            helper.assertTrue(kiln.fuel().getCount() < 4, "no lapis burned");
            helper.succeed();
        });
    }

    /**
     * A husk too tough to die in the test. A turret whose own husk died would turn on whatever is in
     * range next, and the batches beside this one are in range.
     */
    private static Husk tough(GameTestHelper helper, BlockPos at) {
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, at);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(TOUGH);
        husk.setHealth(TOUGH);
        return husk;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "machine_2")
    public static void aTurretShootsWhatItSees(GameTestHelper helper) {
        ServerPlayer owner = owner(helper);
        BlockPos turretAt = new BlockPos(1, 2, 1);
        MachineBlockEntity turret = machine(helper, turretAt, MagicalBlocks.ARCANE_TURRET.get(), Direction.SOUTH, core(helper, "turret_sentry"), owner);
        Husk husk = tough(helper, new BlockPos(1, 2, 4));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(turret.target() == husk, "it has " + turret.target() + " in its sights"))
                .thenWaitUntil(() -> helper.assertTrue(husk.getHealth() < TOUGH, "the husk is untouched"))
                .thenExecute(() -> helper.setBlock(turretAt, Blocks.AIR))
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 260, batch = "machine_3")
    public static void aVolleyWaitsForMana(GameTestHelper helper) {
        ServerPlayer owner = owner(helper);
        BlockPos turretAt = new BlockPos(1, 2, 1);
        BlockPos cellAt = new BlockPos(0, 2, 1);
        ItemStack volley = core(helper, "turret_volley");
        ChargeCodec.set(volley, Charge.EMPTY);
        machine(helper, turretAt, MagicalBlocks.ARCANE_TURRET.get(), Direction.SOUTH, volley, owner);
        Husk husk = tough(helper, new BlockPos(1, 2, 4));
        helper.startSequence()
                .thenIdle(80)
                .thenExecute(() -> {
                    helper.assertTrue(husk.getHealth() >= TOUGH, "it fired with no mana on its network");
                    helper.setBlock(cellAt, MagicalBlocks.MANA_CELL.get());
                    ((ManaCellBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(cellAt))).store().set(ManaCellBlockEntity.CAPACITY);
                })
                .thenWaitUntil(() -> {
                    helper.assertTrue(husk.getHealth() < TOUGH, "it never fired on the cell's mana");
                    ManaCellBlockEntity cell = (ManaCellBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(cellAt));
                    helper.assertTrue(cell.store().held() < ManaCellBlockEntity.CAPACITY, "it drew nothing from the cell");
                })
                .thenExecute(() -> helper.setBlock(turretAt, Blocks.AIR))
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "machine_4")
    public static void aRelayPassesASignalOutOfItsFront(GameTestHelper helper) {
        ServerPlayer owner = owner(helper);
        BlockPos relayAt = new BlockPos(2, 2, 1);
        BlockPos lampAt = relayAt.east();
        BlockPos backAt = relayAt.west();
        helper.setBlock(lampAt, Blocks.REDSTONE_LAMP);
        machine(helper, relayAt, MagicalBlocks.ARCANE_RELAY.get(), Direction.EAST, core(helper, "relay_repeater"), owner);
        helper.runAtTickTime(10, () -> helper.assertBlockProperty(lampAt, RedstoneLampBlock.LIT, false));
        helper.runAtTickTime(12, () -> helper.setBlock(backAt, Blocks.REDSTONE_BLOCK));
        helper.runAtTickTime(30, () -> {
            helper.assertBlockProperty(relayAt, MachineBlock.POWERED, true);
            helper.assertBlockProperty(lampAt, RedstoneLampBlock.LIT, true);
            helper.setBlock(backAt, Blocks.AIR);
        });
        helper.runAtTickTime(60, () -> {
            helper.assertBlockProperty(relayAt, MachineBlock.POWERED, false);
            helper.assertBlockProperty(lampAt, RedstoneLampBlock.LIT, false);
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "machine_6")
    public static void aPoweredRelayBrokenDropsOnceAndStaysBroken(GameTestHelper helper) {
        ServerPlayer owner = owner(helper);
        BlockPos relayAt = new BlockPos(2, 2, 1);
        machine(helper, relayAt, MagicalBlocks.ARCANE_RELAY.get(), Direction.EAST, core(helper, "relay_inverter"), owner);
        helper.runAtTickTime(20, () -> {
            helper.assertBlockProperty(relayAt, MachineBlock.POWERED, true);
            helper.getLevel().destroyBlock(helper.absolutePos(relayAt), true);
        });
        helper.runAtTickTime(30, () -> {
            helper.assertBlockPresent(Blocks.AIR, relayAt);
            java.util.List<net.minecraft.world.entity.item.ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(
                    net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(helper.absolutePos(relayAt)).inflate(2.0D));
            long relays = dropped.stream().filter(item -> item.getItem().is(MagicalBlocks.ARCANE_RELAY.get().asItem())).count();
            long cores = dropped.stream().filter(item -> Plates.of(item.getItem()) == com.efkrdnz.magical.inscription.core.PlateKind.CORE).count();
            helper.assertTrue(relays == 1 && cores == 1, relays + " relays and " + cores + " cores dropped");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "machine_5")
    public static void aRelayDoesNothingWhileItsOwnerIsAway(GameTestHelper helper) {
        ServerPlayer owner = owner(helper);
        BlockPos relayAt = new BlockPos(2, 2, 1);
        machine(helper, relayAt, MagicalBlocks.ARCANE_RELAY.get(), Direction.EAST, core(helper, "relay_inverter"), owner);
        helper.runAtTickTime(20, () -> {
            helper.assertBlockProperty(relayAt, MachineBlock.POWERED, true);
            helper.getLevel().getServer().getPlayerList().remove(owner);
        });
        helper.runAtTickTime(50, () -> {
            helper.assertBlockProperty(relayAt, MachineBlock.POWERED, false);
            helper.succeed();
        });
    }
}
