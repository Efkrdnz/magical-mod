package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.magic.kinesis.steel.BlockSword;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.magic.skill.kinesis.steel.SwordhandService;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** {@code /magical-debug swordhand stance | hold | host | catch | ground <blocks> | press <gesture>}: the hands of a Sword Summoner with no buttons. They still want both halves. */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class SwordhandCommands {
    private SwordhandCommands() {}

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
                .then(Commands.literal("swordhand")
                        .then(Commands.literal("stance").executes(context -> {
                            ReadyHands.choose(context.getSource().getPlayerOrException(), HandStance.SWORDHAND);
                            return 1;
                        }))
                        .then(Commands.literal("hold").executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            player.getData(MagicalAttachments.MAGIC_STATE).setKinesisHold(KinesisHold.SWORDHAND.name());
                            player.getData(MagicalAttachments.MAGIC_STATE).sync(player);
                            return 1;
                        }))
                        .then(Commands.literal("ground").then(Commands.argument("blocks", IntegerArgumentType.integer(BlockSword.LEAST, BlockSword.MOST)).executes(context -> {
                            List<BlockState> states = new ArrayList<>();
                            for (int i = 0; i < IntegerArgumentType.getInteger(context, "blocks"); i++) {
                                states.add((i % 7 == 0 ? Blocks.COBBLESTONE : i % 5 == 0 ? Blocks.DIRT : Blocks.STONE).defaultBlockState());
                            }
                            return SwordhandService.wield(context.getSource().getPlayerOrException(), states, new BitSet()) ? 1 : 0;
                        })))
                        .then(Commands.literal("host").executes(context -> {
                            SwordhandService.tells(context.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("catch").executes(context -> strikes(context.getSource().getPlayerOrException())))
                        .then(press)));
    }

    /** The nearest creature strikes whoever asks, as it would. */
    private static int strikes(ServerPlayer player) {
        Mob nearest = player.serverLevel().getNearestEntity(Bodies.of(player.serverLevel(), Mob.class, player.getBoundingBox().inflate(8.0D), mob -> true),
                TargetingConditions.forNonCombat().ignoreLineOfSight(), player, player.getX(), player.getY(), player.getZ());
        if (nearest != null) {
            nearest.swing(InteractionHand.MAIN_HAND);
            nearest.doHurtTarget(player.serverLevel(), player);
        }
        return nearest == null ? 0 : 1;
    }
}
