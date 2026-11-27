package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand;
import com.efkrdnz.magical.magic.skill.kinesis.MayhemService;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /magical-debug mayhem stance | chaos <0-100> | rage | show | press <left|right|left_up|right_up>}: Brawl with the
 * Authority of Chaos with no buttons. {@code rage} is Mayhem at once, with no price; it still wants the last rung of
 * Telekinesis, the Authority of Chaos and the hands out in Brawl.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class MayhemCommands {
    private MayhemCommands() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        var press = Commands.literal("press");
        for (KinesisGesture gesture : new KinesisGesture[] {KinesisGesture.LEFT, KinesisGesture.RIGHT, KinesisGesture.LEFT_UP, KinesisGesture.RIGHT_UP}) {
            press.then(Commands.literal(gesture.name().toLowerCase(Locale.ROOT)).executes(context -> {
                KinesisHand.gesture(context.getSource().getPlayerOrException(), gesture);
                return 1;
            }));
        }
        event.getDispatcher().register(Commands.literal("magical-debug").requires(source -> source.hasPermission(2))
                .then(Commands.literal("mayhem")
                        .then(Commands.literal("stance").executes(context -> {
                            ReadyHands.choose(context.getSource().getPlayerOrException(), HandStance.BRAWL);
                            return 1;
                        }))
                        .then(Commands.literal("rage").executes(context -> set(context.getSource(), 100.0D, true)))
                        .then(Commands.literal("show").executes(context -> show(context.getSource())))
                        .then(Commands.literal("chaos").then(Commands.argument("chaos", DoubleArgumentType.doubleArg(0.0D, 100.0D))
                                .executes(context -> set(context.getSource(), DoubleArgumentType.getDouble(context, "chaos"), false))))
                        .then(press)));
    }

    private static int set(CommandSourceStack source, double chaos, boolean rage) throws CommandSyntaxException {
        MayhemService.set(source.getPlayerOrException(), chaos, rage);
        return show(source);
    }

    private static int show(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        var meter = MayhemService.meter(player);
        source.sendSuccess(() -> Component.literal(String.format(Locale.ROOT, "Chaos %.1f%s%s", meter.chaos(), meter.raging() ? ", in Mayhem" : "",
                MayhemService.bonded(player) ? "" : " (no Authority of Chaos at the last rung: nothing gathers)")), false);
        return 1;
    }
}
