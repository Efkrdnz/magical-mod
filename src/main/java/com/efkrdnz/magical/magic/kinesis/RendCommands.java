package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.SpaceSubspaceEntity;
import com.efkrdnz.magical.magic.SpaceAuthorityService;
import com.efkrdnz.magical.magic.kinesis.rend.Cracks;
import com.efkrdnz.magical.magic.kinesis.rend.TearSize.Kind;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.magic.skill.kinesis.rend.CrackService;
import com.efkrdnz.magical.magic.skill.kinesis.rend.TearService;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /magical-debug rend crack | shatter | tear slit|door|gate | shut | clear | stance | squeeze <radius>}: the hands of Space with
 * no hands and no price. They still want the Authority of Space and the last rung, or the next tick ends
 * what they made.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class RendCommands {
    private static final double AHEAD = 4.0D;

    private RendCommands() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> tear = Commands.literal("tear");
        tear.then(Commands.literal("shared").executes(context -> {
            TearService.conjure(context.getSource().getPlayerOrException(), Kind.SLIT, true);
            return 1;
        }));
        for (Kind kind : List.of(Kind.SLIT, Kind.DOOR, Kind.GATE)) {
            tear.then(Commands.literal(kind.name().toLowerCase(Locale.ROOT)).executes(context -> {
                TearService.conjure(context.getSource().getPlayerOrException(), kind);
                return 1;
            }));
        }
        event.getDispatcher().register(Commands.literal("magical-debug").requires(source -> source.hasPermission(2))
                .then(Commands.literal("rend")
                        .then(Commands.literal("crack").executes(context -> crack(context.getSource())))
                        .then(Commands.literal("shatter").executes(context -> shatter(context.getSource())))
                        .then(Commands.literal("chop").executes(context -> {
                            com.efkrdnz.magical.magic.skill.kinesis.rend.CrackService.chop(context.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("squeeze").then(Commands.argument("radius", FloatArgumentType.floatArg(1.0F, 32.0F))
                                .executes(context -> squeeze(context.getSource(), FloatArgumentType.getFloat(context, "radius")))))
                        .then(Commands.literal("stance").executes(context -> {
                            ReadyHands.choose(context.getSource().getPlayerOrException(), HandStance.REND);
                            return 1;
                        }))
                        .then(Commands.literal("shut").executes(context -> shut(context.getSource())))
                        .then(Commands.literal("clear").executes(context -> {
                            CrackService.forget(context.getSource().getPlayerOrException().getUUID());
                            return 1;
                        }))
                        .then(tear)
                        .then(Commands.literal("rift")
                                .then(Commands.literal("enter").executes(context -> rift(context.getSource(), HandPair.RIGHT, false)))
                                .then(Commands.literal("pull").executes(context -> rift(context.getSource(), HandPair.LEFT, true)))
                                .then(Commands.literal("leave").executes(context -> rift(context.getSource(), HandPair.RIGHT, true)))))
                .then(Commands.literal("hands").then(Commands.literal("mode")
                        .then(Commands.argument("mode", com.mojang.brigadier.arguments.StringArgumentType.word())
                                .suggests((context, builder) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                        java.util.Arrays.stream(StanceMode.values()).map(StanceMode::key), builder))
                                .executes(context -> mode(context.getSource(), com.mojang.brigadier.arguments.StringArgumentType.getString(context, "mode")))))));
    }

    /** The Rift's buttons as the mode has them, the mode set first: enter and leave are the right, pull the left. */
    private static int rift(CommandSourceStack source, int side, boolean inside) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        mode(source, "rift");
        if (inside != com.efkrdnz.magical.magic.skill.kinesis.rend.RiftService.inRift(player)) {
            return 0;
        }
        com.efkrdnz.magical.magic.skill.kinesis.rend.RiftService.cool(player.getUUID());
        com.efkrdnz.magical.magic.skill.kinesis.rend.RiftService.press(player, side);
        return 1;
    }

    /** Sets the mode of its stance, the hands called out in that stance. */
    private static int mode(CommandSourceStack source, String name) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        StanceMode mode;
        try {
            mode = StanceMode.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            source.sendFailure(net.minecraft.network.chat.Component.literal("No mode " + name));
            return 0;
        }
        player.getData(com.efkrdnz.magical.registry.MagicalAttachments.MAGIC_STATE).setKinesisMode(mode.stance().name(), mode.name());
        ReadyHands.choose(player, mode.stance());
        ReadyHands.tell(player);
        return 1;
    }

    private static int crack(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Vec3 look = player.getLookAngle();
        return CrackService.leaveAt(player, player.getEyePosition().add(look.scale(AHEAD)), look) == null ? 0 : 1;
    }

    private static int shatter(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        List<Cracks.Crack> standing = CrackService.cracks(player).standing();
        if (standing.isEmpty()) {
            return 0;
        }
        CrackService.shatter(player, standing.get(standing.size() - 1), player.getLookAngle());
        return 1;
    }

    private static int shut(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        TearService.standing(player).stream().findFirst().ifPresent(tear -> TearService.shut(player, tear));
        return TearService.standing(player).size();
    }

    private static int squeeze(CommandSourceStack source, float radius) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SpaceSubspaceEntity domain = SpaceAuthorityService.activeSubspace(player, player.getData(MagicalAttachments.MAGIC_STATE));
        if (domain == null) {
            return 0;
        }
        domain.squeeze(radius);
        return 1;
    }
}
