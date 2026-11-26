package com.efkrdnz.magical.magic.apex;

import com.efkrdnz.magical.entity.apex.EventHorizonEntity;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.function.ToIntFunction;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** {@code /magical apex ...}: the catastrophes' knobs, for captures and the dedicated-server checks. */
public final class ApexCommands {
    /** A debug well hangs this far along the look by default. */
    private static final float DEFAULT_REACH = 12.0F;
    private static final float MAX_REACH = 48.0F;
    private static final int MAX_FALL = 2400;

    private ApexCommands() {}

    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("apex")
                // A bare gravity well with no damage and no terrain, already in its Fall: the
                // spike that proves the client half and the flight kick on a dedicated server.
                .then(Commands.literal("well")
                        .executes(c -> run(c, player -> well(player, DEFAULT_REACH, GravityWell.SETTLE_START - GravityWell.FALL_START)))
                        .then(Commands.argument("reach", FloatArgumentType.floatArg(0.0F, MAX_REACH))
                                .executes(c -> run(c, player -> well(player, FloatArgumentType.getFloat(c, "reach"),
                                        GravityWell.SETTLE_START - GravityWell.FALL_START)))
                                .then(Commands.argument("fall", IntegerArgumentType.integer(1, MAX_FALL))
                                        .executes(c -> run(c, player -> well(player, FloatArgumentType.getFloat(c, "reach"),
                                                IntegerArgumentType.getInteger(c, "fall"))))))
                        .then(Commands.literal("clear").executes(c -> run(c, ApexCommands::clearWells))))
                .then(Commands.literal("terrain")
                        .then(Commands.literal("lasting").executes(c -> terrain(c, ApexTerrainMode.LASTING)))
                        .then(Commands.literal("borrowed").executes(c -> terrain(c, ApexTerrainMode.BORROWED)))
                        .then(Commands.literal("cosmetic").executes(c -> terrain(c, ApexTerrainMode.COSMETIC))))
                .then(Commands.literal("show").executes(c -> {
                    c.getSource().sendSuccess(() -> Component.literal(ApexService.show(c.getSource().getServer())), false);
                    return 1;
                }))
                .then(Commands.literal("clear").executes(c -> {
                    int cleared = ApexService.clear(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.literal("Cleared " + cleared + " catastrophes"), false);
                    return cleared;
                }));
    }

    private static int well(ServerPlayer player, float reach, int fall) {
        ServerLevel level = player.serverLevel();
        Vec3 core = player.getEyePosition().add(player.getLookAngle().scale(reach));
        level.addFreshEntity(EventHorizonEntity.create(level, core, fall, true));
        player.displayClientMessage(Component.literal(String.format("Well at %.1f %.1f %.1f, falling for %d ticks",
                core.x, core.y, core.z, fall)), false);
        return 1;
    }

    private static int clearWells(ServerPlayer player) {
        int cleared = 0;
        for (var entity : player.serverLevel().getAllEntities()) {
            if (entity instanceof EventHorizonEntity well) {
                well.discard();
                cleared++;
            }
        }
        player.displayClientMessage(Component.literal("Cleared " + cleared + " wells"), false);
        return cleared;
    }

    private static int terrain(CommandContext<CommandSourceStack> context, ApexTerrainMode mode) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ApexService.terrainOverride(player, mode);
        player.displayClientMessage(Component.literal("Catastrophe terrain: " + mode.name().toLowerCase(java.util.Locale.ROOT)), false);
        return 1;
    }

    private static int run(CommandContext<CommandSourceStack> context, ToIntFunction<ServerPlayer> body) throws CommandSyntaxException {
        return body.applyAsInt(context.getSource().getPlayerOrException());
    }
}
