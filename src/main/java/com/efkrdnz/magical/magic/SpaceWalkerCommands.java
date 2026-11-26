package com.efkrdnz.magical.magic;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.registry.MagicalAttachments;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Debug commands for Space Walker, so a capture can reach what only a sneak-cast opens:
 * {@code /magical-debug spacewalker open} opens the fold screen, {@code blink} blinks where the
 * player looks, {@code mark <name>} saves where they stand. Open and blink unlock the skill and
 * clear its cooldown first; neither waives the mana.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class SpaceWalkerCommands {
    private SpaceWalkerCommands() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("magical-debug")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("spacewalker")
                        .then(Commands.literal("open").executes(context -> run(context.getSource(), true)))
                        .then(Commands.literal("blink").executes(context -> run(context.getSource(), false)))
                        .then(Commands.literal("mark").then(Commands.argument("name", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                                .executes(context -> mark(context.getSource(), com.mojang.brigadier.arguments.StringArgumentType.getString(context, "name")))))));
    }

    /** Saves where the player stands as a waypoint, as the screen's Save would. */
    private static int mark(CommandSourceStack source, String name) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        player.getData(MagicalAttachments.MAGIC_STATE).unlock(MagicContent.SPACE_WALKER.id());
        SpaceWalkerService.saveCurrentWaypoint(player, name);
        return 1;
    }

    private static int run(CommandSourceStack source, boolean open) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        state.unlock(MagicContent.SPACE_WALKER.id());
        state.setSkillCooldown(MagicContent.SPACE_WALKER.id(), 0);
        if (open) {
            SpaceWalkerService.open(player);
        } else {
            SpaceWalkerService.blink(player);
        }
        return 1;
    }
}
