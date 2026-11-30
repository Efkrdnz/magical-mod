package com.efkrdnz.magical.client.apex;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.apex.CycloneEntity;
import com.efkrdnz.magical.magic.apex.Cyclone;
import com.efkrdnz.magical.network.CycloneDebrisPayload;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * This client's half of the Cyclone: it pulls, lifts and flings its own player with the same
 * {@link Cyclone#pull} the server uses on mobs (the server cannot deliver a velocity to a player's
 * own client, see {@code EventHorizonClient}), and keeps the debris each storm sent, for its renderer.
 * An acquitted player is in the storm's synced exempt list and is left alone.
 */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class CycloneClient {
    private static final double BLEND = 0.45D;
    private static final int FLING_EVERY = 20;
    /** At most this many pieces kept per storm; the oldest go first. */
    private static final int KEEP = 256;
    private static final Map<Integer, List<Cyclone.Debris>> DEBRIS = new HashMap<>();
    private static long flungAt = Long.MIN_VALUE;

    private CycloneClient() {}

    public static void receive(CycloneDebrisPayload payload) {
        List<Cyclone.Debris> list = DEBRIS.computeIfAbsent(payload.entityId(), id -> new ArrayList<>());
        list.addAll(payload.pieces());
        while (list.size() > KEEP) {
            list.remove(0);
        }
    }

    /** The pieces still in the air for a storm at timeline tick {@code t}; landed ones are dropped. */
    public static List<Cyclone.Debris> debris(CycloneEntity storm, int t) {
        List<Cyclone.Debris> list = DEBRIS.get(storm.getId());
        if (list == null) {
            return List.of();
        }
        double spin = storm.spin();
        Iterator<Cyclone.Debris> it = list.iterator();
        while (it.hasNext()) {
            if (Cyclone.landing(it.next(), spin).tick() <= t) {
                it.remove();
            }
        }
        return list;
    }

    @SubscribeEvent
    public static void beforePlayerPhysics(PlayerTickEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        ClientLevel level = minecraft.level;
        if (player == null || level == null || event.getEntity() != player) {
            return;
        }
        if (level.getGameTime() % 100 == 0) {
            DEBRIS.keySet().removeIf(id -> !(level.getEntity(id) instanceof CycloneEntity));
        }
        // A storm catches a flier too: Mana Flight, an elytra or creative flight are no shelter from it.
        if (player.isSpectator()) {
            return;
        }
        for (CycloneEntity storm : level.getEntitiesOfClass(CycloneEntity.class,
                player.getBoundingBox().inflate(CycloneEntity.CLIENT_REACH, 512.0D, CycloneEntity.CLIENT_REACH))) {
            if (storm.phase() != CycloneEntity.FORMED || storm.exempts(player.getId())
                    || com.efkrdnz.magical.magic.physics.SpaceMagic.onBody(player, storm.owner(),
                            com.efkrdnz.magical.magic.physics.SpellNature.WIND.bit()) <= 0.0D) {
                continue;
            }
            pull(storm, player, level.getGameTime());
        }
    }

    private static void pull(CycloneEntity storm, LocalPlayer player, long now) {
        double dx = player.getX() - storm.getX();
        double dy = player.getY() - storm.getY();
        double dz = player.getZ() - storm.getZ();
        double zone = storm.zone();
        double r = Math.sqrt(dx * dx + dz * dz);
        if (r > Cyclone.PULL_R * zone || dy < -Cyclone.BELOW_FOOT) {
            return;
        }
        double eye = Cyclone.radiusAt(Math.max(0.0D, dy), storm.height()) * zone + Cyclone.MAW_MARGIN;
        if (r <= eye && Cyclone.inThrowBand(dy)) {
            if (now - flungAt >= FLING_EVERY) {
                flungAt = now;
                double[] f = Cyclone.fling(dx, dz);
                player.setDeltaMovement(f[0], f[1], f[2]);
            }
            return;
        }
        double[] want = Cyclone.pull(dx, dy, dz, zone);
        Vec3 v = player.getDeltaMovement();
        double vy = want[1] > 0.0D ? Math.max(v.y, want[1]) : v.y;
        player.setDeltaMovement(v.x + (want[0] - v.x) * BLEND, vy, v.z + (want[2] - v.z) * BLEND);
        if (r <= eye) {
            player.resetFallDistance();
        }
    }
}
