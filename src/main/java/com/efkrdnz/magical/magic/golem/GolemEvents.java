package com.efkrdnz.magical.magic.golem;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.golem.GolemEntity;
import com.efkrdnz.magical.magic.MagicAttribute;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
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
 * the way to compare them side by side; {@code golem titan [rank] [attributes]} stands a titan;
 * {@code golem clear} removes every golem within 96.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class GolemEvents {
    private static final double AHEAD = 8.0D;
    private static final double SPACING = 4.5D;

    private GolemEvents() {}

    /** A Wind golem's air turns a thrown thing aside before it lands ({@link GolemEntity#turnsAside}). */
    @SubscribeEvent
    public static void onProjectileImpact(net.neoforged.neoforge.event.entity.ProjectileImpactEvent event) {
        if (event.getRayTraceResult() instanceof net.minecraft.world.phys.EntityHitResult hit
                && hit.getEntity() instanceof GolemEntity golem && golem.turnsAside(event.getProjectile())) {
            event.setCanceled(true);
        }
    }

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
                    .then(Commands.argument("rank", IntegerArgumentType.integer(GolemRank.MIN, GolemRank.COMMON_MAX))
                            .executes(c -> stand(c, attribute, IntegerArgumentType.getInteger(c, "rank"), 1))
                            .then(Commands.argument("count", IntegerArgumentType.integer(1, 12))
                                    .executes(c -> stand(c, attribute, IntegerArgumentType.getInteger(c, "rank"), IntegerArgumentType.getInteger(c, "count"))))));
        }
        golem.then(Commands.literal("all")
                .executes(c -> all(c, 1))
                .then(Commands.argument("rank", IntegerArgumentType.integer(GolemRank.MIN, GolemRank.COMMON_MAX))
                        .executes(c -> all(c, IntegerArgumentType.getInteger(c, "rank")))));
        golem.then(Commands.literal("titan")
                .executes(c -> titan(c, GolemRank.TITAN_MIN, ""))
                .then(Commands.argument("rank", IntegerArgumentType.integer(GolemRank.TITAN_MIN, GolemRank.MAX))
                        .executes(c -> titan(c, IntegerArgumentType.getInteger(c, "rank"), ""))
                        .then(Commands.argument("attributes", StringArgumentType.greedyString())
                                .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                        java.util.Arrays.stream(MagicAttribute.values()).map(a -> a.name().toLowerCase(Locale.ROOT)), b))
                                .executes(c -> titan(c, IntegerArgumentType.getInteger(c, "rank"), StringArgumentType.getString(c, "attributes"))))));
        golem.then(Commands.literal("clear").executes(GolemEvents::clear));
        LiteralArgumentBuilder<CommandSourceStack> call = Commands.literal("call");
        for (String move : GolemEntity.CALLS) {
            call.then(Commands.literal(move).executes(c -> call(c, move)));
        }
        golem.then(call);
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

    /**
     * {@code golem titan [rank] [attributes]}: a titan eight blocks ahead, of the attributes named
     * (space or comma separated, as many as the rank carries) or of attributes drawn at random.
     */
    private static int titan(CommandContext<CommandSourceStack> c, int rank, String names) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        int wanted = GolemRank.of(rank).attributes();
        java.util.List<MagicAttribute> attributes = new java.util.ArrayList<>();
        for (String name : names.split("[ ,]+")) {
            if (name.isBlank()) {
                continue;
            }
            MagicAttribute attribute = GolemEntity.parse(name);
            if (attribute == null) {
                c.getSource().sendFailure(Component.literal("No attribute named " + name));
                return 0;
            }
            if (!attributes.contains(attribute)) {
                attributes.add(attribute);
            }
        }
        java.util.List<MagicAttribute> rest = new java.util.ArrayList<>(java.util.Arrays.asList(MagicAttribute.values()));
        rest.removeAll(attributes);
        java.util.Collections.shuffle(rest);
        while (attributes.size() < wanted && !rest.isEmpty()) {
            attributes.add(rest.remove(0));
        }
        while (attributes.size() > wanted) {
            attributes.remove(attributes.size() - 1);
        }
        ServerLevel level = player.serverLevel();
        float yaw = player.getYRot();
        Vec3 forward = Vec3.directionFromRotation(0.0F, yaw);
        Vec3 at = player.position().add(forward.scale(AHEAD + GolemRank.of(rank).scale()));
        GolemEntity golem = GolemEntity.titan(level, attributes, rank, at, yaw + 180.0F);
        if (!level.addFreshEntity(golem)) {
            c.getSource().sendFailure(Component.literal("The titan could not stand there"));
            return 0;
        }
        c.getSource().sendSuccess(() -> Component.literal("Stood a titan of rank " + rank + ": " + attributes
                + ", knowing " + golem.book().size() + " skill(s)"), true);
        return 1;
    }

    /**
     * {@code golem call <move>}: every golem within 48 turns on the player and does that move now,
     * its clocks aside - the way a capture or a test sees a particular move.
     */
    private static int call(CommandContext<CommandSourceStack> c, String move) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        int done = 0;
        for (GolemEntity golem : player.serverLevel().getEntitiesOfClass(GolemEntity.class, player.getBoundingBox().inflate(48.0D))) {
            if (golem.getTarget() == null) {
                golem.setTarget(player);
            }
            if (golem.call(move)) {
                done++;
            }
        }
        int called = done;
        c.getSource().sendSuccess(() -> Component.literal(called + " golem(s) called " + move), true);
        return called;
    }

    private static int clear(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        int removed = 0;
        for (GolemEntity golem : player.serverLevel().getEntitiesOfClass(GolemEntity.class, player.getBoundingBox().inflate(96.0D))) {
            golem.discard();
            removed++;
        }
        int done = removed;
        c.getSource().sendSuccess(() -> Component.literal("Removed " + done + " golem(s)"), true);
        return removed;
    }
}
