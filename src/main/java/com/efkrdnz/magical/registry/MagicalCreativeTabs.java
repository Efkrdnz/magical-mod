package com.efkrdnz.magical.registry;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.forge.weapon.MagicalWeapons;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class MagicalCreativeTabs {

    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MagicalMod.MODID);

    /**
     * The armoury: every catalogue weapon, in catalogue order, in a tab of its own.
     *
     * <p>Its own tab rather than a pile inside vanilla's COMBAT, because there are three dozen of
     * these and they would bury the vanilla swords under a wall of look-alike sprites.
     *
     * <p>Both the icon and the contents are resolved inside their suppliers rather than captured up
     * front. The tab object is built while the registries are still filling, and an item read any
     * earlier than the moment it is asked for would come back as air.
     */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ARMOURY = TABS.register("armoury",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.magical.armoury"))
                    .icon(() -> new ItemStack(MagicalItems.weapon(MagicalWeapons.STARFALL_BLADE.id()).get()))
                    .displayItems((parameters, output) -> MagicalItems.weapons()
                            .forEach(weapon -> output.accept(weapon.get())))
                    .build());

    /**
     * The decorative blocks, kind by kind and each kind in vanilla's dye order: 128 of them would
     * bury BUILDING_BLOCKS, where a player looks for stone and planks.
     */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> DECOR = TABS.register("decor",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.magical.decor"))
                    .icon(() -> new ItemStack(MagicalDecor.block(com.efkrdnz.magical.block.decor.DecorKind.CRYSTAL,
                            net.minecraft.world.item.DyeColor.PURPLE).get()))
                    .displayItems((parameters, output) -> MagicalDecor.items()
                            .forEach(item -> output.accept(item.get())))
                    .build());

    /** The masonry: each cut and condition as a run of greys, darkest first. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MASONRY = TABS.register("masonry",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.magical.masonry"))
                    .icon(() -> new ItemStack(MagicalDecor.block(new com.efkrdnz.magical.block.decor.Masonry(
                            com.efkrdnz.magical.block.decor.Masonry.Cut.BRICKS,
                            com.efkrdnz.magical.block.decor.Masonry.Shade.SLATE,
                            com.efkrdnz.magical.block.decor.Masonry.Condition.MOSSY)).get()))
                    .displayItems((parameters, output) -> MagicalDecor.masonryItems()
                            .forEach(item -> output.accept(item.get())))
                    .build());

    /** Floor 1's blocks: the stone, crystal and flora of the Torn Firmament. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> FIRMAMENT = TABS.register("torn_firmament",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.magical.torn_firmament"))
                    .icon(() -> new ItemStack(MagicalFirmament.STARMOSS.get()))
                    .displayItems((parameters, output) -> MagicalFirmament.items()
                            .forEach(item -> output.accept(item.get())))
                    .build());

    /**
     * The shader-drawn blocks and the spawners for the drawn effects (Unstable Core, Tower Aura):
     * everything here is a builder's piece rather than survival matter. The blocks stay in their
     * vanilla tabs as well.
     */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> EFFECTS = TABS.register("effects",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.magical.effects"))
                    .icon(() -> new ItemStack(MagicalItems.UNSTABLE_CORE_SPAWNER.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(MagicalItems.ASTRAL_STEP_SLAB.get());
                        output.accept(MagicalItems.NEBULA_VEIL.get());
                        output.accept(MagicalItems.FIRST_CLAY.get());
                        output.accept(MagicalItems.ASTRAL_GATE.get());
                        output.accept(MagicalItems.SACRIFICIAL_CORE.get());
                        output.accept(MagicalItems.UNSTABLE_CORE_SPAWNER.get());
                        output.accept(MagicalItems.TOWER_AURA_SPAWNER.get());
                    })
                    .build());

    /** One of every verse, in catalogue order: the verse items a player otherwise finds. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> VERSES = TABS.register("verses",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.magical.verses"))
                    .icon(() -> com.efkrdnz.magical.item.VerseItem.stackOf(
                            com.efkrdnz.magical.magic.incantation.ProjectileVerses.NEEDLE, 1))
                    .displayItems((parameters, output) -> {
                        for (com.efkrdnz.magical.magic.incantation.StaffTier tier : com.efkrdnz.magical.magic.incantation.StaffTier.values()) {
                            output.accept(MagicalItems.staff(tier).get());
                        }
                        output.accept(MagicalItems.INSCRIPTION_TABLE.get());
                        output.accept(MagicalItems.ETCHING_DUST.get());
                        output.accept(MagicalItems.CASTER_STONE.get());
                        for (int level = 1; level <= 5; level++) {
                            output.accept(MagicalItems.slotCrystal(level).get());
                        }
                        output.accept(MagicalItems.INSCRIBED_SHELL.get());
                        output.accept(MagicalItems.INSCRIBED_SLAB.get());
                        output.accept(MagicalItems.INSCRIBED_CHARM.get());
                        output.accept(MagicalItems.MACHINE_CORE.get());
                        output.accept(MagicalItems.ARCANE_TURRET.get());
                        output.accept(MagicalItems.ARCANE_RELAY.get());
                        output.accept(MagicalItems.MANA_CELL.get());
                        output.accept(MagicalItems.MANA_CONDUIT.get());
                        output.accept(MagicalItems.MANA_KILN.get());
                        output.accept(MagicalItems.LEY_FONT.get());
                        com.efkrdnz.magical.magic.incantation.VerseContent.CATALOGUE.all()
                                .forEach(verse -> output.accept(com.efkrdnz.magical.item.VerseItem.stackOf(verse.id(), 1)));
                    })
                    .build());

    /**
     * Every shipped inscription example, cut into the item it was drawn for. Built on the client from the
     * list the server sends, so it is rebuilt when that list arrives ({@code ClientExamples}).
     */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> INSCRIPTION_EXAMPLES = TABS.register("inscription_examples",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.magical.inscription_examples"))
                    .icon(() -> new net.minecraft.world.item.ItemStack(MagicalItems.INSCRIPTION_TABLE.get()))
                    .displayItems((parameters, output) -> {
                        for (com.efkrdnz.magical.inscription.examples.ExampleShelf.Shelved shelved
                                : com.efkrdnz.magical.inscription.examples.ExampleShelf.shown()) {
                            output.accept(com.efkrdnz.magical.inscription.examples.ExampleItems.cut(shelved.entry()));
                        }
                    })
                    .build());

    private MagicalCreativeTabs() {}

    public static void register(IEventBus modEventBus) {
        TABS.register(modEventBus);
        modEventBus.addListener(MagicalCreativeTabs::addToVanillaTabs);
    }

    private static void addToVanillaTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(MagicalItems.ASTRAL_STEP_SLAB);
            event.accept(MagicalItems.NEBULA_VEIL);
        }
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(MagicalItems.ASTRAL_GATE);
            event.accept(MagicalItems.SACRIFICIAL_CORE);
            event.accept(MagicalItems.TRAINING_DUMMY);
        }
        if (event.getTabKey() == CreativeModeTabs.OP_BLOCKS && event.hasPermissions()) {
            event.accept(MagicalItems.BATTLE_WAND);
        }
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(MagicalItems.GOLEM_SPAWN_EGG);
            event.accept(MagicalItems.GOLEM_TITAN_SPAWN_EGG);
            event.accept(MagicalItems.LACUNA_SPAWN_EGG);
            event.accept(MagicalItems.HOLLOW_STAR);
            event.accept(MagicalItems.LACUNA_HEART);
        }
    }
}
