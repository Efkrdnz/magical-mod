package com.efkrdnz.magical.registry;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.forge.weapon.MagicalWeapons;
import com.efkrdnz.magical.forge.weapon.WeaponDefinition;
import com.efkrdnz.magical.item.EffectSpawnKind;
import com.efkrdnz.magical.item.EffectSpawnerItem;
import com.efkrdnz.magical.item.MagicalWeaponItem;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class MagicalItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MagicalMod.MODID);

    public static final DeferredItem<BlockItem> UNWAKING_SHRINE = ITEMS.registerSimpleBlockItem(MagicalBlocks.UNWAKING_SHRINE, new Item.Properties());

    public static final DeferredItem<BlockItem> ASTRAL_STEP_SLAB = ITEMS.registerSimpleBlockItem(
            MagicalBlocks.ASTRAL_STEP_SLAB,
            new Item.Properties());

    public static final DeferredItem<BlockItem> NEBULA_VEIL = ITEMS.registerSimpleBlockItem(
            MagicalBlocks.NEBULA_VEIL,
            new Item.Properties());

    /** First Clay's item: its name is an empty string, so its tooltip has none. */
    public static final DeferredItem<BlockItem> FIRST_CLAY = ITEMS.registerSimpleBlockItem(
            MagicalBlocks.FIRST_CLAY,
            new Item.Properties());

    public static final DeferredItem<BlockItem> ASTRAL_GATE = ITEMS.registerSimpleBlockItem(
            MagicalBlocks.ASTRAL_GATE,
            new Item.Properties());

    public static final DeferredItem<BlockItem> SACRIFICIAL_CORE = ITEMS.registerSimpleBlockItem(
            MagicalBlocks.SACRIFICIAL_CORE,
            new Item.Properties());

    /** Right-click a block to place a practice dummy on it. */
    // One egg for every golem: the attribute is chosen at random and the rank by the difficulty (GolemEntity.finalizeSpawn).
    /** An operator's wand that sets two creatures on each other; in the Operator Utilities tab. */
    public static final DeferredItem<com.efkrdnz.magical.battle.BattleWandItem> BATTLE_WAND =
            ITEMS.registerItem("battle_wand", com.efkrdnz.magical.battle.BattleWandItem::new,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC));
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> GOLEM_SPAWN_EGG =
            ITEMS.registerItem("golem_spawn_egg", p -> new net.minecraft.world.item.SpawnEggItem(MagicalEntities.GOLEM.get(), p), new Item.Properties());
    // A titan of two or three attributes at random (GolemTitanEntity.chooseAtRandom).
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> GOLEM_TITAN_SPAWN_EGG =
            ITEMS.registerItem("golem_titan_spawn_egg", p -> new net.minecraft.world.item.SpawnEggItem(MagicalEntities.GOLEM_TITAN.get(), p), new Item.Properties());
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> LACUNA_SPAWN_EGG =
            ITEMS.registerItem("lacuna_spawn_egg", p -> new net.minecraft.world.item.SpawnEggItem(MagicalEntities.LACUNA.get(), p), new Item.Properties());
    /** Calls the Lacuna (HollowStarItem). */
    public static final DeferredItem<com.efkrdnz.magical.item.HollowStarItem> HOLLOW_STAR =
            ITEMS.registerItem("hollow_star", com.efkrdnz.magical.item.HollowStarItem::new,
                    new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.EPIC));
    /** What the Lacuna leaves when it falls (LacunaHeartItem). */
    public static final DeferredItem<com.efkrdnz.magical.item.LacunaHeartItem> LACUNA_HEART =
            ITEMS.registerItem("lacuna_heart", com.efkrdnz.magical.item.LacunaHeartItem::new,
                    new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.EPIC));
    public static final DeferredItem<com.efkrdnz.magical.item.TrainingDummyItem> TRAINING_DUMMY =
            ITEMS.registerItem("training_dummy", com.efkrdnz.magical.item.TrainingDummyItem::new, new Item.Properties());

    /** A found verse; its component names which. Right-click reads the stack into the Library. */
    public static final DeferredItem<com.efkrdnz.magical.item.VerseItem> VERSE = ITEMS.registerItem("verse",
            com.efkrdnz.magical.item.VerseItem::new,
            new Item.Properties().stacksTo(com.efkrdnz.magical.item.VerseItem.MAX_STACK));

    /** The three blanks of the Inscription Table: made to be cut into and for nothing else. */
    public static final DeferredItem<com.efkrdnz.magical.inscription.InscribedShellItem> INSCRIBED_SHELL = ITEMS.registerItem("inscribed_shell",
            com.efkrdnz.magical.inscription.InscribedShellItem::new, new Item.Properties().stacksTo(1));

    public static final DeferredItem<com.efkrdnz.magical.inscription.InscribedSlabItem> INSCRIBED_SLAB = ITEMS.registerItem("inscribed_slab",
            properties -> new com.efkrdnz.magical.inscription.InscribedSlabItem(MagicalBlocks.INSCRIBED_SLAB.get(), properties),
            new Item.Properties().stacksTo(1).useBlockDescriptionPrefix());

    public static final DeferredItem<com.efkrdnz.magical.inscription.InscribedCharmItem> INSCRIBED_CHARM = ITEMS.registerItem("inscribed_charm",
            com.efkrdnz.magical.inscription.InscribedCharmItem::new, new Item.Properties().stacksTo(1));

    public static final DeferredItem<BlockItem> INSCRIPTION_TABLE = ITEMS.registerSimpleBlockItem(MagicalBlocks.INSCRIPTION_TABLE, new Item.Properties());

    /** The blank a machine runs: engraved at the table, then put into a turret or a relay. */
    public static final DeferredItem<com.efkrdnz.magical.inscription.MachineCoreItem> MACHINE_CORE = ITEMS.registerItem("machine_core",
            com.efkrdnz.magical.inscription.MachineCoreItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<BlockItem> MANA_CONDUIT = ITEMS.registerSimpleBlockItem(MagicalBlocks.MANA_CONDUIT, new Item.Properties());
    public static final DeferredItem<com.efkrdnz.magical.machine.ManaCellItem> MANA_CELL = ITEMS.registerItem("mana_cell",
            properties -> new com.efkrdnz.magical.machine.ManaCellItem(MagicalBlocks.MANA_CELL.get(), properties),
            new Item.Properties().useBlockDescriptionPrefix());
    public static final DeferredItem<BlockItem> MANA_KILN = ITEMS.registerSimpleBlockItem(MagicalBlocks.MANA_KILN, new Item.Properties());
    public static final DeferredItem<BlockItem> LEY_FONT = ITEMS.registerSimpleBlockItem(MagicalBlocks.LEY_FONT, new Item.Properties());
    public static final DeferredItem<BlockItem> ARCANE_TURRET = ITEMS.registerSimpleBlockItem(MagicalBlocks.ARCANE_TURRET, new Item.Properties());
    public static final DeferredItem<BlockItem> ARCANE_RELAY = ITEMS.registerSimpleBlockItem(MagicalBlocks.ARCANE_RELAY, new Item.Properties());

    /** What engraving costs while {@code inscriptionCosts} is on: dust for the cutting, a stone a caster, a crystal a slot. */
    public static final DeferredItem<com.efkrdnz.magical.inscription.InscriptionMaterialItem> ETCHING_DUST = material("etching_dust");
    public static final DeferredItem<com.efkrdnz.magical.inscription.InscriptionMaterialItem> CASTER_STONE = material("caster_stone");
    private static final java.util.List<DeferredItem<com.efkrdnz.magical.inscription.InscriptionMaterialItem>> SLOT_CRYSTALS = java.util.List.of(
            material("slot_crystal_1"), material("slot_crystal_2"), material("slot_crystal_3"), material("slot_crystal_4"), material("slot_crystal_5"));

    private static DeferredItem<com.efkrdnz.magical.inscription.InscriptionMaterialItem> material(String path) {
        return ITEMS.registerItem(path, com.efkrdnz.magical.inscription.InscriptionMaterialItem::new, new Item.Properties());
    }

    /** The crystal a slot of this level, I to V, is cut with. */
    public static DeferredItem<com.efkrdnz.magical.inscription.InscriptionMaterialItem> slotCrystal(int level) {
        return SLOT_CRYSTALS.get(Math.max(1, Math.min(5, level)) - 1);
    }

    /** The staffs, one per tier, worst first: held, they imbue every incantation press. */
    private static final java.util.Map<com.efkrdnz.magical.magic.incantation.StaffTier, DeferredItem<com.efkrdnz.magical.item.StaffItem>> STAFFS =
            staffs();

    private static java.util.Map<com.efkrdnz.magical.magic.incantation.StaffTier, DeferredItem<com.efkrdnz.magical.item.StaffItem>> staffs() {
        java.util.Map<com.efkrdnz.magical.magic.incantation.StaffTier, DeferredItem<com.efkrdnz.magical.item.StaffItem>> staffs =
                new java.util.EnumMap<>(com.efkrdnz.magical.magic.incantation.StaffTier.class);
        for (com.efkrdnz.magical.magic.incantation.StaffTier tier : com.efkrdnz.magical.magic.incantation.StaffTier.values()) {
            Item.Properties properties = new Item.Properties().stacksTo(1);
            if (tier == com.efkrdnz.magical.magic.incantation.StaffTier.NETHERITE) {
                properties = properties.fireResistant();
            }
            Item.Properties fixed = properties;
            staffs.put(tier, ITEMS.registerItem(tier.itemPath(), p -> new com.efkrdnz.magical.item.StaffItem(tier, p), fixed));
        }
        return java.util.Collections.unmodifiableMap(staffs);
    }

    public static DeferredItem<com.efkrdnz.magical.item.StaffItem> staff(com.efkrdnz.magical.magic.incantation.StaffTier tier) {
        return STAFFS.get(tier);
    }

    /** Right-click a block, fill in the NBT properties, place an Unstable Core (creative with cheats). */
    public static final DeferredItem<EffectSpawnerItem> UNSTABLE_CORE_SPAWNER = effectSpawner(EffectSpawnKind.UNSTABLE_CORE);

    /** The same for a dungeon tower's flux aura. */
    public static final DeferredItem<EffectSpawnerItem> TOWER_AURA_SPAWNER = effectSpawner(EffectSpawnKind.TOWER_AURA);

    private static DeferredItem<EffectSpawnerItem> effectSpawner(EffectSpawnKind kind) {
        return ITEMS.registerItem(kind.path() + "_spawner", properties -> new EffectSpawnerItem(kind, properties),
                new Item.Properties().stacksTo(1));
    }

    /**
     * The catalogue weapons, in {@link MagicalWeapons#orderedIds()} order.
     *
     * <p>Registered in a loop rather than one field each: the catalogue is meant to grow by someone
     * adding a row to {@code MagicalWeapons}, and a matching field here would be a second place to
     * remember. Anything needing one by name looks it up with {@link #weapon(ResourceLocation)}.
     */
    private static final Map<ResourceLocation, DeferredItem<MagicalWeaponItem>> WEAPONS = registerWeapons();

    private static Map<ResourceLocation, DeferredItem<MagicalWeaponItem>> registerWeapons() {
        Map<ResourceLocation, DeferredItem<MagicalWeaponItem>> map = new LinkedHashMap<>();
        for (ResourceLocation id : MagicalWeapons.orderedIds()) {
            WeaponDefinition definition = MagicalWeapons.get(id).orElseThrow();
            map.put(id, ITEMS.registerItem(definition.path(),
                    properties -> new MagicalWeaponItem(definition,
                            MagicalWeaponItem.propertiesFor(definition, properties))));
        }
        return Collections.unmodifiableMap(map);
    }

    /** The registered item for a catalogue id, or null for an id no longer in the catalogue. */
    public static DeferredItem<MagicalWeaponItem> weapon(ResourceLocation id) {
        return WEAPONS.get(id);
    }

    /** Every catalogue weapon, in catalogue order. */
    public static Collection<DeferredItem<MagicalWeaponItem>> weapons() {
        return WEAPONS.values();
    }

    private MagicalItems() {}

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
