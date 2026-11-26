package com.efkrdnz.magical.tower.site;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.tower.site.TowerShape.Zone;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The overworld tower keeps its own floor clear. Nothing the world spawns appears on it - no natural
 * spawn, spawner, patrol or reinforcement - though a command, a spawn egg, a bucket or a birth still
 * puts a creature where it is asked for. And a creature does not wander in: the pathfinder refuses it
 * every cell inside the tower or its doorway ({@code mixin/TowerPathMixin} asks {@link #barsPath})
 * unless it is chasing a player, so a zombie on a player's heels follows them through the door and a
 * cow grazing by never does. One already inside with nobody to chase - the chase lost, a bat that
 * flew in, a mob knocked through - walks out, and if it is still in after {@link #LINGER_SWEEPS} it
 * is set down before the door.
 *
 * <p>Pets that follow their owner, leashed creatures, mounts with a rider and creatures with no AI
 * (set pieces, a capture's stand-ins) are let be.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class TowerMobs {
    /** The reasons a creature appears that are the world's doing rather than somebody's. */
    static final Set<EntitySpawnReason> REFUSED = EnumSet.of(
            EntitySpawnReason.NATURAL, EntitySpawnReason.CHUNK_GENERATION, EntitySpawnReason.SPAWNER,
            EntitySpawnReason.TRIAL_SPAWNER, EntitySpawnReason.STRUCTURE, EntitySpawnReason.PATROL,
            EntitySpawnReason.REINFORCEMENT, EntitySpawnReason.EVENT, EntitySpawnReason.JOCKEY,
            EntitySpawnReason.MOB_SUMMONED);
    /** How often the tower is looked over for a creature that should not be in it. */
    static final int SWEEP_TICKS = 20;
    /** Sweeps a creature with nobody to chase may spend inside walking out before it is set down outside. */
    static final int LINGER_SWEEPS = 15;

    private static final Map<Mob, Integer> LINGERING = new WeakHashMap<>();

    private TowerMobs() {}

    /** The world spawns nothing on the tower: inside, in the doorway or on its walls. */
    @SubscribeEvent
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        if (!REFUSED.contains(event.getSpawnType())) {
            return;
        }
        Level level = event.getLevel().getLevel();
        if (TowerGuard.zoneAt(level, event.getX(), event.getY(), event.getZ()) != Zone.OUTSIDE) {
            event.setSpawnCancelled(true);
        }
    }

    /**
     * Whether a creature's pathfinder must treat a cell as blocked: the cell is inside the tower or its
     * doorway, the creature is not already in there, and it has no reason to go in.
     */
    public static boolean barsPath(Mob mob, int x, int y, int z) {
        Level level = mob.level();
        if (level.isClientSide() || !isIn(TowerGuard.zoneAt(level, x + 0.5D, y, z + 0.5D))) {
            return false;
        }
        return !isIn(TowerGuard.zoneOf(mob)) && !mayEnter(mob);
    }

    /** Inside or in the doorway: the walls and the steps round the base are walked by everything. */
    private static boolean isIn(Zone zone) {
        return zone == Zone.INSIDE || zone == Zone.GATE;
    }

    /** A creature goes in only on a player's heels, or with one: a pet, a leashed creature, a mount. */
    static boolean mayEnter(Mob mob) {
        if (mob.getTarget() instanceof Player player && player.isAlive()) {
            return true;
        }
        if (mob instanceof OwnableEntity pet && pet.getOwnerUUID() != null) {
            return true;
        }
        return mob.isLeashed() || mob.isNoAi() || mob.getControllingPassenger() instanceof Player;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel level = event.getServer().overworld();
        TowerGuard.Region at = TowerGuard.region();
        if (at == null || TowerGuard.suspended() || level.getGameTime() % SWEEP_TICKS != 0L) {
            return;
        }
        AABB box = AABB.of(at.box());
        for (Entity body : Bodies.around(level, null, box, e -> e instanceof Mob)) {
            Mob mob = (Mob) body;
            if (!isIn(TowerGuard.zoneOf(mob)) || mayEnter(mob)) {
                LINGERING.remove(mob);
                continue;
            }
            int sweeps = LINGERING.merge(mob, 1, Integer::sum);
            if (sweeps >= LINGER_SWEEPS) {
                LINGERING.remove(mob);
                setDownOutside(level, mob, at.door());
            } else {
                BlockPos door = at.door();
                mob.getNavigation().moveTo(door.getX() + 0.5D, door.getY(), door.getZ() + 0.5D, 1.0D);
            }
        }
    }

    /** Puts a creature that would not leave on the ground before the door. */
    private static void setDownOutside(ServerLevel level, Mob mob, BlockPos door) {
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, door.getX(), door.getZ());
        mob.getNavigation().stop();
        mob.stopRiding();
        mob.teleportTo(door.getX() + 0.5D, ground, door.getZ() + 0.5D);
        mob.resetFallDistance();
    }
}
