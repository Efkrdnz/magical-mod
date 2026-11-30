package com.efkrdnz.magical.magic.apex;

import com.efkrdnz.magical.MagicalConfig;
import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.SpacePocketService;
import com.efkrdnz.magical.magic.mind.DreamService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Admission, live cast ownership and the server-wide terrain bucket. */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class ApexService {
    private static final Map<MinecraftServer, State> STATES = new WeakHashMap<>();
    private static final Map<UUID, ApexTerrainMode> OVERRIDES = new HashMap<>();

    private ApexService() {}

    private static State state(MinecraftServer server) {
        return STATES.computeIfAbsent(server, ignored -> new State());
    }

    public static boolean admit(LivingEntity caster, MagicSkillDefinition skill) {
        // isDream, not the dimension alone: it is the same test in the game, and it also knows a game
        // test's plots, which stand in the test level because the test server drops the dream dimension
        if (DreamService.isDream(caster)
                || caster.level().dimension().equals(SpacePocketService.POCKET_DIMENSION)
                // A landscape-scale cast in a room an eighth of the world's size would take the room.
                || com.efkrdnz.magical.boss.lacuna.LacunaGlobeEntity.holding(caster) != null) {
            tell(caster, "message.magical.apex.not_here");
            return false;
        }
        State state = state(caster.getServer());
        if (state.byCaster.containsKey(caster.getUUID())) {
            tell(caster, "message.magical.apex.one_at_a_time");
            return false;
        }
        long inDimension = state.casts.values().stream()
                .filter(cast -> cast.caster().level().dimension().equals(caster.level().dimension())).count();
        if (inDimension >= MagicalConfig.APEX_CASTS_PER_DIMENSION.get()) {
            tell(caster, "message.magical.apex.dimension_full");
            return false;
        }
        return true;
    }

    private static void tell(LivingEntity caster, String key) {
        if (caster instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable(key), true);
        }
    }

    /**
     * Builds a cast's lookup tables (a ring order, a crater's cells) on a worker as the cast begins.
     * Each is cached once made, but made on the server thread it cost the first tick of the terrain
     * work some thirty milliseconds. Every catastrophe opens with tens of ticks that touch no ground
     * (a Verdict, a Lensing, a Dawn), which is a worker's time to have it ready; a tick that asks
     * first simply builds it as before.
     */
    public static void prepare(Runnable tables) {
        Util.backgroundExecutor().execute(tables);
    }

    public static ApexCast begin(Entity controller, LivingEntity caster, MagicSkillDefinition skill,
            CatastropheTimeline timeline, int terrainCap) {
        if (!admit(caster, skill)) {
            return null;
        }
        ServerLevel level = (ServerLevel) caster.level();
        ApexTerrainMode mode = terrainModeFor(caster);
        ApexCast cast = new ApexCast(controller.getUUID(), caster, skill, timeline,
                new ApexTerrain(level, caster, mode, terrainCap));
        State state = state(level.getServer());
        state.casts.put(controller.getUUID(), cast);
        state.byCaster.put(caster.getUUID(), controller.getUUID());
        return cast;
    }

    /**
     * A creature's cast: the configured mode, COSMETIC in the listed dimensions, and COSMETIC when
     * {@code mobGriefing} is off, as a golem's own blasts ask it.
     */
    public static ApexTerrainMode terrainModeFor(LivingEntity caster) {
        if (caster instanceof ServerPlayer player) {
            return terrainModeFor(player);
        }
        boolean griefs = ((ServerLevel) caster.level()).getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING);
        return ApexTerrainRules.resolve(OVERRIDES.getOrDefault(caster.getUUID(), MagicalConfig.APEX_TERRAIN.get()), caster.level().dimension(),
                MagicalConfig.APEX_COSMETIC_DIMENSIONS.get(), griefs);
    }

    /**
     * The terrain mode a cast by this player would run in, resolved once: their override or the
     * configured mode, forced COSMETIC in the listed dimensions and for a player who may not build.
     * A Tier 4 edit that is not a catastrophe (Uproot, Bulwark) opens its own session with it.
     */
    public static ApexTerrainMode terrainModeFor(ServerPlayer player) {
        return ApexTerrainRules.resolve(
                OVERRIDES.getOrDefault(player.getUUID(), MagicalConfig.APEX_TERRAIN.get()),
                player.level().dimension(), MagicalConfig.APEX_COSMETIC_DIMENSIONS.get(), player.mayBuild());
    }

    /** The controller of this caster's live catastrophe, or null. */
    public static Entity controllerOf(Entity caster) {
        if (!(caster.level() instanceof ServerLevel level)) return null;
        UUID controller = state(level.getServer()).byCaster.get(caster.getUUID());
        return controller == null ? null : level.getEntity(controller);
    }

    public static ApexCast cast(Entity controller) {
        if (!(controller.level() instanceof ServerLevel level)) return null;
        return state(level.getServer()).casts.get(controller.getUUID());
    }

    public static void stop(Entity controller, int scarTicks, Predicate<BlockState> stillOurs) {
        if (!(controller.level() instanceof ServerLevel level)) return;
        State state = state(level.getServer());
        ApexCast cast = state.casts.remove(controller.getUUID());
        if (cast != null) {
            state.byCaster.remove(cast.caster().getUUID());
            cast.terrain().finish(scarTicks, stillOurs);
        }
    }

    public static boolean takeBlockTokens(MinecraftServer server, long tick, int count) {
        State state = state(server);
        int configured = MagicalConfig.APEX_BLOCKS_PER_TICK.get();
        if (state.bucket == null || state.bucket.capacity() != configured) {
            state.bucket = new ApexBudget(configured);
        }
        state.bucket.refill(tick);
        return state.bucket.take(count);
    }

    /** How many server-wide block tokens are left this tick, without taking any. */
    public static int blockTokensLeft(MinecraftServer server, long tick) {
        State state = state(server);
        int configured = MagicalConfig.APEX_BLOCKS_PER_TICK.get();
        if (state.bucket == null || state.bucket.capacity() != configured) {
            state.bucket = new ApexBudget(configured);
        }
        state.bucket.refill(tick);
        return state.bucket.available();
    }

    static void resetBlockBudgetForTests(MinecraftServer server) {
        state(server).bucket = new ApexBudget(MagicalConfig.APEX_BLOCKS_PER_TICK.get());
    }

    /** How many catastrophes are live on the server. */
    public static int liveCount(MinecraftServer server) {
        return state(server).casts.size();
    }

    /** Counts terrain a cast had planned and dropped unwritten when its time ran out. */
    public static void noteDropped(MinecraftServer server, int edits) {
        state(server).dropped += Math.max(0, edits);
    }

    public static void terrainOverride(ServerPlayer player, ApexTerrainMode mode) {
        OVERRIDES.put(player.getUUID(), mode);
    }

    /** The same override for any caster, by id: a test runs a creature's catastrophe COSMETIC with it. */
    public static void terrainOverride(UUID caster, ApexTerrainMode mode) {
        OVERRIDES.put(caster, mode);
    }

    public static String show(MinecraftServer server) {
        State state = state(server);
        int matter = 0;
        for (ServerLevel level : server.getAllLevels()) matter += ApexMatter.get(level).size();
        return state.casts.size() + " live; " + (state.bucket == null ? 0 : state.bucket.available())
                + " block tokens; " + matter + " matter cells; " + state.dropped + " planned edits dropped";
    }

    public static int clear(MinecraftServer server) {
        List<ApexCast> casts = new ArrayList<>(state(server).casts.values());
        for (ApexCast cast : casts) {
            Entity controller = cast.level().getEntity(cast.controller());
            if (controller != null) controller.discard();
            else {
                state(server).casts.remove(cast.controller());
                state(server).byCaster.remove(cast.caster().getUUID());
                cast.terrain().finish(0, null);
            }
        }
        return casts.size();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        State state = state(event.getServer());
        for (ApexCast cast : List.copyOf(state.casts.values())) {
            Entity controller = cast.level().getEntity(cast.controller());
            if (controller == null || controller.isRemoved()) {
                state.casts.remove(cast.controller());
                state.byCaster.remove(cast.caster().getUUID());
                cast.terrain().finish(0, null);
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        State state = STATES.remove(event.getServer());
        if (state != null) {
            for (ApexCast cast : state.casts.values()) cast.terrain().finish(0, null);
        }
        OVERRIDES.clear();
    }

    private static final class State {
        private final Map<UUID, ApexCast> casts = new HashMap<>();
        private final Map<UUID, UUID> byCaster = new HashMap<>();
        private ApexBudget bucket;
        private long dropped;
    }
}
