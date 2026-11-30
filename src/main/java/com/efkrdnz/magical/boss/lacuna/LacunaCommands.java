package com.efkrdnz.magical.boss.lacuna;

import com.efkrdnz.magical.MagicalMod;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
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
                .then(Commands.literal("lacuna")
                        .then(Commands.literal("summon").executes(c -> summon(c.getSource())))
                        .then(Commands.literal("move")
                                .then(Commands.argument("move", com.mojang.brigadier.arguments.StringArgumentType.word())
                                        .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                                java.util.Arrays.stream(LacunaPattern.Move.values()).map(m -> m.name().toLowerCase(java.util.Locale.ROOT)), b))
                                        .executes(c -> move(c.getSource(), com.mojang.brigadier.arguments.StringArgumentType.getString(c, "move")))))
                        .then(Commands.literal("health")
                                .then(Commands.argument("share", DoubleArgumentType.doubleArg(0.01D, 1.0D))
                                        .executes(c -> health(c.getSource(), DoubleArgumentType.getDouble(c, "share"))))))
                .then(Commands.literal("globe")
                        .then(Commands.literal("raise")
                                .executes(c -> raise(c.getSource(), GlobeShape.DEFAULT, Diminution.GLOBE))
                                .then(Commands.argument("radius", IntegerArgumentType.integer(GlobeShape.SMALLEST, GlobeShape.LARGEST))
                                        .executes(c -> raise(c.getSource(), IntegerArgumentType.getInteger(c, "radius"), Diminution.GLOBE))
                                        .then(Commands.argument("factor", DoubleArgumentType.doubleArg(Diminution.SMALLEST, Diminution.WHOLE))
                                                .executes(c -> raise(c.getSource(), IntegerArgumentType.getInteger(c, "radius"),
                                                        DoubleArgumentType.getDouble(c, "factor"))))))
                        .then(Commands.literal("factor")
                                .then(Commands.argument("factor", DoubleArgumentType.doubleArg(Diminution.SMALLEST, Diminution.WHOLE))
                                        .executes(c -> factor(c.getSource(), DoubleArgumentType.getDouble(c, "factor")))))
                        .then(Commands.literal("close").executes(c -> close(c.getSource())))
                        .then(Commands.literal("show").executes(c -> show(c.getSource()))))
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

    private static int summon(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        net.minecraft.server.level.ServerPlayer player = source.getPlayerOrException();
        LacunaEntity lacuna = com.efkrdnz.magical.registry.MagicalEntities.LACUNA.get().create(player.serverLevel(),
                net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        if (lacuna == null) {
            return 0;
        }
        lacuna.setPos(player.getX(), player.getY(), player.getZ());
        player.serverLevel().addFreshEntity(lacuna);
        source.sendSuccess(() -> Component.literal("The Lacuna opens"), false);
        return 1;
    }

    private static java.util.List<LacunaEntity> lacunae(CommandSourceStack source) {
        java.util.List<LacunaEntity> out = new java.util.ArrayList<>();
        for (LacunaGlobeEntity globe : LacunaGlobeEntity.live()) {
            if (globe.level() == source.getLevel()) {
                out.addAll(com.efkrdnz.magical.magic.service.Bodies.of(source.getLevel(), LacunaEntity.class,
                        globe.getBoundingBox().inflate(globe.radius() + 2), LacunaEntity::isAlive));
            }
        }
        return out;
    }

    private static int move(CommandSourceStack source, String name) {
        LacunaPattern.Move move;
        try {
            move = LacunaPattern.Move.valueOf(name.toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            source.sendFailure(Component.literal("No move " + name));
            return 0;
        }
        java.util.List<LacunaEntity> all = lacunae(source);
        all.forEach(l -> l.force(move));
        source.sendSuccess(() -> Component.literal(all.size() + " Lacuna(e) " + move.name().toLowerCase(java.util.Locale.ROOT)), false);
        return all.size();
    }

    private static int health(CommandSourceStack source, double share) {
        java.util.List<LacunaEntity> all = lacunae(source);
        all.forEach(l -> l.setHealth((float) (l.getMaxHealth() * share)));
        return all.size();
    }

    private static int raise(CommandSourceStack source, int radius, double factor) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        net.minecraft.server.level.ServerPlayer player = source.getPlayerOrException();
        LacunaGlobeEntity globe = LacunaGlobeEntity.raise(player.serverLevel(), player.blockPosition().below(), radius, factor);
        source.sendSuccess(() -> Component.literal("Raised a globe of radius " + globe.radius() + " at " + Diminution.clamp(factor)), false);
        return 1;
    }

    private static int factor(CommandSourceStack source, double factor) {
        int count = 0;
        for (LacunaGlobeEntity globe : LacunaGlobeEntity.live()) {
            if (globe.level() == source.getLevel()) {
                globe.setFactor(factor);
                count++;
            }
        }
        int changed = count;
        source.sendSuccess(() -> Component.literal("Set " + changed + " globe(s) to " + Diminution.clamp(factor)), false);
        return count;
    }

    private static int close(CommandSourceStack source) {
        int count = 0;
        for (LacunaGlobeEntity globe : List.copyOf(LacunaGlobeEntity.live())) {
            if (globe.level() == source.getLevel()) {
                globe.close();
                count++;
            }
        }
        int closed = count;
        source.sendSuccess(() -> Component.literal("Closed " + closed + " globe(s)"), false);
        return count;
    }

    private static int show(CommandSourceStack source) {
        for (LacunaGlobeEntity globe : LacunaGlobeEntity.live()) {
            source.sendSuccess(() -> Component.literal(String.format("Globe at %.0f %.0f %.0f, radius %d, factor %.3f, %s",
                    globe.getX(), globe.getY(), globe.getZ(), globe.radius(), globe.factor(), globe.formed() ? "formed" : "forming")), false);
        }
        if (LacunaGlobeEntity.live().isEmpty()) {
            source.sendSuccess(() -> Component.literal("No globe stands"), false);
        }
        return LacunaGlobeEntity.live().size();
    }
}
