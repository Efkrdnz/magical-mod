package com.efkrdnz.magical.magic.blast;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.MagicAttribute;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.Coordinates;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.world.entity.Entity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /magical-debug blast <attribute> [power] [radius] [destruction] [visual]} sets one off where
 * the player looks (the block hit within 96, else 12 ahead), owned by the player so they and their
 * allies are spared. The four numbers are the four independent axes of a {@link BlastSpec}; left out,
 * they are 12 damage, radius 5, no destruction, and a fireball three fifths of the radius.
 *
 * <p>{@code /magical-debug blast nuke <attribute> [harmless]} is the biggest each sequence gets: power
 * 400, radius 64, destruction 30 (a crater some 27 blocks across the bowl), a 24-block fireball;
 * {@code harmless} keeps the size and takes away the damage and the crater.
 *
 * <p>{@code /magical-debug blast gallery [visual] [destruction]} sets off one of every attribute in a
 * row across the view, harmless unless a destruction is given: the way to compare them side by side.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class BlastCommands {
    private static final double AIM = 96.0D;
    private static final float POWER = 12.0F;
    private static final float RADIUS = 5.0F;
    /** {@code blast nuke <attribute> [harmless]}: as big as a blast comes, short of the caps. */
    private static final float NUKE_POWER = 400.0F;
    private static final float NUKE_RADIUS = 64.0F;
    private static final float NUKE_DESTRUCTION = 30.0F;
    private static final float NUKE_VISUAL = 24.0F;

    private BlastCommands() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> blast = Commands.literal("blast");
        RequiredArgumentBuilder<CommandSourceStack, Coordinates> at = Commands.argument("pos", Vec3Argument.vec3());
        for (MagicAttribute attribute : MagicAttribute.values()) {
            blast.then(numbers(attribute, c -> aim(c.getSource().getPlayerOrException())));
            at.then(numbers(attribute, c -> Vec3Argument.getVec3(c, "pos")));
        }
        blast.then(Commands.literal("at").then(at));
        LiteralArgumentBuilder<CommandSourceStack> nuke = Commands.literal("nuke");
        for (MagicAttribute attribute : MagicAttribute.values()) {
            nuke.then(Commands.literal(attribute.name().toLowerCase(Locale.ROOT))
                    .executes(c -> fire(c, aim(c.getSource().getPlayerOrException()), attribute, NUKE_POWER, NUKE_RADIUS, NUKE_DESTRUCTION, NUKE_VISUAL))
                    .then(Commands.literal("harmless")
                            .executes(c -> fire(c, aim(c.getSource().getPlayerOrException()), attribute, 0.0F, NUKE_RADIUS, 0.0F, NUKE_VISUAL))));
        }
        blast.then(nuke);
        blast.then(Commands.literal("stats")
                .then(Commands.literal("on").executes(c -> stats(c, true)))
                .then(Commands.literal("off").executes(c -> stats(c, false))));
        blast.then(Commands.literal("gallery")
                .executes(c -> gallery(c, 2.0F, 0.0F))
                .then(Commands.argument("visual", FloatArgumentType.floatArg(BlastSpec.MIN_VISUAL, BlastSpec.MAX_VISUAL))
                        .executes(c -> gallery(c, f(c, "visual"), 0.0F))
                        .then(Commands.argument("destruction", FloatArgumentType.floatArg(0.0F, BlastSpec.MAX_DESTRUCTION))
                                .executes(c -> gallery(c, f(c, "visual"), f(c, "destruction"))))));
        event.getDispatcher().register(Commands.literal("magical-debug").requires(source -> source.hasPermission(2)).then(blast));
    }

    @FunctionalInterface
    private interface Where {
        Vec3 at(CommandContext<CommandSourceStack> c) throws CommandSyntaxException;
    }

    /** {@code <attribute> [power] [radius] [destruction] [visual]}, each number optional from the right. */
    private static LiteralArgumentBuilder<CommandSourceStack> numbers(MagicAttribute attribute, Where where) {
        String name = attribute.name().toLowerCase(Locale.ROOT);
        return Commands.literal(name)
                .executes(c -> fire(c, where.at(c), attribute, POWER, RADIUS, 0.0F, Float.NaN))
                .then(Commands.argument("power", FloatArgumentType.floatArg(0.0F, BlastSpec.MAX_POWER))
                        .executes(c -> fire(c, where.at(c), attribute, f(c, "power"), RADIUS, 0.0F, Float.NaN))
                        .then(Commands.argument("radius", FloatArgumentType.floatArg(BlastSpec.MIN_RADIUS, BlastSpec.MAX_RADIUS))
                                .executes(c -> fire(c, where.at(c), attribute, f(c, "power"), f(c, "radius"), 0.0F, Float.NaN))
                                .then(Commands.argument("destruction", FloatArgumentType.floatArg(0.0F, BlastSpec.MAX_DESTRUCTION))
                                        .executes(c -> fire(c, where.at(c), attribute, f(c, "power"), f(c, "radius"), f(c, "destruction"), Float.NaN))
                                        .then(Commands.argument("visual", FloatArgumentType.floatArg(BlastSpec.MIN_VISUAL, BlastSpec.MAX_VISUAL))
                                                .executes(c -> fire(c, where.at(c), attribute, f(c, "power"), f(c, "radius"), f(c, "destruction"), f(c, "visual")))))));
    }

    private static int stats(CommandContext<CommandSourceStack> c, boolean on) {
        BlastStats.enable(on);
        c.getSource().sendSuccess(() -> Component.literal("Blast stats " + (on ? "on: each blast reports its server cost when it ends" : "off")), false);
        return 1;
    }

    private static float f(CommandContext<CommandSourceStack> c, String name) {
        return FloatArgumentType.getFloat(c, name);
    }

    private static int fire(CommandContext<CommandSourceStack> c, Vec3 at, MagicAttribute attribute, float power, float radius, float destruction, float visual) {
        // Owned by the player who asked, if a player asked: they and their allies are spared.
        Entity owner = c.getSource().getEntity();
        BlastSpec spec = new BlastSpec(attribute, power, radius, destruction, Float.isNaN(visual) ? radius * 0.6F : visual);
        MagicExplosionService.explode(c.getSource().getLevel(), at, spec, owner);
        c.getSource().sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
                "%s blast: power %.1f, radius %.1f, destruction %.1f (crater reach %.1f), visual %.1f",
                attribute.name().toLowerCase(Locale.ROOT), spec.power(), spec.radius(), spec.destruction(),
                BlastCrater.reach(spec.effectiveDestruction()), spec.visualSize())), false);
        return 1;
    }

    private static int gallery(CommandContext<CommandSourceStack> c, float visual, float destruction) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        Vec3 look = player.getLookAngle().multiply(1.0D, 0.0D, 1.0D);
        look = look.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 0.0D, 1.0D) : look.normalize();
        Vec3 right = new Vec3(-look.z, 0.0D, look.x);
        MagicAttribute[] all = MagicAttribute.values();
        double spacing = visual * 3.2D + 3.0D;
        double ahead = spacing * all.length * 0.45D + 8.0D;
        Vec3 middle = player.position().add(look.scale(ahead)).add(0.0D, visual * 1.2D + 1.0D, 0.0D);
        for (int i = 0; i < all.length; i++) {
            double across = (i - (all.length - 1) * 0.5D) * spacing;
            BlastSpec spec = new BlastSpec(all[i], 0.0F, Math.max(BlastSpec.MIN_RADIUS, visual * 1.5F), destruction, visual);
            MagicExplosionService.explode(player.serverLevel(), middle.add(right.scale(across)), spec, player);
        }
        c.getSource().sendSuccess(() -> Component.literal("Every attribute, left to right: "
                + String.join(", ", java.util.Arrays.stream(all).map(a -> a.name().toLowerCase(Locale.ROOT)).toList())), false);
        return all.length;
    }

    private static Vec3 aim(ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(AIM));
        BlockHitResult hit = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() == HitResult.Type.BLOCK) {
            return hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getUnitVec3i()).scale(0.5D));
        }
        return eye.add(player.getLookAngle().scale(12.0D));
    }
}
