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
import com.efkrdnz.magical.registry.MagicalEntities;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.List;
import java.util.Locale;

/**
 * {@code /magical-debug beast arena ...} sets floor beasts on iron golems (see {@link #arena()}).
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
                .then(Commands.literal("beast").then(bear).then(lion()).then(arena())));
    }

    // ------------------------------------------------------------------ the lion

    private static final String[] LION_MOVES = {"swipe", "spit", "roar", "leap", "sun", "douse"};

    /**
     * {@code lion <move>} makes every Ashmane Lion within 32 blocks do that move at the player now;
     * {@code lion hunt} has each hunt only the player; {@code lion mane <0-12>} sets the mane.
     */
    private static LiteralArgumentBuilder<CommandSourceStack> lion() {
        LiteralArgumentBuilder<CommandSourceStack> lion = Commands.literal("lion");
        for (String move : LION_MOVES) {
            lion.then(Commands.literal(move).executes(c -> eachLion(c.getSource(), (l, p) -> l.force(move, p))));
        }
        lion.then(Commands.literal("hunt").executes(c -> eachLion(c.getSource(), (l, p) -> l.fixQuarry(p))));
        lion.then(Commands.literal("mane").then(Commands.argument("value", DoubleArgumentType.doubleArg(0, com.efkrdnz.magical.beast.lion.Mane.MAX))
                .executes(c -> {
                    double value = DoubleArgumentType.getDouble(c, "value");
                    return eachLion(c.getSource(), (l, p) -> l.setMane(value));
                })));
        return lion;
    }

    private static int eachLion(CommandSourceStack source, java.util.function.BiConsumer<AshmaneLionEntity, ServerPlayer> act)
            throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        List<AshmaneLionEntity> lions = Bodies.of(player.serverLevel(), AshmaneLionEntity.class, player.getBoundingBox().inflate(REACH));
        lions.forEach(l -> act.accept(l, player));
        return lions.size();
    }

    // ------------------------------------------------------------------ the arena

    private static final String[] BEASTS = {"wolf", "bear", "lion"};
    private static final String[] AGES = {"yearling", "prime", "grizzled"};

    /**
     * {@code arena <wolf|bear> <rank> [beasts] [golems] [age]}: that many beasts and iron golems ten
     * blocks ahead of the player, twelve apart and facing each other, each set on the nearest of the
     * other side. Kept from despawning; clear them with {@code /kill @e[type=!player]}.
     */
    private static LiteralArgumentBuilder<CommandSourceStack> arena() {
        LiteralArgumentBuilder<CommandSourceStack> arena = Commands.literal("arena");
        for (String kind : BEASTS) {
            var rank = Commands.argument("rank", IntegerArgumentType.integer(1, 5))
                    .executes(c -> arena(c.getSource(), kind, rank(c), 1, 1, "prime"));
            var beasts = Commands.argument("beasts", IntegerArgumentType.integer(1, 8))
                    .executes(c -> arena(c.getSource(), kind, rank(c), IntegerArgumentType.getInteger(c, "beasts"), 1, "prime"));
            var golems = Commands.argument("golems", IntegerArgumentType.integer(0, 8))
                    .executes(c -> arena(c.getSource(), kind, rank(c), IntegerArgumentType.getInteger(c, "beasts"),
                            IntegerArgumentType.getInteger(c, "golems"), "prime"));
            for (String age : AGES) {
                golems.then(Commands.literal(age).executes(c -> arena(c.getSource(), kind, rank(c),
                        IntegerArgumentType.getInteger(c, "beasts"), IntegerArgumentType.getInteger(c, "golems"), age)));
            }
            arena.then(Commands.literal(kind).then(rank.then(beasts.then(golems))));
        }
        return arena;
    }

    private static com.efkrdnz.magical.beast.BeastRank rank(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c) {
        return com.efkrdnz.magical.beast.BeastRank.of(IntegerArgumentType.getInteger(c, "rank"));
    }

    private static int arena(CommandSourceStack source, String kind, com.efkrdnz.magical.beast.BeastRank rank,
                             int beasts, int golems, String ageKey) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        net.minecraft.server.level.ServerLevel level = player.serverLevel();
        com.efkrdnz.magical.beast.BeastAge age = com.efkrdnz.magical.beast.BeastAge.of(ageKey);
        float yaw = player.getYRot() * net.minecraft.util.Mth.DEG_TO_RAD;
        net.minecraft.world.phys.Vec3 forward = new net.minecraft.world.phys.Vec3(-net.minecraft.util.Mth.sin(yaw), 0, net.minecraft.util.Mth.cos(yaw));
        net.minecraft.world.phys.Vec3 side = new net.minecraft.world.phys.Vec3(forward.z, 0, -forward.x);
        net.minecraft.world.phys.Vec3 middle = player.position().add(forward.scale(10));
        java.util.List<net.minecraft.world.entity.Mob> beastSide = new java.util.ArrayList<>();
        java.util.List<net.minecraft.world.entity.Mob> golemSide = new java.util.ArrayList<>();
        for (int i = 0; i < beasts; i++) {
            net.minecraft.world.entity.Mob beast = switch (kind) {
                case "wolf" -> MagicalEntities.THUNDERHORN_WOLF.get().create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                case "lion" -> MagicalEntities.ASHMANE_LION.get().create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                default -> MagicalEntities.IRONCLAD_BEAR.get().create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            };
            if (beast instanceof ThunderhornWolfEntity wolf) {
                wolf.setAge(age, true);
                wolf.setRank(rank, true);
            } else if (beast instanceof IroncladBearEntity ironclad) {
                ironclad.setAge(age, true);
                ironclad.setRank(rank, true);
            } else if (beast instanceof AshmaneLionEntity lion) {
                lion.setAge(age, true);
                lion.setRank(rank, true);
            }
            double spread = beast.getBbWidth() + 1.0;
            place(level, beast, middle.add(side.scale(6)).add(forward.scale((i - (beasts - 1) * 0.5) * spread)), side.reverse());
            beastSide.add(beast);
        }
        for (int i = 0; i < golems; i++) {
            net.minecraft.world.entity.animal.IronGolem golem = net.minecraft.world.entity.EntityType.IRON_GOLEM.create(level,
                    net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            place(level, golem, middle.add(side.scale(-6)).add(forward.scale((i - (golems - 1) * 0.5) * 2.2)), side);
            golemSide.add(golem);
        }
        beastSide.forEach(b -> b.setTarget(nearest(b, golemSide)));
        golemSide.forEach(g -> g.setTarget(nearest(g, beastSide)));
        if (level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
            source.sendFailure(net.minecraft.network.chat.Component.literal(
                    "The difficulty is peaceful, which removes monsters: /difficulty easy first."));
        }
        source.sendSuccess(() -> net.minecraft.network.chat.Component.literal(beasts + " " + kind + (beasts == 1 ? "" : "s")
                + " (rank " + rank.number() + ", " + age.key() + ") against " + golems + " iron golem" + (golems == 1 ? "" : "s")), true);
        return beasts + golems;
    }

    /** On the ground at that column, facing {@code facing}, kept from despawning. */
    private static void place(net.minecraft.server.level.ServerLevel level, net.minecraft.world.entity.Mob mob,
                              net.minecraft.world.phys.Vec3 at, net.minecraft.world.phys.Vec3 facing) {
        int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.util.Mth.floor(at.x), net.minecraft.util.Mth.floor(at.z));
        float yaw = (float) (net.minecraft.util.Mth.atan2(facing.z, facing.x) * net.minecraft.util.Mth.RAD_TO_DEG) - 90.0F;
        mob.moveTo(at.x, y, at.z, yaw, 0.0F);
        mob.setYHeadRot(yaw);
        mob.setYBodyRot(yaw);
        mob.setPersistenceRequired();
        level.addFreshEntity(mob);
    }

    private static net.minecraft.world.entity.LivingEntity nearest(net.minecraft.world.entity.Mob from,
                                                                   java.util.List<net.minecraft.world.entity.Mob> others) {
        return others.stream().min(java.util.Comparator.comparingDouble(from::distanceToSqr)).orElse(null);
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
