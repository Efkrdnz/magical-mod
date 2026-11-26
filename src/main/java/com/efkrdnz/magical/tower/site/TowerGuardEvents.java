package com.efkrdnz.magical.tower.site;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.SoulAuthorityService;
import com.efkrdnz.magical.magic.SpaceAuthorityService;
import com.efkrdnz.magical.magic.cast.HoldService;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.sound.SongService;
import com.efkrdnz.magical.magic.sword.SwordService;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.tower.site.TowerShape.Zone;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDestroyBlockEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.PistonEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The overworld tower's rules as events. The block write itself is refused in
 * {@code mixin/TowerLevelMixin}; these turn the refusal into something a player understands and stop
 * the paths that pay out before they write: a pickaxe makes no progress, an explosion leaves the
 * tower out of what it breaks, a piston will not push into it or out of it.
 *
 * <p>The door rule: a player inside the tower must have come through its doorway. The doorway lets
 * them in; walking out past the walls lets them go; arriving inside any other way - through a window,
 * over the rim, by a pearl or a spell - puts them back out at the door. Spectators go where they like.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class TowerGuardEvents {
    /** Further than this in one tick is a teleport, not a stride through the door. */
    private static final double MAX_STRIDE = 12.0D;

    private static final Map<UUID, Entry> ENTRIES = new ConcurrentHashMap<>();

    /** A player's standing with the door: whether they came in by it, and where they were last tick. */
    private static final class Entry {
        boolean admitted;
        @Nullable
        Vec3 last;
    }

    private TowerGuardEvents() {}

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        TowerGuard.load(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        TowerGuard.clear();
        ENTRIES.clear();
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        event.getPosition().ifPresent(pos -> {
            if (TowerGuard.protects(event.getEntity().level(), pos)) {
                event.setCanceled(true);
            }
        });
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof Level level && TowerGuard.protects(level, event.getPos())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof Level level && TowerGuard.protects(level, event.getPos())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        Level level = event.getLevel();
        event.getAffectedBlocks().removeIf(pos -> TowerGuard.protects(level, pos));
    }

    @SubscribeEvent
    public static void onPiston(PistonEvent.Pre event) {
        if (!(event.getLevel() instanceof Level level)) {
            return;
        }
        if (TowerGuard.protects(level, event.getPos()) || TowerGuard.protects(level, event.getFaceOffsetPos())) {
            event.setCanceled(true);
            return;
        }
        PistonStructureResolver moved = event.getStructureHelper();
        if (moved == null || !moved.resolve()) {
            return;
        }
        for (BlockPos pos : moved.getToPush()) {
            if (TowerGuard.protects(level, pos) || TowerGuard.protects(level, pos.relative(moved.getPushDirection()))) {
                event.setCanceled(true);
                return;
            }
        }
        for (BlockPos pos : moved.getToDestroy()) {
            if (TowerGuard.protects(level, pos)) {
                event.setCanceled(true);
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onMobDestroy(LivingDestroyBlockEvent event) {
        if (TowerGuard.protects(event.getEntity().level(), event.getPos())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        Entry entry = ENTRIES.computeIfAbsent(event.getEntity().getUUID(), id -> new Entry());
        // They were inside when they left, and nobody is ever left inside who did not come in by the door.
        entry.admitted = TowerGuard.zoneOf(event.getEntity()) != Zone.OUTSIDE;
        entry.last = null;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ENTRIES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        forgetWhereTheyWere(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        forgetWhereTheyWere(event.getEntity().getUUID());
    }

    private static void forgetWhereTheyWere(UUID id) {
        Entry entry = ENTRIES.get(id);
        if (entry != null) {
            entry.last = null;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Entry entry = ENTRIES.computeIfAbsent(player.getUUID(), id -> new Entry());
        Vec3 now = player.position();
        Vec3 last = entry.last;
        entry.last = now;
        TowerGuard.Region at = TowerGuard.region();
        if (at == null || player.isSpectator()) {
            entry.admitted = false;
            hush(player, false);
            return;
        }
        Zone zone = TowerGuard.zoneOf(player);
        hush(player, zone != Zone.OUTSIDE);
        switch (zone) {
            case OUTSIDE -> entry.admitted = false;
            case GATE -> entry.admitted = true;
            case WALL -> { }
            case INSIDE -> {
                if (!entry.admitted && cameThroughTheDoor(at, last, now)) {
                    entry.admitted = true;
                }
                if (!entry.admitted) {
                    turnOut(player, at);
                    entry.last = player.position();
                }
            }
        }
    }

    /**
     * Passives go quiet while a player stands on the tower ({@code PlayerMagicState.isPassiveEnabled},
     * which also takes back Mana Flight), and on the tick they step onto it whatever they carried in is
     * ended: every held skill lets go, the swords are sheathed, the Song stops, their domains close, a
     * Black Flames imbue goes out and a soul bond breaks. The flag rides the sync both ways, so the
     * client ends Daydream on the way in and lets it begin again on the way out.
     */
    private static void hush(ServerPlayer player, boolean hushed) {
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        if (state.hushed() == hushed) {
            return;
        }
        state.setHushed(hushed);
        if (!hushed) {
            state.sync(player);
            return;
        }
        HoldService.clear(player);
        boolean ended = SwordService.sheathe(player, state);
        if (SongService.playing(player)) {
            SongService.stop(player, null);
            ended = true;
        }
        ended |= SpaceAuthorityService.closeAllDomains(player, state, false) > 0;
        if (state.blackFlamesImbueTicks() > 0) {
            state.clearBlackFlamesImbue();
            ended = true;
        }
        if (state.hasSoulBond()) {
            SoulAuthorityService.breakBond(player);
            ended = true;
        }
        state.sync(player);
        player.displayClientMessage(Component.translatable(ended ? "message.magical.tower.hushed_ended" : "message.magical.tower.hushed"), true);
    }

    private static boolean cameThroughTheDoor(TowerGuard.Region at, @Nullable Vec3 last, Vec3 now) {
        if (last == null || last.distanceTo(now) > MAX_STRIDE) {
            return false;
        }
        BlockPos o = at.origin();
        return at.shape().crossesGate(last.x - o.getX(), last.y - o.getY(), last.z - o.getZ(),
                now.x - o.getX(), now.y - o.getY(), now.z - o.getZ());
    }

    /** Puts a player who got in some other way back out on the ground before the door, facing it. */
    private static void turnOut(ServerPlayer player, TowerGuard.Region at) {
        ServerLevel level = player.serverLevel();
        BlockPos door = at.door();
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, door.getX(), door.getZ());
        double centreX = at.box().minX() + at.box().getXSpan() / 2.0D;
        double centreZ = at.box().minZ() + at.box().getZSpan() / 2.0D;
        float yaw = (float) (Mth.atan2(centreZ - (door.getZ() + 0.5D), centreX - (door.getX() + 0.5D)) * Mth.RAD_TO_DEG) - 90.0F;
        player.stopRiding();
        player.teleportTo(level, door.getX() + 0.5D, ground, door.getZ() + 0.5D, Set.of(), yaw, 0.0F, true);
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        player.displayClientMessage(Component.translatable("message.magical.tower.door_only"), true);
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("magical-debug")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("tower")
                        .then(Commands.literal("guard")
                                .executes(context -> {
                                    TowerGuard.Region at = TowerGuard.region();
                                    String state = at == null ? "No tower stands in this world."
                                            : "Tower " + at.box() + (TowerGuard.suspended() ? ": guard OFF" : ": guarded");
                                    context.getSource().sendSuccess(() -> Component.literal(state), false);
                                    return at == null ? 0 : 1;
                                })
                                .then(Commands.literal("on").executes(context -> setGuard(context.getSource(), false)))
                                .then(Commands.literal("off").executes(context -> setGuard(context.getSource(), true))))
                        .then(Commands.literal("mobs").executes(context -> reportMobs(context.getSource())))));
    }

    /** Every creature within 32 blocks: where it stands, what it chases, and whether the tower lets it in. */
    private static int reportMobs(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        AABB around = AABB.ofSize(source.getPosition(), 64.0D, 64.0D, 64.0D);
        int count = 0;
        for (Entity body : Bodies.around(level, null, around, e -> e instanceof Mob)) {
            Mob mob = (Mob) body;
            String line = String.format("%s %s at %.1f %.1f %.1f, target %s, may enter %s", mob.getType().toShortString(),
                    TowerGuard.zoneOf(mob), mob.getX(), mob.getY(), mob.getZ(),
                    mob.getTarget() == null ? "none" : mob.getTarget().getType().toShortString(), TowerMobs.mayEnter(mob));
            source.sendSuccess(() -> Component.literal(line), false);
            count++;
        }
        return count;
    }

    private static int setGuard(CommandSourceStack source, boolean off) {
        TowerGuard.suspend(off);
        source.sendSuccess(() -> Component.literal(off
                ? "Tower guard OFF until /magical-debug tower guard on or the server stops."
                : "Tower guard on."), true);
        return 1;
    }
}
