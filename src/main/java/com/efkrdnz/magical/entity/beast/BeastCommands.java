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
 * captures and play-testing. {@code <move>} makes each one do that move now, at the nearest other body
 * (not the player, not a beast of its own side) or at the player if there is none; {@code
 * hunt} has each hunt only the player; {@code crack <zone> <n>} cracks a plate that far (three takes
 * it off), {@code mend} puts every plate back, {@code store <amount>} fills the back with kept magic.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class BeastCommands {
    private static final double REACH = 32.0;
    private static final String[] MOVES = {"swipe", "slam", "charge", "brace", "throw", "ironfall", "fault"};

    private BeastCommands() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> bear = Commands.literal("bear");
        for (String move : MOVES) {
            bear.then(Commands.literal(move).executes(c -> each(c.getSource(), (b, p) -> b.force(move, quarry(b, p)))));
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
                .then(Commands.literal("beast").then(bear).then(lion()).then(wolf()).then(owl()).then(arena()).then(versus())
                        .then(Commands.literal("clear").executes(c -> {
                            int n = BeastArena.clear(c.getSource().getServer());
                            c.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal("Arena cleared: " + n + " bodies"), true);
                            return n;
                        }))));
    }

    /**
     * What a forced move is aimed at: the nearest body within 32 blocks that is not the player and not
     * a beast the mover would spare (one of its own side), so a capture can watch a move land on a golem
     * from wherever it stands; with nobody there, the player.
     */
    private static net.minecraft.world.entity.LivingEntity quarry(net.minecraft.world.entity.Mob beast, ServerPlayer player) {
        return Bodies.of(player.serverLevel(), net.minecraft.world.entity.LivingEntity.class, beast.getBoundingBox().inflate(REACH),
                        e -> e != beast && e.isAlive() && !(e instanceof net.minecraft.world.entity.player.Player)
                                && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand)
                                && (!(e instanceof FloorBeast) || BeastArena.foes(beast, e)))
                .stream().min(java.util.Comparator.comparingDouble(beast::distanceToSqr))
                .map(e -> (net.minecraft.world.entity.LivingEntity) e).orElse(player);
    }

    // ------------------------------------------------------------------ the wolf

    private static final String[] WOLF_MOVES = {"bite", "spit", "call", "dash", "streak", "zigzag", "overcharge", "lance", "skyfall"};

    /**
     * {@code wolf <move>} makes every Thunderhorn Wolf within 32 blocks do that move at the player now
     * (horns relit first if they were dark); {@code wolf hunt} has each hunt only the player.
     */
    private static LiteralArgumentBuilder<CommandSourceStack> wolf() {
        LiteralArgumentBuilder<CommandSourceStack> wolf = Commands.literal("wolf");
        for (String move : WOLF_MOVES) {
            wolf.then(Commands.literal(move).executes(c -> eachWolf(c.getSource(), (w, p) -> w.force(move, quarry(w, p)))));
        }
        wolf.then(Commands.literal("hunt").executes(c -> eachWolf(c.getSource(), (w, p) -> w.fixQuarry(p))));
        return wolf;
    }

    private static int eachWolf(CommandSourceStack source, java.util.function.BiConsumer<ThunderhornWolfEntity, ServerPlayer> act)
            throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        List<ThunderhornWolfEntity> wolves = Bodies.of(player.serverLevel(), ThunderhornWolfEntity.class, player.getBoundingBox().inflate(REACH));
        wolves.forEach(w -> act.accept(w, player));
        return wolves.size();
    }

    // ------------------------------------------------------------------ the owl

    private static final String[] OWL_MOVES = {"rake", "swoop", "volley", "screech", "wingeyes", "stillness", "snap", "perch", "frostfall", "glare"};

    /**
     * {@code owl <move>} makes every Rimeplume Owl within 32 blocks do that move now, at the nearest
     * other body (or the player); {@code owl hunt} has each hunt only the player; {@code owl chill
     * <0-1>} sets the chill of every body near each owl, so a frozen quarry can be had at once.
     */
    private static LiteralArgumentBuilder<CommandSourceStack> owl() {
        LiteralArgumentBuilder<CommandSourceStack> owl = Commands.literal("owl");
        for (String move : OWL_MOVES) {
            owl.then(Commands.literal(move).executes(c -> eachOwl(c.getSource(), (o, p) -> o.force(move, quarry(o, p)))));
        }
        owl.then(Commands.literal("hunt").executes(c -> eachOwl(c.getSource(), (o, p) -> o.fixQuarry(p))));
        owl.then(Commands.literal("chill").then(Commands.argument("value", DoubleArgumentType.doubleArg(0, 1))
                .executes(c -> {
                    double value = DoubleArgumentType.getDouble(c, "value");
                    return eachOwl(c.getSource(), (o, p) -> Bodies.of(p.serverLevel(), net.minecraft.world.entity.LivingEntity.class,
                            o.getBoundingBox().inflate(REACH), e -> e != o && FloorBeasts.mayHurt(o, e)).forEach(e -> o.setChill(e, value)));
                })));
        return owl;
    }

    private static int eachOwl(CommandSourceStack source, java.util.function.BiConsumer<RimeplumeOwlEntity, ServerPlayer> act)
            throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        List<RimeplumeOwlEntity> owls = Bodies.of(player.serverLevel(), RimeplumeOwlEntity.class, player.getBoundingBox().inflate(REACH));
        owls.forEach(o -> act.accept(o, player));
        return owls.size();
    }

    // ------------------------------------------------------------------ the lion

    private static final String[] LION_MOVES = {"swipe", "spit", "roar", "leap", "sun", "douse", "rush", "lance", "rays"};

    /**
     * {@code lion <move>} makes every Ashmane Lion within 32 blocks do that move at the player now;
     * {@code lion hunt} has each hunt only the player; {@code lion mane <0-12>} sets the mane.
     */
    private static LiteralArgumentBuilder<CommandSourceStack> lion() {
        LiteralArgumentBuilder<CommandSourceStack> lion = Commands.literal("lion");
        for (String move : LION_MOVES) {
            lion.then(Commands.literal(move).executes(c -> eachLion(c.getSource(), (l, p) -> l.force(move, quarry(l, p)))));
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

    private static final String[] KINDS = {"wolf", "bear", "lion", "owl", "golem"};
    private static final String[] AGES = {"yearling", "prime", "grizzled"};

    private static final com.mojang.brigadier.suggestion.SuggestionProvider<CommandSourceStack> KIND_NAMES =
            (c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(KINDS, b);
    private static final com.mojang.brigadier.suggestion.SuggestionProvider<CommandSourceStack> AGE_NAMES =
            (c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(AGES, b);

    /**
     * {@code arena <wolf|bear|lion> <rank> [beasts] [golems] [age]}: that many beasts (Red) and iron
     * golems (Blue) ten blocks ahead of the player, facing each other. It is {@link #versus} with
     * golems on the other side.
     */
    private static LiteralArgumentBuilder<CommandSourceStack> arena() {
        LiteralArgumentBuilder<CommandSourceStack> arena = Commands.literal("arena");
        for (String kind : new String[]{"wolf", "bear", "lion", "owl"}) {
            var rank = Commands.argument("rank", IntegerArgumentType.integer(1, 5))
                    .executes(c -> fight(c.getSource(), new Team(kind, rank(c, "rank"), 1, "prime"), new Team("golem", rank(c, "rank"), 1, "prime")));
            var beasts = Commands.argument("beasts", IntegerArgumentType.integer(1, 8))
                    .executes(c -> fight(c.getSource(), new Team(kind, rank(c, "rank"), IntegerArgumentType.getInteger(c, "beasts"), "prime"),
                            new Team("golem", rank(c, "rank"), 1, "prime")));
            var golems = Commands.argument("golems", IntegerArgumentType.integer(0, 8))
                    .executes(c -> fight(c.getSource(), new Team(kind, rank(c, "rank"), IntegerArgumentType.getInteger(c, "beasts"), "prime"),
                            new Team("golem", rank(c, "rank"), IntegerArgumentType.getInteger(c, "golems"), "prime")));
            for (String age : AGES) {
                golems.then(Commands.literal(age).executes(c -> fight(c.getSource(),
                        new Team(kind, rank(c, "rank"), IntegerArgumentType.getInteger(c, "beasts"), age),
                        new Team("golem", rank(c, "rank"), IntegerArgumentType.getInteger(c, "golems"), "prime"))));
            }
            arena.then(Commands.literal(kind).then(rank.then(beasts.then(golems))));
        }
        return arena;
    }

    /**
     * {@code versus <red> <redRank> <blue> <blueRank> [redCount] [blueCount] [redAge] [blueAge]}: two
     * sides of any kind - wolf, bear, lion or golem (a golem's rank is ignored) - ten blocks ahead of
     * the player, facing each other, each body set on the nearest of the other side. A boss bar a
     * side shows what it has left, and the winner is said in chat ({@link BeastArena}).
     */
    private static LiteralArgumentBuilder<CommandSourceStack> versus() {
        var redAge = Commands.argument("redAge", com.mojang.brigadier.arguments.StringArgumentType.word()).suggests(AGE_NAMES)
                .executes(c -> fight(c.getSource(), team(c, "red", true, true), team(c, "blue", true, false)))
                .then(Commands.argument("blueAge", com.mojang.brigadier.arguments.StringArgumentType.word()).suggests(AGE_NAMES)
                        .executes(c -> fight(c.getSource(), team(c, "red", true, true), team(c, "blue", true, true))));
        var counts = Commands.argument("redCount", IntegerArgumentType.integer(1, 8))
                .executes(c -> fight(c.getSource(), team(c, "red", true, false), team(c, "blue", false, false)))
                .then(Commands.argument("blueCount", IntegerArgumentType.integer(1, 8))
                        .executes(c -> fight(c.getSource(), team(c, "red", true, false), team(c, "blue", true, false)))
                        .then(redAge));
        return Commands.literal("versus").then(Commands.argument("red", com.mojang.brigadier.arguments.StringArgumentType.word()).suggests(KIND_NAMES)
                .then(Commands.argument("redRank", IntegerArgumentType.integer(1, 5))
                        .then(Commands.argument("blue", com.mojang.brigadier.arguments.StringArgumentType.word()).suggests(KIND_NAMES)
                                .then(Commands.argument("blueRank", IntegerArgumentType.integer(1, 5))
                                        .executes(c -> fight(c.getSource(), team(c, "red", false, false), team(c, "blue", false, false)))
                                        .then(counts)))));
    }

    /** One side of a fight: what, how strong, how many, how old. */
    private record Team(String kind, com.efkrdnz.magical.beast.BeastRank rank, int count, String age) {
        String label() {
            if (kind.equals("golem")) {
                return count + " x Iron Golem";
            }
            String beast = switch (kind) {
                case "wolf" -> "Thunderhorn Wolf";
                case "bear" -> "Ironclad Bear";
                case "owl" -> "Rimeplume Owl";
                default -> "Ashmane Lion";
            };
            String older = age.equals("prime") ? "" : word(age) + " ";
            return count + " x " + older + word(rank.name()) + " " + beast;
        }

        private static String word(String s) {
            return Character.toUpperCase(s.charAt(0)) + s.substring(1).toLowerCase(Locale.ROOT).replace('_', ' ');
        }
    }

    private static Team team(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c, String side, boolean counted, boolean aged)
            throws CommandSyntaxException {
        String kind = com.mojang.brigadier.arguments.StringArgumentType.getString(c, side).toLowerCase(Locale.ROOT);
        if (!java.util.Arrays.asList(KINDS).contains(kind)) {
            throw new com.mojang.brigadier.exceptions.SimpleCommandExceptionType(
                    net.minecraft.network.chat.Component.literal("Unknown beast '" + kind + "': wolf, bear, lion, owl or golem")).create();
        }
        int count = counted ? IntegerArgumentType.getInteger(c, side + "Count") : 1;
        String age = aged ? com.mojang.brigadier.arguments.StringArgumentType.getString(c, side + "Age").toLowerCase(Locale.ROOT) : "prime";
        if (!java.util.Arrays.asList(AGES).contains(age)) {
            throw new com.mojang.brigadier.exceptions.SimpleCommandExceptionType(
                    net.minecraft.network.chat.Component.literal("Unknown age '" + age + "': yearling, prime or grizzled")).create();
        }
        return new Team(kind, rank(c, side + "Rank"), count, age);
    }

    private static com.efkrdnz.magical.beast.BeastRank rank(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c, String name) {
        return com.efkrdnz.magical.beast.BeastRank.of(IntegerArgumentType.getInteger(c, name));
    }

    private static net.minecraft.world.entity.Mob create(net.minecraft.server.level.ServerLevel level, Team team) {
        net.minecraft.world.entity.EntitySpawnReason why = net.minecraft.world.entity.EntitySpawnReason.COMMAND;
        com.efkrdnz.magical.beast.BeastAge age = com.efkrdnz.magical.beast.BeastAge.of(team.age());
        net.minecraft.world.entity.Mob mob = switch (team.kind()) {
            case "wolf" -> MagicalEntities.THUNDERHORN_WOLF.get().create(level, why);
            case "lion" -> MagicalEntities.ASHMANE_LION.get().create(level, why);
            case "bear" -> MagicalEntities.IRONCLAD_BEAR.get().create(level, why);
            case "owl" -> MagicalEntities.RIMEPLUME_OWL.get().create(level, why);
            default -> net.minecraft.world.entity.EntityType.IRON_GOLEM.create(level, why);
        };
        if (mob instanceof ThunderhornWolfEntity wolf) {
            wolf.setAge(age, true);
            wolf.setRank(team.rank(), true);
        } else if (mob instanceof IroncladBearEntity ironclad) {
            ironclad.setAge(age, true);
            ironclad.setRank(team.rank(), true);
        } else if (mob instanceof AshmaneLionEntity lion) {
            lion.setAge(age, true);
            lion.setRank(team.rank(), true);
        } else if (mob instanceof RimeplumeOwlEntity owl) {
            owl.setAge(age, true);
            owl.setRank(team.rank(), true);
        } else if (mob instanceof net.minecraft.world.entity.animal.IronGolem golem) {
            // A golem knows only what vanilla calls an enemy; in the arena it fights the other side.
            ((com.efkrdnz.magical.mixin.MobGoalsAccessor) golem).magical$targetSelector().addGoal(0, BeastArena.foeGoal(golem));
        }
        return mob;
    }

    private static int fight(CommandSourceStack source, Team red, Team blue) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        net.minecraft.server.level.ServerLevel level = player.serverLevel();
        float yaw = player.getYRot() * net.minecraft.util.Mth.DEG_TO_RAD;
        net.minecraft.world.phys.Vec3 forward = new net.minecraft.world.phys.Vec3(-net.minecraft.util.Mth.sin(yaw), 0, net.minecraft.util.Mth.cos(yaw));
        net.minecraft.world.phys.Vec3 side = new net.minecraft.world.phys.Vec3(forward.z, 0, -forward.x);
        java.util.List<net.minecraft.world.entity.Mob> reds = new java.util.ArrayList<>();
        java.util.List<net.minecraft.world.entity.Mob> blues = new java.util.ArrayList<>();
        for (int i = 0; i < red.count(); i++) {
            reds.add(create(level, red));
        }
        for (int i = 0; i < blue.count(); i++) {
            blues.add(create(level, blue));
        }
        reds.removeIf(java.util.Objects::isNull);
        blues.removeIf(java.util.Objects::isNull);
        double widest = 0;
        for (net.minecraft.world.entity.Mob mob : reds) widest = Math.max(widest, mob.getBbWidth());
        for (net.minecraft.world.entity.Mob mob : blues) widest = Math.max(widest, mob.getBbWidth());
        // The two rows stand far enough apart that neither starts inside the other's reach.
        double apart = 5.0 + widest;
        net.minecraft.world.phys.Vec3 middle = player.position().add(forward.scale(10 + widest));
        row(level, reds, middle.add(side.scale(apart)), forward, side.reverse(), BeastArena.RED);
        row(level, blues, middle.add(side.scale(-apart)), forward, side, BeastArena.BLUE);
        reds.forEach(b -> b.setTarget(nearest(b, blues)));
        blues.forEach(g -> g.setTarget(nearest(g, reds)));
        BeastArena.begin(level, red.label(), reds, blue.label(), blues);
        if (level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
            source.sendFailure(net.minecraft.network.chat.Component.literal(
                    "The difficulty is peaceful, which removes monsters: /difficulty easy first."));
        }
        source.sendSuccess(() -> net.minecraft.network.chat.Component.literal("Arena: Red " + red.label() + " against Blue " + blue.label()), true);
        return reds.size() + blues.size();
    }

    /** A side stood in a row along {@code along}, centred on {@code centre}, all facing {@code facing}. */
    private static void row(net.minecraft.server.level.ServerLevel level, java.util.List<net.minecraft.world.entity.Mob> mobs,
                            net.minecraft.world.phys.Vec3 centre, net.minecraft.world.phys.Vec3 along,
                            net.minecraft.world.phys.Vec3 facing, String team) {
        double spread = 0;
        for (net.minecraft.world.entity.Mob mob : mobs) spread = Math.max(spread, mob.getBbWidth() + 1.2);
        for (int i = 0; i < mobs.size(); i++) {
            net.minecraft.world.entity.Mob mob = mobs.get(i);
            place(level, mob, centre.add(along.scale((i - (mobs.size() - 1) * 0.5) * spread)), facing);
            BeastArena.join(level, mob, team);
        }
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
