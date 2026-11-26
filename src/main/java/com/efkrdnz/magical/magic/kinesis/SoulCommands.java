package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.soul.SoulGolemEntity;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillTuning;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand;
import com.efkrdnz.magical.magic.skill.kinesis.soul.ExchangeService;
import com.efkrdnz.magical.magic.skill.kinesis.soul.ReapService;
import com.efkrdnz.magical.magic.skill.kinesis.soul.SpiritService;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.BitSet;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /magical-debug reap spare <n> | leave | golem <blocks> | exchange | more}: the hands of Soul with no hands and no
 * price. They still want the Authority of Soul and the last rung, or the next tick ends what they made.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class SoulCommands {
    private static final double AHEAD = 5.0D;
    private static final double WITHIN = 16.0D;

    private SoulCommands() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("magical-debug").requires(source -> source.hasPermission(2))
                .then(Commands.literal("reap")
                        .then(Commands.literal("spare").then(Commands.argument("hands", IntegerArgumentType.integer(1, 8))
                                .executes(context -> spare(context.getSource(), IntegerArgumentType.getInteger(context, "hands")))))
                        .then(Commands.literal("leave").executes(context -> leave(context.getSource())))
                        .then(Commands.literal("golem").then(Commands.argument("blocks", IntegerArgumentType.integer(1, 320))
                                .executes(context -> golem(context.getSource(), IntegerArgumentType.getInteger(context, "blocks")))))
                        .then(Commands.literal("more").executes(context -> more(context.getSource())))
                        .then(Commands.literal("exchange").executes(context -> exchange(context.getSource())))));
    }

    private static int spare(CommandSourceStack source, int hands) throws CommandSyntaxException {
        for (int i = 0; i < hands; i++) {
            ReapService.give(source.getPlayerOrException());
        }
        return hands;
    }

    private static int leave(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (SpiritService.isOut(player)) {
            SpiritService.home(player, false);
            return 1;
        }
        return SpiritService.leave(player) ? 1 : 0;
    }

    private static int golem(CommandSourceStack source, int blocks) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Vec3 at = player.position().add(Vec3.directionFromRotation(0.0F, player.getYRot()).scale(AHEAD)).add(0.0D, 2.0D, 0.0D);
        return SoulGolemEntity.raise(player, at, Collections.nCopies(blocks, Blocks.STONE.defaultBlockState()), new BitSet(),
                MagicContent.REAP_ANIMATE.resolve(MagicSkillTuning.DEFAULT), null) == null ? 0 : 1;
    }

    private static int exchange(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        List<Mob> near = Bodies.of(player.serverLevel(), Mob.class, player.getBoundingBox().inflate(WITHIN), mob -> mob.isAlive()).stream()
                .sorted(Comparator.comparingDouble(mob -> mob.distanceToSqr(player))).limit(2).toList();
        if (near.size() < 2) {
            return 0;
        }
        ExchangeService.exchange(player, near.get(0), near.get(1), MagicContent.REAP_EXCHANGE.baseDurationTicks());
        return 1;
    }

    /** The nearest mobs go into the hand that is up, as sneaking at each would take them. */
    private static int more(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        return (int) Bodies.of(player.serverLevel(), Mob.class, player.getBoundingBox().inflate(WITHIN), Mob::isAlive).stream()
                .filter(mob -> KinesisHand.takeAlso(player, mob)).count();
    }
}
