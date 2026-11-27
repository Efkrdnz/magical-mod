package com.efkrdnz.magical.magic.kinesis.finish;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.kinesis.puppet.Wire;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.skill.kinesis.FinishService;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /magical-debug finisher <name>}: the nearest body within sixteen blocks, or as many as it is for, is
 * finished that way where it suits, and so is what this player's blows kill from then on; {@code any} leaves
 * it to chance again and {@code all [name]} is every body there at once.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class FinisherCommands {
    private static final double REACH = 16.0D;

    private FinisherCommands() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> finisher = Commands.literal("finisher")
                .then(Commands.literal("any").executes(context -> run(context.getSource(), null, 1)));
        LiteralArgumentBuilder<CommandSourceStack> all = Commands.literal("all").executes(context -> run(context.getSource(), null, Integer.MAX_VALUE));
        for (Finisher one : Finisher.values()) {
            String name = one.name().toLowerCase(Locale.ROOT);
            finisher.then(Commands.literal(name).executes(context -> run(context.getSource(), one, one.bodies())));
            all.then(Commands.literal(name).executes(context -> run(context.getSource(), one, Integer.MAX_VALUE)));
        }
        finisher.then(all);
        event.getDispatcher().register(Commands.literal("magical-debug").requires(source -> source.hasPermission(2)).then(finisher));
    }

    private static int run(CommandSourceStack source, Finisher finisher, int most) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        boolean isWire = finisher == Finisher.SEVER || finisher == Finisher.DICE;
        FinishService.ask(player, isWire ? null : finisher);
        List<LivingEntity> bodies = Bodies.of(player.serverLevel(), LivingEntity.class, player.getBoundingBox().inflate(REACH), found -> found != player && found.isAlive())
                .stream().sorted(Comparator.comparingDouble(player::distanceToSqr)).limit(most).toList();
        if (isWire) {
            bodies.forEach(body -> {
                if (finisher == Finisher.DICE) {
                    dice(player, body);
                } else {
                    sever(player, body);
                }
            });
            return bodies.size();
        }
        if (finisher != null && finisher.isMayhem()) {
            return FinishService.stage(player, bodies, FinishService.Way.MAYHEM, finisher.mayhemGrip());
        }
        return FinishService.stage(player, bodies, finisher == Finisher.HEDGEHOG ? FinishService.Way.HOST
                : finisher != null && finisher.isSteel() ? FinishService.Way.EDGE : FinishService.Way.HANDS);
    }

    /** There is no wire, so it is as good as dead of one. */
    private static void sever(ServerPlayer player, LivingEntity body) {
        Wire.Crossing crossing = new Wire.Crossing(body.getBoundingBox().getCenter(), new Vec3(0.45D, 0.85D, 0.25D).normalize(), new Vec3(0.0D, 0.0D, 1.0D), 0.5D);
        FinishService.severing(player, body, crossing, () -> body.hurt(player.damageSources().indirectMagic(player, player), Float.MAX_VALUE));
    }

    /** And of a web, gone from the wielder through it. */
    private static void dice(ServerPlayer player, LivingEntity body) {
        Vec3 way = body.getBoundingBox().getCenter().subtract(player.getEyePosition());
        way = way.lengthSqr() < 1.0E-6D ? player.getLookAngle() : way.normalize();
        Wire.Crossing crossing = new Wire.Crossing(body.getBoundingBox().getCenter(), way, way, 0.8D);
        FinishService.dicing(player, body, crossing, () -> body.hurt(player.damageSources().indirectMagic(player, player), Float.MAX_VALUE));
    }
}
