package com.efkrdnz.magical.magic.golem;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.golem.GolemEntity;
import com.efkrdnz.magical.magic.MagicAttribute;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * The golem's ties to the rest of the game: a soul golem drinks what dies near it, and the debug
 * commands that stand golems up for a test or a capture.
 *
 * <p>{@code /magical-debug golem <attribute> [rank] [count]} stands that many golems in a row eight
 * blocks ahead of the player, facing them; {@code golem all [rank]} one of every attribute in a row,
 * the way to compare them side by side; {@code golem clear} removes every golem within 64.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class GolemEvents {
    private static final double AHEAD = 8.0D;
    private static final double SPACING = 4.5D;

    private GolemEvents() {}

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level) || dead instanceof GolemEntity) {
            return;
        }
        for (GolemEntity golem : level.getEntitiesOfClass(GolemEntity.class, dead.getBoundingBox().inflate(GolemNature.KILL_REACH),
                g -> g.nature().regen() == GolemNature.Regen.KILLS)) {
            golem.fed();
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> golem = Commands.literal("golem");
        for (MagicAttribute attribute : MagicAttribute.values()) {
            golem.then(Commands.literal(attribute.name().toLowerCase(Locale.ROOT))
                    .executes(c -> stand(c, attribute, 1, 1))
                    .then(Commands.argument("rank", IntegerArgumentType.integer(GolemRank.MIN, GolemRank.MAX))
                            .executes(c -> stand(c, attribute, IntegerArgumentType.getInteger(c, "rank"), 1))
                            .then(Commands.argument("count", IntegerArgumentType.integer(1, 12))
                                    .executes(c -> stand(c, attribute, IntegerArgumentType.getInteger(c, "rank"), IntegerArgumentType.getInteger(c, "count"))))));
        }
        golem.then(Commands.literal("all")
                .executes(c -> all(c, 1))
                .then(Commands.argument("rank", IntegerArgumentType.integer(GolemRank.MIN, GolemRank.MAX))
                        .executes(c -> all(c, IntegerArgumentType.getInteger(c, "rank")))));
        golem.then(Commands.literal("clear").executes(GolemEvents::clear));
        event.getDispatcher().register(Commands.literal("magical-debug").requires(source -> source.hasPermission(2)).then(golem));
    }

    private static int stand(CommandContext<CommandSourceStack> c, MagicAttribute attribute, int rank, int count) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        MagicAttribute[] row = new MagicAttribute[count];
        java.util.Arrays.fill(row, attribute);
        return row(c, player, row, rank);
    }

    private static int all(CommandContext<CommandSourceStack> c, int rank) throws CommandSyntaxException {
        return row(c, c.getSource().getPlayerOrException(), MagicAttribute.values(), rank);
    }

    private static int row(CommandContext<CommandSourceStack> c, ServerPlayer player, MagicAttribute[] attributes, int rank) {
        ServerLevel level = player.serverLevel();
        float yaw = player.getYRot();
        Vec3 forward = Vec3.directionFromRotation(0.0F, yaw);
        Vec3 side = new Vec3(-forward.z, 0.0D, forward.x);
        double spacing = SPACING * GolemRank.of(rank).scale();
        Vec3 centre = player.position().add(forward.scale(AHEAD + spacing * 0.5D));
        int stood = 0;
        for (int i = 0; i < attributes.length; i++) {
            Vec3 at = centre.add(side.scale((i - (attributes.length - 1) * 0.5D) * spacing));
            GolemEntity golem = GolemEntity.make(level, attributes[i], rank, at, yaw + 180.0F);
            if (level.addFreshEntity(golem)) {
                stood++;
            }
        }
        int done = stood;
        c.getSource().sendSuccess(() -> Component.literal("Stood " + done + " golem(s) of rank " + GolemRank.of(rank).rank()), true);
        return stood;
    }

    private static int clear(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        int removed = 0;
        for (GolemEntity golem : player.serverLevel().getEntitiesOfClass(GolemEntity.class, player.getBoundingBox().inflate(64.0D))) {
            golem.discard();
            removed++;
        }
        int done = removed;
        c.getSource().sendSuccess(() -> Component.literal("Removed " + done + " golem(s)"), true);
        return removed;
    }
}
