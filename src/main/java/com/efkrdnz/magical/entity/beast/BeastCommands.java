package com.efkrdnz.magical.entity.beast;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.beast.bear.IroncladRules;
import com.efkrdnz.magical.beast.bear.PlateArmour;
import com.efkrdnz.magical.magic.service.Bodies;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.List;
import java.util.Locale;

/**
 * {@code /magical-debug beast bear ...}: every Ironclad Bear within 32 blocks of the player, for
 * captures and play-testing. {@code <move>} makes each one do that move at the player now; {@code
 * hunt} has each hunt only the player; {@code crack <zone> <n>} cracks a plate that far (three takes
 * it off), {@code mend} puts every plate back, {@code store <amount>} fills the back with kept magic.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class BeastCommands {
    private static final double REACH = 32.0;
    private static final String[] MOVES = {"swipe", "slam", "charge", "brace", "throw", "ironfall"};

    private BeastCommands() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> bear = Commands.literal("bear");
        for (String move : MOVES) {
            bear.then(Commands.literal(move).executes(c -> each(c.getSource(), (b, p) -> b.force(move, p))));
        }
        bear.then(Commands.literal("hunt").executes(c -> each(c.getSource(), (b, p) -> b.fixQuarry(p))));
        bear.then(Commands.literal("mend").executes(c -> each(c.getSource(), (b, p) -> b.setRank(b.beastRank(), true))));
        LiteralArgumentBuilder<CommandSourceStack> crack = Commands.literal("crack");
        for (PlateArmour.Zone zone : PlateArmour.Zone.values()) {
            crack.then(Commands.literal(zone.name().toLowerCase(Locale.ROOT))
                    .then(Commands.argument("cracks", IntegerArgumentType.integer(1, PlateArmour.CRACKS))
                            .executes(c -> {
                                int n = IntegerArgumentType.getInteger(c, "cracks");
                                return each(c.getSource(), (b, p) -> b.crackForCapture(zone, n));
                            })));
        }
        bear.then(crack);
        bear.then(Commands.literal("store").then(Commands.argument("amount", DoubleArgumentType.doubleArg(0))
                .executes(c -> {
                    double amount = DoubleArgumentType.getDouble(c, "amount");
                    return each(c.getSource(), (b, p) -> b.storeForCapture(Math.min(amount, IroncladRules.storeCap(b.beastRank()))));
                })));
        event.getDispatcher().register(Commands.literal("magical-debug").requires(s -> s.hasPermission(2))
                .then(Commands.literal("beast").then(bear)));
    }

    private interface Act {
        void on(IroncladBearEntity bear, ServerPlayer player);
    }

    private static int each(CommandSourceStack source, Act act) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        AABB box = player.getBoundingBox().inflate(REACH);
        List<IroncladBearEntity> bears = Bodies.of(player.serverLevel(), IroncladBearEntity.class, box);
        bears.forEach(bear -> act.on(bear, player));
        return bears.size();
    }
}
