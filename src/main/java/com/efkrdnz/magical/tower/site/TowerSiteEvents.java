package com.efkrdnz.magical.tower.site;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.registry.MagicalWorldgen;
import com.mojang.brigadier.context.CommandContext;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

/**
 * The overworld tower's two hooks outside worldgen: a new world's spawn put in front of it, and the
 * command that reads it out of the world it was built in.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class TowerSiteEvents {
    private TowerSiteEvents() {}

    /**
     * A new overworld that will grow the tower (structures on, and a generator that offers its set)
     * spawns its players where the builder stood, facing it:
     * yaw 0 faces south, toward a tower whose spawn lies to its north. The spawn radius goes to 0, or
     * vanilla scatters a new player ten blocks round the point and can put them inside the walls; the
     * point's height is only a fallback, because vanilla stands a new player on whatever ground is
     * there when they arrive.
     */
    @SubscribeEvent
    public static void onCreateSpawn(LevelEvent.CreateSpawnPosition event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        ServerChunkCache chunks = level.getChunkSource();
        boolean grows = level.getServer().getWorldData().worldGenOptions().generateStructures()
                && chunks.getGeneratorState().possibleStructureSets().stream().anyMatch(set -> set.is(MagicalWorldgen.TOWER_SET));
        if (!grows) {
            return;
        }
        TowerBlueprint.shipped().ifPresent(blueprint -> {
            TowerSite site = blueprint.site();
            int[] spawn = site.spawn(TowerStructure.floorY(site, chunks.getGenerator(), level, chunks.randomState()));
            event.getSettings().setSpawn(new BlockPos(spawn[0], spawn[1], spawn[2]), 0.0F);
            level.getGameRules().getRule(GameRules.RULE_SPAWN_RADIUS).set(0, level.getServer());
            event.setCanceled(true);
        });
    }

    /**
     * {@code /magical-debug tower export <from> <to> <spawn>}: reads the box between two corners
     * (inclusive) and a spawn point out of this world into {@code magical-export/tower.nbt} under the
     * game directory, for shipping as {@link TowerBlueprint#RESOURCE}. Every chunk's entities have to
     * be loaded first, or the Tower Aura would be left behind without a word: {@code /forceload} the
     * box and wait a moment.
     */
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("magical-debug")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("tower")
                        .then(Commands.literal("export")
                                .then(Commands.argument("from", BlockPosArgument.blockPos())
                                        .then(Commands.argument("to", BlockPosArgument.blockPos())
                                                .then(Commands.argument("spawn", BlockPosArgument.blockPos())
                                                        .executes(TowerSiteEvents::export)))))));
    }

    private static int export(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        BlockPos a = BlockPosArgument.getBlockPos(context, "from");
        BlockPos b = BlockPosArgument.getBlockPos(context, "to");
        BlockPos min = new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()));
        BlockPos max = new BlockPos(Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
        int unloaded = 0;
        for (int cx = min.getX() >> 4; cx <= max.getX() >> 4; cx++) {
            for (int cz = min.getZ() >> 4; cz <= max.getZ() >> 4; cz++) {
                if (!level.areEntitiesLoaded(ChunkPos.asLong(cx, cz))) {
                    unloaded++;
                }
            }
        }
        if (unloaded > 0) {
            source.sendFailure(Component.literal(unloaded + " chunks of the box have no entities loaded yet; /forceload add "
                    + min.getX() + " " + min.getZ() + " " + max.getX() + " " + max.getZ() + " and try again in a few seconds"));
            return 0;
        }
        List<String> report = new ArrayList<>();
        TowerBlueprint blueprint;
        try {
            blueprint = TowerBlueprint.capture(level, min, max, BlockPosArgument.getBlockPos(context, "spawn"), report);
        } catch (IllegalArgumentException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        Path out = source.getServer().getServerDirectory().resolve("magical-export").resolve("tower.nbt");
        try {
            Files.createDirectories(out.getParent());
            NbtIo.writeCompressed(blueprint.save(), out);
            report.add("Written to " + out.toAbsolutePath() + " (" + Files.size(out) / 1024 + " KiB)");
        } catch (IOException e) {
            source.sendFailure(Component.literal("Could not write " + out + ": " + e.getMessage()));
            return 0;
        }
        for (String line : report) {
            MagicalMod.LOGGER.info("Tower export: {}", line);
            source.sendSuccess(() -> Component.literal(line), false);
        }
        return 1;
    }
}
