package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.inscription.core.Charge;
import com.efkrdnz.magical.inscription.core.Circuit;
import com.efkrdnz.magical.inscription.core.Design;
import com.efkrdnz.magical.inscription.core.Drawing;
import com.efkrdnz.magical.inscription.core.Facing;
import com.efkrdnz.magical.inscription.core.Mark;
import com.efkrdnz.magical.inscription.core.MarkKind;
import com.efkrdnz.magical.inscription.core.Part;
import com.efkrdnz.magical.inscription.core.PlateKind;
import com.efkrdnz.magical.inscription.core.Preset;
import com.efkrdnz.magical.inscription.core.Reading;
import com.efkrdnz.magical.inscription.core.Review;
import com.efkrdnz.magical.inscription.core.Spell;
import com.efkrdnz.magical.inscription.core.Trigger;
import com.efkrdnz.magical.inscription.examples.ExampleItems;
import com.efkrdnz.magical.inscription.examples.ExampleShelf;
import com.efkrdnz.magical.network.InscriptionActPayload;
import com.efkrdnz.magical.registry.MagicalDataComponents;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** {@code /magical inscription ...}: the table, and what is in the hand. */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class InscriptionCommands {
    private InscriptionCommands() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("inscription")
                .then(Commands.literal("open").executes(context -> {
                    InscriptionService.open(context.getSource().getPlayerOrException());
                    return 1;
                }).then(Commands.argument("laid", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(Stream.concat(
                                Arrays.stream(Preset.values()).map(Preset::key),
                                Arrays.stream(PlateKind.values()).map(PlateKind::key)), builder))
                        .executes(context -> {
                            InscriptionService.open(context.getSource().getPlayerOrException(), StringArgumentType.getString(context, "laid"));
                            return 1;
                        })))
                .then(Commands.literal("show").executes(InscriptionCommands::show))
                .then(Commands.literal("stats").executes(InscriptionCommands::stats))
                .then(Commands.literal("fill").executes(InscriptionCommands::fill))
                .then(Commands.literal("clear").executes(InscriptionCommands::clear))
                .then(Commands.literal("preset").then(Commands.argument("name", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(Preset.values()).map(Preset::key), builder))
                        .executes(InscriptionCommands::preset)))
                .then(Commands.literal("example").then(Commands.argument("name", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                ExampleShelf.server().stream().map(ExampleShelf.Shelved::key), builder))
                        .executes(InscriptionCommands::example)));
    }

    /** Cuts a shipped example into what is held if it fits, or hands over its own item with it cut in. */
    private static int example(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String key = StringArgumentType.getString(context, "name");
        ExampleShelf.Shelved shelved = ExampleShelf.find(ExampleShelf.server(), key).orElse(null);
        if (shelved == null) {
            context.getSource().sendFailure(Component.translatable("inscription.magical.example.unknown", key));
            return 0;
        }
        ItemStack held = player.getMainHandItem();
        String name = shelved.entry().name();
        // An example that rewires forge runes is cut only into a forged weapon, whose runes it is matched to.
        boolean takesRunes = !ForgeRunes.carries(shelved.entry().drawing().design())
                || com.efkrdnz.magical.forge.ForgedWeapons.get(held).isPresent();
        if (Plates.of(held) == shelved.entry().plate() && takesRunes) {
            ExampleItems.cut(held, shelved.entry(), player.getGameProfile().getName(), UUID.randomUUID());
            context.getSource().sendSuccess(() -> Component.translatable("inscription.magical.example.cut", name), false);
            return 1;
        }
        ItemStack given = ExampleItems.cut(ExampleItems.defaultStack(shelved.entry().plate()), shelved.entry(),
                player.getGameProfile().getName(), UUID.randomUUID());
        if (!player.getInventory().add(given)) {
            player.drop(given, false);
        }
        context.getSource().sendSuccess(() -> Component.translatable("inscription.magical.example.given", name), false);
        return 1;
    }

    private static int preset(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        Preset preset = Preset.byKey(StringArgumentType.getString(context, "name"));
        ItemStack stack = player.getMainHandItem();
        if (preset == null || Plates.of(stack) != preset.drawing().design().plate()) {
            context.getSource().sendFailure(Component.translatable("inscription.magical.engrave.wrong_plate"));
            return 0;
        }
        stack.set(MagicalDataComponents.INSCRIPTION.get(),
                new Inscription(UUID.randomUUID(), player.getGameProfile().getName(), preset.drawing()));
        ChargeCodec.set(stack, Charge.EMPTY.filled(Inscription.of(stack).circuit()));
        return show(context);
    }

    private static int fill(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ItemStack stack = context.getSource().getPlayerOrException().getMainHandItem();
        Circuit circuit = held(context) == null ? null : ChargeCodec.circuit(stack);
        if (circuit == null) {
            return 0;
        }
        ChargeCodec.set(stack, ChargeCodec.of(stack).filled(circuit));
        return 1;
    }

    /** Works a contact of what is held, or the key, as an unattended capture cannot. */
    private static LiteralArgumentBuilder<CommandSourceStack> debug() {
        LiteralArgumentBuilder<CommandSourceStack> act = Commands.literal("act");
        for (InscriptionActPayload.Act key : InscriptionActPayload.Act.values()) {
            act.then(Commands.literal(Spell.key(key)).executes(context -> {
                InscriptionKey.act(context.getSource().getPlayerOrException(), key);
                return 1;
            }));
        }
        for (Trigger moment : new Trigger[] {Trigger.STRIKE, Trigger.STRUCK}) {
            act.then(Commands.literal(moment.key()).executes(context -> {
                for (Place place : Place.all()) {
                    InscriptionRuntimes.happened(context.getSource().getPlayerOrException(), place, moment);
                }
                return 1;
            }));
        }
        return Commands.literal("inscription").then(act).then(Commands.literal("burst").executes(InscriptionCommands::burst))
                .then(Commands.literal("card").executes(InscriptionCommands::card))
                .then(Commands.literal("throw").executes(InscriptionCommands::throwIt))
                .then(Commands.literal("place").then(Commands.argument("against", BlockPosArgument.blockPos())
                        .then(Commands.argument("face", StringArgumentType.word()).executes(InscriptionCommands::place))))
                .then(Commands.literal("machine").then(Commands.argument("at", BlockPosArgument.blockPos()).executes(InscriptionCommands::machine)));
    }

    /** Puts a copy of the core that is held into the machine there, as a hand would, for a capture. */
    private static int machine(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        BlockPos at = BlockPosArgument.getLoadedBlockPos(context, "at");
        ItemStack core = player.getMainHandItem();
        if (!(player.level().getBlockEntity(at) instanceof MachineBlockEntity machine) || Plates.of(core) != PlateKind.CORE) {
            return 0;
        }
        machine.insert(core.copyWithCount(1), player);
        return 1;
    }

    /** Lets go of the shell that is held. */
    private static int throwIt(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ItemStack stack = player.getMainHandItem();
        return stack.getItem() instanceof InscribedShellItem && stack.getItem().releaseUsing(stack, player.level(), player, 0) ? 1 : 0;
    }

    /** Sets a copy of the slab that is held against a face of this block. */
    private static int place(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        BlockPos against = BlockPosArgument.getLoadedBlockPos(context, "against");
        Direction face = Direction.byName(StringArgumentType.getString(context, "face"));
        ItemStack copy = player.getMainHandItem().copy();
        if (face == null || !(copy.getItem() instanceof InscribedSlabItem slab)) {
            return 0;
        }
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(against).add(face.getUnitVec3().scale(0.5D)), face, against, false);
        return slab.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, copy, hit)).consumesAction() ? 1 : 0;
    }

    /** Cuts the outline of its plate into what is held, live all round, with a full battery across the middle: to see where a plate lies. */
    private static int card(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ItemStack stack = context.getSource().getPlayerOrException().getMainHandItem();
        PlateKind plate = Plates.of(stack);
        if (plate == null) {
            return 0;
        }
        Mark[] marks = new Mark[plate.cells()];
        List<Integer> edge = IntStream.range(0, plate.cells()).filter(cell -> isEdge(plate, cell)).boxed().toList();
        for (int cell : edge) {
            int ways = 0;
            for (Facing way : Facing.values()) {
                ways |= edge.contains(plate.beside(cell, way)) ? way.bit() : 0;
            }
            marks[cell] = Mark.conduit(ways);
        }
        marks[edge.getFirst()] = Mark.of(MarkKind.SOURCE, Facing.EAST, 0);
        marks[edge.getLast()] = Mark.of(MarkKind.END, Facing.EAST, 0);
        for (int x = 2; x < Math.min(plate.width() - 2, 12); x++) {
            marks[plate.cell(x, plate.height() / 2)] = Mark.of(MarkKind.CAPACITOR, Facing.EAST, 1);
        }
        stack.set(MagicalDataComponents.INSCRIPTION.get(), new Inscription(UUID.randomUUID(), "", Drawing.blank(plate).with(Design.of(plate, marks))));
        ChargeCodec.set(stack, Charge.EMPTY.filled(ChargeCodec.circuit(stack)));
        return 1;
    }

    private static boolean isEdge(PlateKind plate, int cell) {
        boolean edge = false;
        for (Facing way : Facing.values()) {
            edge |= plate.beside(cell, way) < 0;
        }
        return edge && plate.has(plate.x(cell), plate.y(cell));
    }

    /** Goes off in the hand, at its first caster. */
    private static int burst(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ItemStack stack = player.getMainHandItem();
        Circuit circuit = held(context) == null ? null : ChargeCodec.circuit(stack);
        for (Part part : circuit == null ? List.<Part>of() : circuit.parts()) {
            if (part.kind() == MarkKind.CASTER) {
                ChargeCodec.set(stack, ChargeCodec.of(stack).burst(part.first()));
                InscriptionBurst.at(new HeldSite(player, new InscriptionHolder(player.level().dimension()), Place.MAIN), Place.MAIN.end(player), Math.max(1, part.value()));
                return 1;
            }
        }
        return 0;
    }

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("magical-debug").requires(source -> source.hasPermission(2)).then(debug()));
    }

    private static int clear(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ItemStack stack = context.getSource().getPlayerOrException().getMainHandItem();
        ChargeCodec.set(stack, Charge.EMPTY);
        return stack.remove(MagicalDataComponents.INSCRIPTION.get()) == null ? 0 : 1;
    }

    private static int show(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Inscription inscription = held(context);
        if (inscription == null) {
            return 0;
        }
        for (Reading.Line line : Reading.of(inscription.circuit())) {
            context.getSource().sendSuccess(() -> PhraseText.of(line.phrase()), false);
        }
        for (Review.Problem problem : Review.of(inscription.circuit(), null, Review.Book.OPEN)) {
            context.getSource().sendSuccess(() -> PhraseText.of(problem.phrase()), false);
        }
        return 1;
    }

    private static int stats(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Inscription inscription = held(context);
        if (inscription == null) {
            return 0;
        }
        Circuit circuit = inscription.circuit();
        context.getSource().sendSuccess(() -> Component.literal(circuit.design().plate().key() + ": " + circuit.design().cut() + " cells, "
                + circuit.parts().size() + " parts, " + circuit.nets() + " nets, " + circuit.slots(0) + " slots"), false);
        return circuit.parts().size();
    }

    private static Inscription held(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Inscription inscription = Inscription.of(context.getSource().getPlayerOrException().getMainHandItem());
        if (inscription == null) {
            context.getSource().sendFailure(Component.translatable("inscription.magical.engrave.none"));
        }
        return inscription;
    }
}
