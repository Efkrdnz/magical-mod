package com.efkrdnz.magical;

import com.efkrdnz.magical.magic.apex.ApexTerrainMode;
import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class MagicalConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.EnumValue<ApexTerrainMode> APEX_TERRAIN = BUILDER
            .comment("How Tier 5 catastrophes alter terrain. LASTING writes permanently; BORROWED restores; COSMETIC changes no blocks.")
            .comment("Claim mods are consulted through NeoForge break and place events only.")
            .defineEnum("apexTerrain", ApexTerrainMode.LASTING);
    public static final ModConfigSpec.ConfigValue<List<? extends String>> APEX_COSMETIC_DIMENSIONS = BUILDER
            .comment("Dimensions where catastrophe terrain is forced cosmetic.")
            .defineListAllowEmpty("apexCosmeticDimensions",
                    List.of("magical:dungeon_tower", "magical:tower_liminal", "magical:chronos_end"),
                    () -> "minecraft:overworld", value -> value instanceof String string && string.contains(":"));
    public static final ModConfigSpec.ConfigValue<List<? extends String>> SPACE_WALKER_SEALED_DIMENSIONS = BUILDER
            .comment("Dimensions Space Walker's coordinate folds, waypoints and portals can neither reach nor leave (boss and private dimensions).")
            .comment("The short look-blink still works inside them.")
            .defineListAllowEmpty("spaceWalkerSealedDimensions",
                    List.of("magical:chronos_end", "magical:dream", "magical:pocket_space"),
                    () -> "minecraft:overworld", value -> value instanceof String string && string.contains(":"));
    public static final ModConfigSpec.BooleanValue APEX_SPARES_TEAMMATES = BUILDER
            .comment("Whether Tier 5 catastrophes spare scoreboard teammates as well as the caster and owned entities.")
            .define("apexSparesTeammates", false);
    public static final ModConfigSpec.BooleanValue TELEKINESIS_KILL_LEVEL_CHECK = BUILDER
            .comment("Whether Telekinesis' Clench and Clap kill outright only an enemy of a lower level than the wielder.",
                    "Off until enemies have levels of their own: everything they close on dies.")
            .define("telekinesisKillLevelCheck", false);
    public static final ModConfigSpec.BooleanValue TELEKINESIS_KILL_PLAYERS = BUILDER
            .comment("Whether Clench and Clap kill players outright. Off, a player takes their damage instead.")
            .define("telekinesisKillPlayers", false);
    public static final ModConfigSpec.BooleanValue TELEKINESIS_FINISHERS = BUILDER
            .comment("Whether a Brawl blow that kills becomes a finisher. Off, what it kills simply dies.")
            .define("telekinesisFinishers", true);
    public static final ModConfigSpec.BooleanValue INSCRIPTION_REPLACES_FORGE = BUILDER
            .comment("Whether the blacksmith's door opens the Inscription Table instead of the Runeforge, and an inscribed weapon plays no forged form.")
            .define("inscriptionReplacesForge", true);
    public static final ModConfigSpec.BooleanValue INSCRIPTION_COSTS = BUILDER
            .comment("Whether engraving takes etching dust, a caster stone a caster and a slot crystal a slot. Stones and crystals come back out of an item that is cut again without them or scraped clean.")
            .define("inscriptionCosts", false);
    public static final ModConfigSpec.IntValue APEX_BLOCKS_PER_TICK = BUILDER
            .comment("Server-wide block edit budget shared by all live catastrophes.")
            .defineInRange("apexBlocksPerTick", 192, 16, 1024);
    public static final ModConfigSpec.IntValue APEX_CASTS_PER_DIMENSION = BUILDER
            .comment("Maximum simultaneous Tier 5 catastrophes in one dimension.")
            .defineInRange("apexCastsPerDimension", 3, 1, 16);
    public static final ModConfigSpec.IntValue PRIMORDIAL_MILLIS_PER_TICK = BUILDER
            .comment("Milliseconds of each server tick that live Primordial casts may spend changing blocks, shared.")
            .defineInRange("primordialMillisPerTick", 8, 1, 40);

    public static final ModConfigSpec.IntValue UNWAKING_HEALTH = BUILDER
            .comment("Fixed solo Supreme Deity health. Party scaling is applied once at roster lock.")
            .defineInRange("unwakingHealth", 36000, 2400, 1000000);
    public static final ModConfigSpec.BooleanValue UNWAKING_REDUCED_EFFECTS = BUILDER
            .comment("Simplified Supreme Deity attack surfaces; identical warnings, collision, and timing.")
            .define("unwakingReducedEffects", false);
    public static final ModConfigSpec.DoubleValue UNWAKING_DAMAGE_MULTIPLIER = BUILDER
            .comment("Multiplier on every Supreme Deity attack, before shields, magic barriers and enchantments.")
            .defineInRange("unwakingDamageMultiplier", 20.0, 1.0, 100.0);

    public static final ModConfigSpec.IntValue MAX_MANA = BUILDER
            .comment("Maximum mana available to a player.")
            .defineInRange("maxMana", 100, 20, 500);

    public static final ModConfigSpec.IntValue MANA_REGEN_INTERVAL_TICKS = BUILDER
            .comment("How often mana regenerates, in ticks.")
            .defineInRange("manaRegenIntervalTicks", 20, 1, 200);

    public static final ModConfigSpec.IntValue MANA_PER_REGEN = BUILDER
            .comment("How much mana is restored every regen interval.")
            .defineInRange("manaPerRegen", 3, 1, 50);

    public static final ModConfigSpec.IntValue MAX_BARRIER = BUILDER
            .comment("Maximum permanent magic barrier available to a player, before passives and class bonuses.")
            .comment("Health is fixed at 20 by design, so this pool is where survivability actually scales.")
            .defineInRange("maxBarrier", 180, 10, 2000);

    public static final ModConfigSpec.IntValue BARRIER_REFILL_MANA_COST = BUILDER
            .comment("Mana spent by the manual barrier refill action.")
            .defineInRange("barrierRefillManaCost", 12, 1, 100);

    public static final ModConfigSpec.IntValue BARRIER_PER_REFILL = BUILDER
            .comment("Barrier restored by the manual barrier refill action.")
            .defineInRange("barrierPerRefill", 10, 1, 100);

    public static final ModConfigSpec.BooleanValue STARTER_UNLOCK_ON_LOGIN = BUILDER
            .comment("Whether players automatically unlock starter arcane components and a high-tier starter skill on first login.")
            .define("starterUnlockOnLogin", true);

    public static final ModConfigSpec.BooleanValue DEBUG_COMMANDS = BUILDER
            .comment("Whether debug arcane commands should be available.")
            .define("debugCommands", false);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private MagicalConfig() {}
}
