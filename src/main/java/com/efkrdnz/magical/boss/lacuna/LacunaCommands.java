package com.efkrdnz.magical.boss.lacuna;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.registry.MagicalEntities;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /magical-debug lacuna summon | move <move> | health <share>} and {@code globe raise [radius] |
 * close | show}: the ways a capture or a test reaches the Lacuna and its arena without a Hollow Star.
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
                                .then(Commands.argument("move", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                                Arrays.stream(LacunaPattern.Move.values()).map(m -> m.name().toLowerCase(Locale.ROOT)), b))
                                        .executes(c -> move(c.getSource(), StringArgumentType.getString(c, "move")))))
                        .then(Commands.literal("health")
                                .then(Commands.argument("share", DoubleArgumentType.doubleArg(0.01D, 1.0D))
                                        .executes(c -> health(c.getSource(), DoubleArgumentType.getDouble(c, "share"))))))
                .then(Commands.literal("globe")
                        .then(Commands.literal("raise")
                                .executes(c -> raise(c.getSource(), GlobeShape.DEFAULT))
                                .then(Commands.argument("radius", IntegerArgumentType.integer(GlobeShape.SMALLEST, GlobeShape.LARGEST))
                                        .executes(c -> raise(c.getSource(), IntegerArgumentType.getInteger(c, "radius")))))
                        .then(Commands.literal("close").executes(c -> close(c.getSource())))
                        .then(Commands.literal("show").executes(c -> show(c.getSource())))));
    }

    /** Steps a Lacuna down twelve blocks ahead of the caller, to lock onto them. */
    private static int summon(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        LacunaEntity lacuna = MagicalEntities.LACUNA.get().create(player.serverLevel(), EntitySpawnReason.COMMAND);
        if (lacuna == null) {
            return 0;
        }
        Vec3 look = player.getLookAngle().multiply(1.0D, 0.0D, 1.0D);
        look = look.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : look.normalize();
        Vec3 at = player.position().add(look.scale(12.0D)).add(0.0D, 2.0D, 0.0D);
        lacuna.moveTo(at.x, at.y, at.z, player.getYRot() + 180.0F, 0.0F);
        lacuna.setSummoner(player.getUUID());
        player.serverLevel().addFreshEntity(lacuna);
        source.sendSuccess(() -> Component.literal("The Lacuna steps down"), false);
        return 1;
    }

    private static List<LacunaEntity> lacunae(CommandSourceStack source) {
        List<LacunaEntity> out = new ArrayList<>();
        for (LacunaGlobeEntity globe : LacunaGlobeEntity.live()) {
            if (globe.level() == source.getLevel()) {
                out.addAll(Bodies.of(source.getLevel(), LacunaEntity.class, globe.getBoundingBox().inflate(globe.radius() + 2), LacunaEntity::isAlive));
            }
        }
        return out;
    }

    private static int move(CommandSourceStack source, String name) {
        LacunaPattern.Move move;
        try {
            move = LacunaPattern.Move.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            source.sendFailure(Component.literal("No move " + name));
            return 0;
        }
        List<LacunaEntity> all = lacunae(source);
        all.forEach(l -> l.force(move));
        source.sendSuccess(() -> Component.literal(all.size() + " Lacuna(e) " + move.name().toLowerCase(Locale.ROOT)), false);
        return all.size();
    }

    private static int health(CommandSourceStack source, double share) {
        List<LacunaEntity> all = lacunae(source);
        all.forEach(l -> l.setHealth((float) (l.getMaxHealth() * share)));
        return all.size();
    }

    private static int raise(CommandSourceStack source, int radius) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        LacunaGlobeEntity globe = LacunaGlobeEntity.raise(player.serverLevel(), player.blockPosition().below(), radius);
        source.sendSuccess(() -> Component.literal("Raised an arena of radius " + globe.radius()), false);
        return 1;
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
        source.sendSuccess(() -> Component.literal("Closed " + closed + " arena(s)"), false);
        return count;
    }

    private static int show(CommandSourceStack source) {
        for (LacunaGlobeEntity globe : LacunaGlobeEntity.live()) {
            source.sendSuccess(() -> Component.literal(String.format("Arena at %.0f %.0f %.0f, radius %d, %s",
                    globe.getX(), globe.getY(), globe.getZ(), globe.radius(), globe.formed() ? "formed" : "forming")), false);
        }
        if (LacunaGlobeEntity.live().isEmpty()) {
            source.sendSuccess(() -> Component.literal("No arena stands"), false);
        }
        return LacunaGlobeEntity.live().size();
    }
}
