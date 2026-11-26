package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.magic.skill.kinesis.puppet.PuppetWork;
import com.efkrdnz.magical.magic.skill.kinesis.puppet.StringService;
import com.efkrdnz.magical.magic.skill.kinesis.puppet.Ties;
import com.efkrdnz.magical.magic.service.Bodies;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import java.util.BitSet;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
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
 * {@code /magical-debug puppet stance | show | press <left|right|left_up|right_up|farther|nearer> | jerk <left|right> |
 * hang [sentry] | knot | boulder <blocks>}: the hands of a Puppeteer with no buttons, and what wants a sneak or a held mass. They still want the Authority of Mind, the last rung and the stance.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class PuppetCommands {
    private PuppetCommands() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        var press = Commands.literal("press");
        for (KinesisGesture gesture : new KinesisGesture[] {KinesisGesture.LEFT, KinesisGesture.RIGHT, KinesisGesture.LEFT_UP, KinesisGesture.RIGHT_UP,
                KinesisGesture.FARTHER, KinesisGesture.NEARER}) {
            press.then(Commands.literal(gesture.name().toLowerCase(Locale.ROOT)).executes(context -> {
                KinesisHand.gesture(context.getSource().getPlayerOrException(), gesture);
                return 1;
            }));
        }
        event.getDispatcher().register(Commands.literal("magical-debug").requires(source -> source.hasPermission(2))
                .then(Commands.literal("puppet")
                        .then(Commands.literal("stance").executes(context -> stance(context.getSource())))
                        .then(Commands.literal("show").executes(context -> show(context.getSource())))
                        .then(press)
                        .then(Commands.literal("jerk")
                                .then(Commands.literal("left").executes(context -> jerk(context.getSource(), KinesisGesture.LEFT_UP)))
                                .then(Commands.literal("right").executes(context -> jerk(context.getSource(), KinesisGesture.RIGHT_UP))))
                        .then(Commands.literal("hang").executes(context -> hang(context.getSource(), false))
                                .then(Commands.literal("sentry").executes(context -> hang(context.getSource(), true))))
                        .then(Commands.literal("knot").executes(context -> knot(context.getSource())))
                        .then(Commands.literal("cradle").executes(context -> cradle(context.getSource())))
                        .then(Commands.literal("giant").executes(context -> giant(context.getSource(), "raise"))
                                .then(Commands.literal("slam").executes(context -> giant(context.getSource(), "slam")))
                                .then(Commands.literal("stamp").executes(context -> giant(context.getSource(), "stamp")))
                                .then(Commands.literal("fall").executes(context -> giant(context.getSource(), "fall")))
                                .then(Commands.literal("cut").then(Commands.argument("strings", IntegerArgumentType.integer(1, 12))
                                        .executes(context -> cut(context.getSource(), IntegerArgumentType.getInteger(context, "strings"))))))
                        .then(Commands.literal("boulder").then(Commands.argument("blocks", IntegerArgumentType.integer(1, 320))
                                .executes(context -> boulder(context.getSource(), IntegerArgumentType.getInteger(context, "blocks")))))));
    }

    private static int stance(CommandSourceStack source) throws CommandSyntaxException {
        ReadyHands.choose(source.getPlayerOrException(), HandStance.PUPPETEER);
        return 1;
    }

    private static int show(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        int hooked = StringService.hooked(player);
        source.sendSuccess(() -> Component.literal("Strings in something: " + hooked + "; " + PuppetWork.describe(player) + "; " + Ties.describe(player)), false);
        return hooked;
    }

    /** A button let go of while sneaking: what that hand works is jerked. */
    private static int jerk(CommandSourceStack source, KinesisGesture up) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        boolean was = player.isShiftKeyDown();
        player.setShiftKeyDown(true);
        KinesisHand.gesture(player, up);
        player.setShiftKeyDown(was);
        return 1;
    }

    private static List<Mob> near(ServerPlayer player) {
        return Bodies.of(player.level(), Mob.class, player.getBoundingBox().inflate(12.0D), body -> body.isAlive() && !Ties.isTied(body)).stream()
                .sorted(Comparator.comparingDouble(player::distanceToSqr)).toList();
    }

    private static int hang(CommandSourceStack source, boolean sentry) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        List<Mob> near = near(player);
        int hung = near.isEmpty() ? 0 : Ties.hang(player, List.of(near.getFirst()), sentry);
        source.sendSuccess(() -> Component.literal("Hung: " + hung), false);
        return hung;
    }

    /** The two nearest knotted to one another. */
    private static int cradle(CommandSourceStack source) throws CommandSyntaxException {
        com.efkrdnz.magical.magic.skill.kinesis.puppet.StringService.debugCradle(source.getPlayerOrException());
        return 1;
    }

    private static int giant(CommandSourceStack source, String what) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        var giant = com.efkrdnz.magical.magic.skill.kinesis.puppet.GreatPuppetService.giant(player);
        boolean done = switch (what) {
            case "raise" -> {
                com.efkrdnz.magical.magic.skill.kinesis.puppet.GreatPuppetService.ready(player);
                yield giant == null && com.efkrdnz.magical.magic.skill.kinesis.puppet.GreatPuppetService.raise(player);
            }
            case "slam" -> giant != null && giant.act(com.efkrdnz.magical.magic.kinesis.puppet.GiantPose.Action.SLAM_LEFT,
                    com.efkrdnz.magical.magic.skill.kinesis.puppet.GreatPuppetService.lookedAt(player));
            case "stamp" -> giant != null && giant.act(com.efkrdnz.magical.magic.kinesis.puppet.GiantPose.Action.STAMP, null);
            case "fall" -> giant != null && giant.act(com.efkrdnz.magical.magic.kinesis.puppet.GiantPose.Action.FALL, null);
            default -> false;
        };
        source.sendSuccess(() -> Component.literal("Giant " + what + ": " + done), false);
        return done ? 1 : 0;
    }

    private static int cut(CommandSourceStack source, int strings) throws CommandSyntaxException {
        var giant = com.efkrdnz.magical.magic.skill.kinesis.puppet.GreatPuppetService.giant(source.getPlayerOrException());
        int cut = giant == null ? 0 : giant.cutStrings(strings);
        source.sendSuccess(() -> Component.literal("Strings cut: " + cut), false);
        return cut;
    }

    private static int knot(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        List<Mob> near = near(player);
        int knotted = near.size() < 2 ? 0 : Ties.knot(player, List.of(near.get(0)), near.get(1), null);
        source.sendSuccess(() -> Component.literal("Knotted: " + knotted), false);
        return knotted;
    }

    /** A boulder of stone hung six blocks ahead and four up. */
    private static int boulder(CommandSourceStack source, int blocks) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Vec3 ahead = player.getLookAngle().multiply(1.0D, 0.0D, 1.0D).normalize().scale(6.0D);
        BitSet kept = new BitSet();
        boolean hung = Ties.hangBoulder(player, player.position().add(ahead).add(0.0D, 6.0D, 0.0D),
                Collections.nCopies(blocks, Blocks.COBBLESTONE.defaultBlockState()), kept);
        return hung ? 1 : 0;
    }
}
