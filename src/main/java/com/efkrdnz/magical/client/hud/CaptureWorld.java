package com.efkrdnz.magical.client.hud;

import com.efkrdnz.magical.MagicalMod;
import com.mojang.logging.LogUtils;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.slf4j.Logger;

/**
 * {@code -Dmagical.freshWorld=<name>} ({@code -PfreshWorld=...}): a capture's own world. From the
 * title screen it opens the save of that name, or makes it first when there is none - superflat,
 * creative, commands on, a fixed seed, the mod's data pack on - so a capture never plays in, or
 * leaves its stage and its locked caster behind in, a world somebody plays. Vanilla's
 * {@code --quickPlaySingleplayer} only opens a save that exists and shows "invalid identifier"
 * otherwise. Give each capture a new name: {@code build.gradle} deletes the save when
 * {@code runClient} ends, unless a save of that name was there before the launch. Off unless the
 * property is present.
 */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class CaptureWorld {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String NAME = System.getProperty("magical.freshWorld", "").trim();
    private static final long SEED = 20261003L;
    /** {@code -PfreshWorldPreset=normal} makes it with real terrain and structures instead, for what grows only there (the overworld tower). */
    private static final ResourceKey<WorldPreset> PRESET = "normal".equals(System.getProperty("magical.freshWorldPreset"))
            ? WorldPresets.NORMAL : WorldPresets.FLAT;
    private static boolean started;

    private CaptureWorld() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (NAME.isEmpty() || started) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null || minecraft.getOverlay() != null || !(minecraft.screen instanceof TitleScreen title)) {
            return;
        }
        started = true;
        if (minecraft.getLevelSource().levelExists(NAME)) {
            LOGGER.info("Capture world: opening {}", NAME);
            minecraft.createWorldOpenFlows().openWorld(NAME, () -> minecraft.setScreen(title));
            return;
        }
        LOGGER.info("Capture world: creating {}", NAME);
        WorldDataConfiguration data = new WorldDataConfiguration(
                new DataPackConfig(List.of("vanilla", "mod_data"), List.of()), FeatureFlags.DEFAULT_FLAGS);
        LevelSettings settings = new LevelSettings(NAME, GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
                new GameRules(data.enabledFeatures()), data);
        minecraft.createWorldOpenFlows().createFreshLevel(NAME, settings, new WorldOptions(SEED, PRESET == WorldPresets.NORMAL, false),
                registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(PRESET).value().createWorldDimensions(),
                title);
    }
}
