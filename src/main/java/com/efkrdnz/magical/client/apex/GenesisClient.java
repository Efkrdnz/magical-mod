package com.efkrdnz.magical.client.apex;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.renderer.primordial.PrimordialCasts;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.PrimordialRules;
import com.efkrdnz.magical.magic.primordial.shape.GenesisShape;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Carries this client's own player up a rising Genesis mountain. The rock is laid a block at
 * a time, which a player standing on it would feel as a stair climbed every few ticks; the server cannot
 * hand a player a velocity anyway, so the player is put on the smooth surface {@link GenesisShape#surface}
 * describes, before their own physics run, and moved up with it by exactly what it rises this tick. The
 * blocks are laid the tick that surface passes them, so they arrive under the player's feet and never
 * inside them.
 *
 * <p>The surface is measured from the ground as it stood before the law, which this client copies out
 * of its own world during the omen ({@link GenesisShape#ground}, the same reading the server takes); a
 * client that first sees a cast after its omen does not carry anyone, and the blocks lift them as
 * blocks. The caster is carried too. The server keeps the flight check and the fall forgiven.
 */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class GenesisClient {
    /** Carried a few ticks past the end of the rise, while the last blocks arrive. */
    private static final int CARRY_PAST = 8;
    private static final Int2ObjectOpenHashMap<Ground> GROUNDS = new Int2ObjectOpenHashMap<>();
    private static final IntOpenHashSet ON = new IntOpenHashSet();

    private GenesisClient() {}

    /** The ground under one cast as it stood before the land rose, and how high each column will stand. */
    private static final class Ground {
        final int ox;
        final int oz;
        final int reach;
        final int size;
        final int[] bases;
        final int[] targets;

        Ground(ClientLevel level, PrimordialEntity cast, GenesisShape shape) {
            BlockPos at = cast.blockPosition();
            ox = at.getX();
            oz = at.getZ();
            int oy = at.getY();
            reach = (int) Math.ceil(shape.extent());
            size = reach * 2 + 1;
            bases = new int[size * size];
            targets = new int[size * size];
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    int i = (dx + reach) * size + dz + reach;
                    int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, ox + dx, oz + dz);
                    bases[i] = GenesisShape.ground(level, ox + dx, oz + dz, surface, level.getMinY());
                    targets[i] = shape.target(bases[i], oy, dx, dz);
                }
            }
        }

        int index(int x, int z) {
            int dx = x - ox;
            int dz = z - oz;
            return Math.abs(dx) > reach || Math.abs(dz) > reach ? -1 : (dx + reach) * size + dz + reach;
        }
    }

    @SubscribeEvent
    public static void beforePlayerPhysics(PlayerTickEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || event.getEntity() != player || minecraft.level == null) {
            return;
        }
        if (!PrimordialCasts.any()) {
            GROUNDS.clear();
            ON.clear();
            return;
        }
        IntOpenHashSet live = new IntOpenHashSet();
        for (PrimordialEntity cast : PrimordialCasts.live()) {
            // Only the mountain carries: the Spire sweeps its field flat and runs bodies through instead.
            if (cast.kind() != PrimordialRules.Kind.GENESIS || cast.movingGround() != null || "wildwood".equals(cast.perk())
                    || "spire".equals(cast.perk())) {
                continue;
            }
            live.add(cast.getId());
            Ground ground = GROUNDS.get(cast.getId());
            if (ground == null && cast.age() <= 0) {
                ground = new Ground(minecraft.level, cast, cast.genesis());
                GROUNDS.put(cast.getId(), ground);
            }
            if (ground != null && !player.isSpectator() && !player.getAbilities().flying) {
                ride(cast, ground, player);
            }
        }
        GROUNDS.keySet().retainAll(live);
        ON.retainAll(live);
    }

    private static void ride(PrimordialEntity cast, Ground ground, LocalPlayer player) {
        GenesisShape shape = cast.genesis();
        int t = cast.age();
        int i = ground.index(player.getBlockX(), player.getBlockZ());
        int id = cast.getId();
        if (t < 0 || t > shape.rise() + CARRY_PAST || i < 0 || ground.targets[i] <= ground.bases[i]) {
            ON.remove(id);
            return;
        }
        double top = shape.surface(ground.bases[i], ground.targets[i], t);
        double y = player.getY();
        boolean was = ON.contains(id);
        if (y > top + 0.3D || y < top - (was ? 3.0D : 1.5D)) {
            if (y < top - 3.0D) {
                ON.remove(id);
            }
            return;
        }
        ON.add(id);
        double rise = shape.surface(ground.bases[i], ground.targets[i], t + 1) - top;
        Vec3 v = player.getDeltaMovement();
        player.setPos(player.getX(), top, player.getZ());
        player.setDeltaMovement(v.x, Math.max(0.0D, rise), v.z);
        player.setOnGround(true);
        player.fallDistance = 0.0F;
    }

    /** Whether this client's player is being carried up the land of the cast with this id. */
    public static boolean riding(int castId) {
        return ON.contains(castId);
    }
}
