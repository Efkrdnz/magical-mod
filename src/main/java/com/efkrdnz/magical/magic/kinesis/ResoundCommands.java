package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand;
import com.efkrdnz.magical.magic.skill.kinesis.sound.ResoundService;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /magical-debug resound stance | clap <charge> | press <left|right|left_up|right_up>}: the hands of Sound with no
 * buttons. They still want the Authority of Sound, the last rung and the stance.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class ResoundCommands {
    private ResoundCommands() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        var press = Commands.literal("press");
        for (KinesisGesture gesture : new KinesisGesture[] {KinesisGesture.LEFT, KinesisGesture.RIGHT, KinesisGesture.LEFT_UP, KinesisGesture.RIGHT_UP,
                KinesisGesture.FARTHER, KinesisGesture.NEARER}) {
            press.then(Commands.literal(gesture.name().toLowerCase(java.util.Locale.ROOT)).executes(context -> {
                KinesisHand.gesture(context.getSource().getPlayerOrException(), gesture);
                return 1;
            }));
        }
        event.getDispatcher().register(Commands.literal("magical-debug").requires(source -> source.hasPermission(2))
                .then(Commands.literal("resound")
                        .then(Commands.literal("stance").executes(context -> stance(context.getSource())))
                        .then(press)
                        .then(Commands.literal("clap").then(Commands.argument("charge", DoubleArgumentType.doubleArg(0.0D, 1.0D))
                                .executes(context -> clap(context.getSource(), DoubleArgumentType.getDouble(context, "charge")))))));
    }

    private static int stance(CommandSourceStack source) throws CommandSyntaxException {
        com.efkrdnz.magical.magic.skill.kinesis.ReadyHands.choose(source.getPlayerOrException(), HandStance.RESOUND);
        return 1;
    }

    private static int clap(CommandSourceStack source, double charge) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ResoundService.debugClap(player, charge);
        return 1;
    }
}
