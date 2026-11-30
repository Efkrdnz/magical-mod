package com.efkrdnz.magical.boss.lacuna;

import com.efkrdnz.magical.MagicalMod;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import java.util.Collection;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /magical-debug diminish <factor> [targets]} shrinks bodies the way the Lacuna's globe will,
 * and {@code diminish clear [targets]} sets them whole: the way to stand in a shrunk body and judge
 * the illusion before anything is built on it.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class LacunaCommands {
    private LacunaCommands() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("magical-debug")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("diminish")
                        .then(Commands.literal("clear")
                                .executes(c -> clear(c.getSource(), List.of(c.getSource().getEntityOrException())))
                                .then(Commands.argument("targets", EntityArgument.entities())
                                        .executes(c -> clear(c.getSource(), EntityArgument.getOptionalEntities(c, "targets")))))
                        .then(Commands.argument("factor", DoubleArgumentType.doubleArg(Diminution.SMALLEST, Diminution.WHOLE))
                                .executes(c -> diminish(c.getSource(), List.of(c.getSource().getEntityOrException()),
                                        DoubleArgumentType.getDouble(c, "factor")))
                                .then(Commands.argument("targets", EntityArgument.entities())
                                        .executes(c -> diminish(c.getSource(), EntityArgument.getOptionalEntities(c, "targets"),
                                                DoubleArgumentType.getDouble(c, "factor")))))));
    }

    private static int diminish(CommandSourceStack source, Collection<? extends Entity> targets, double factor) {
        int count = 0;
        for (Entity target : targets) {
            if (target instanceof LivingEntity living) {
                DiminutionService.apply(living, factor);
                count++;
            }
        }
        int shrunk = count;
        source.sendSuccess(() -> Component.literal("Diminished " + shrunk + " to " + Diminution.clamp(factor)), false);
        return count;
    }

    private static int clear(CommandSourceStack source, Collection<? extends Entity> targets) {
        int count = 0;
        for (Entity target : targets) {
            if (target instanceof LivingEntity living) {
                DiminutionService.clear(living);
                count++;
            }
        }
        int whole = count;
        source.sendSuccess(() -> Component.literal("Set " + whole + " whole"), false);
        return count;
    }
}
