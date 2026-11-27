package com.efkrdnz.magical.entity.beast;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Team;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * The beast arena: two sides, Red and Blue, that fight each other whatever they are. A side is a
 * scoreboard team ({@link #RED}, {@link #BLUE}), so a beast never hurts its own side (vanilla's
 * {@code isAlliedTo}, which {@code SkillTargets.isHostile} and every targeting goal already ask), and
 * {@link #foes} is the one exception to the rule that no beast's spell touches another beast
 * ({@link FloorBeasts#mayHurt}). Each beast adds {@link #foeGoal} to its targeting, so it picks the
 * nearest foe and, when that one dies, the next.
 *
 * <p>A {@link Match} is the fight {@code /magical-debug beast versus} (or {@code arena}) started: a
 * boss bar a side, the side's total health over its total maximum, and when a side has nobody left
 * standing the winner is said in chat with the time it took and what each survivor has left. The
 * survivors stay on their team until {@code /magical-debug beast clear}.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class BeastArena {
    public static final String PREFIX = "magical_arena_";
    public static final String RED = PREFIX + "red";
    public static final String BLUE = PREFIX + "blue";
    /** Players this close to either side see the bars. */
    private static final double AUDIENCE = 96.0;

    private static final List<Match> MATCHES = new ArrayList<>();

    private BeastArena() {
    }

    /** The arena side an entity fights for, or null. */
    public static String sideOf(Entity entity) {
        if (entity == null) {
            return null;
        }
        Team team = entity.getTeam();
        return team != null && team.getName().startsWith(PREFIX) ? team.getName() : null;
    }

    /** Two bodies on opposite sides of the arena. */
    public static boolean foes(Entity a, Entity b) {
        String sa = sideOf(a);
        String sb = sideOf(b);
        return sa != null && sb != null && !sa.equals(sb);
    }

    /** The target goal that sets an arena beast on the nearest body of the other side. */
    public static NearestAttackableTargetGoal<LivingEntity> foeGoal(Mob mob) {
        return new NearestAttackableTargetGoal<>(mob, LivingEntity.class, 5, false, false,
                (target, level) -> target.isAlive() && foes(mob, target));
    }

    /** Puts a body on a side, making the team if it is not there yet. */
    public static void join(ServerLevel level, Entity entity, String side) {
        Scoreboard board = level.getScoreboard();
        PlayerTeam team = board.getPlayerTeam(side);
        if (team == null) {
            team = board.addPlayerTeam(side);
            boolean red = RED.equals(side);
            team.setColor(red ? ChatFormatting.RED : ChatFormatting.BLUE);
            team.setDisplayName(Component.literal(red ? "Red" : "Blue"));
            team.setAllowFriendlyFire(false);
            team.setCollisionRule(Team.CollisionRule.PUSH_OTHER_TEAMS);
        }
        board.addPlayerToTeam(entity.getScoreboardName(), team);
    }

    /** Starts the tally and the bars for a fight between these two sides. */
    public static void begin(ServerLevel level, String redLabel, List<? extends Mob> red, String blueLabel, List<? extends Mob> blue) {
        Match match = new Match(level, redLabel, red, blueLabel, blue);
        MATCHES.add(match);
        match.update(level.getServer());
    }

    /** Ends every match and takes every arena body away: for {@code beast clear}. */
    public static int clear(MinecraftServer server) {
        int removed = 0;
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (sideOf(entity) != null && !(entity instanceof ServerPlayer)) {
                    entity.discard();
                    removed++;
                }
            }
        }
        MATCHES.forEach(Match::close);
        MATCHES.clear();
        Scoreboard board = server.getScoreboard();
        for (String side : new String[]{RED, BLUE}) {
            PlayerTeam team = board.getPlayerTeam(side);
            if (team != null) {
                board.removePlayerTeam(team);
            }
        }
        return removed;
    }

    public static boolean running() {
        return !MATCHES.isEmpty();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (MATCHES.isEmpty() || event.getServer().getTickCount() % 10 != 0) {
            return;
        }
        for (Iterator<Match> it = MATCHES.iterator(); it.hasNext(); ) {
            Match match = it.next();
            if (match.update(event.getServer())) {
                match.close();
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        MATCHES.forEach(Match::close);
        MATCHES.clear();
    }

    /** A body's line in the verdict: its name and what it has left. */
    private static String survivor(LivingEntity body) {
        return body.getDisplayName().getString() + " " + Math.round(body.getHealth()) + "/" + Math.round(body.getMaxHealth());
    }

    private static final class Match {
        private final net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension;
        private final Side red;
        private final Side blue;
        private final long started;
        private int ending = -1;

        Match(ServerLevel level, String redLabel, List<? extends Mob> red, String blueLabel, List<? extends Mob> blue) {
            this.dimension = level.dimension();
            this.red = new Side("Red", redLabel, red, BossEvent.BossBarColor.RED);
            this.blue = new Side("Blue", blueLabel, blue, BossEvent.BossBarColor.BLUE);
            this.started = level.getGameTime();
        }

        /** True when the match is over and its bars can go. */
        boolean update(MinecraftServer server) {
            ServerLevel level = server.getLevel(dimension);
            if (level == null) {
                return true;
            }
            List<LivingEntity> redAlive = red.alive(level);
            List<LivingEntity> blueAlive = blue.alive(level);
            red.show(level, redAlive);
            blue.show(level, blueAlive);
            if (ending >= 0) {
                return --ending <= 0;
            }
            if (redAlive.isEmpty() || blueAlive.isEmpty()) {
                long seconds = (level.getGameTime() - started) / 20;
                Component verdict;
                if (redAlive.isEmpty() && blueAlive.isEmpty()) {
                    verdict = Component.literal("Arena: a draw after " + seconds + "s - nobody is left standing.")
                            .withStyle(ChatFormatting.GRAY);
                } else {
                    Side winner = redAlive.isEmpty() ? blue : red;
                    List<LivingEntity> left = redAlive.isEmpty() ? blueAlive : redAlive;
                    StringBuilder rest = new StringBuilder();
                    for (LivingEntity body : left) {
                        rest.append(rest.isEmpty() ? "" : ", ").append(survivor(body));
                    }
                    verdict = Component.literal("Arena: ").withStyle(ChatFormatting.GOLD)
                            .append(Component.literal(winner.name + " (" + winner.label + ")")
                                    .withStyle(winner.color == BossEvent.BossBarColor.RED ? ChatFormatting.RED : ChatFormatting.BLUE))
                            .append(Component.literal(" wins in " + seconds + "s. Standing: " + rest).withStyle(ChatFormatting.WHITE));
                }
                for (ServerPlayer player : level.players()) {
                    if (red.near(player) || blue.near(player)) {
                        player.sendSystemMessage(verdict);
                    }
                }
                ending = 6;
            }
            return false;
        }

        void close() {
            red.bar.removeAllPlayers();
            blue.bar.removeAllPlayers();
        }
    }

    private static final class Side {
        final String name;
        final String label;
        final List<UUID> members = new ArrayList<>();
        final ServerBossEvent bar;
        final BossEvent.BossBarColor color;
        Vec3 centre = Vec3.ZERO;

        Side(String name, String label, List<? extends Mob> mobs, BossEvent.BossBarColor color) {
            this.name = name;
            this.label = label;
            this.color = color;
            mobs.forEach(m -> members.add(m.getUUID()));
            this.bar = new ServerBossEvent(Component.literal(name + ": " + label), color, BossEvent.BossBarOverlay.NOTCHED_10);
        }

        List<LivingEntity> alive(ServerLevel level) {
            List<LivingEntity> out = new ArrayList<>();
            for (UUID id : members) {
                if (level.getEntity(id) instanceof LivingEntity body && body.isAlive() && !body.isRemoved()) {
                    out.add(body);
                }
            }
            return out;
        }

        void show(ServerLevel level, List<LivingEntity> alive) {
            float health = 0;
            float max = 0;
            Vec3 sum = Vec3.ZERO;
            for (LivingEntity body : alive) {
                health += body.getHealth();
                sum = sum.add(body.position());
            }
            for (UUID id : members) {
                if (level.getEntity(id) instanceof LivingEntity body) {
                    max += body.getMaxHealth();
                }
            }
            if (!alive.isEmpty()) {
                centre = sum.scale(1.0 / alive.size());
            }
            // A body gone entirely still counts against the side: its maximum is the first one seen.
            maxSeen = Math.max(maxSeen, max);
            bar.setProgress(maxSeen <= 0 ? 0.0F : Math.max(0.0F, Math.min(1.0F, health / maxSeen)));
            bar.setName(Component.literal(name + ": " + label + " - " + alive.size() + "/" + members.size() + " standing"));
            for (ServerPlayer player : level.players()) {
                if (near(player)) {
                    bar.addPlayer(player);
                } else {
                    bar.removePlayer(player);
                }
            }
        }

        private float maxSeen;

        boolean near(ServerPlayer player) {
            return player.position().distanceToSqr(centre) <= AUDIENCE * AUDIENCE;
        }
    }
}
