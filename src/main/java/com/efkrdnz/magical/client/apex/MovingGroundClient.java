package com.efkrdnz.magical.client.apex;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.renderer.primordial.PrimordialCasts;
import com.efkrdnz.magical.client.renderer.primordial.MovingGroundMesh;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.shape.MovingGround;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Carries this client's own player on a piece of moving ground (Sunder's slab, Genesis's islands)
 * while it rises, hangs and comes down. The piece is only a drawing ({@link MovingGroundMesh}), with
 * nothing under it to stand on, and the server cannot hand a player a velocity, so the player is put
 * on its surface here, before their own physics run, and moved with it by exactly the distance it
 * moves this tick; input still walks them about on it, and a jump leaves it and comes back down onto
 * it. The caster is carried too. The server keeps the flight check and the fall forgiven
 * ({@code GroundLift.carry}).
 */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class MovingGroundClient {
    /** Cast id and piece of every piece this player is standing on. */
    private static final LongOpenHashSet ON = new LongOpenHashSet();
    /** Carried a few ticks past the landing, while the server writes the ground back under them. */
    private static final int SETTLE = 6;

    private MovingGroundClient() {}

    @SubscribeEvent
    public static void beforePlayerPhysics(PlayerTickEvent.Pre event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || event.getEntity() != player || player.isSpectator() || player.getAbilities().flying
                || !PrimordialCasts.any()) {
            if (player != null && event.getEntity() == player) {
                ON.clear();
            }
            return;
        }
        for (PrimordialEntity cast : PrimordialCasts.live()) {
            MovingGround ground = MovingGroundMesh.groundOf(cast.getId());
            if (ground != null) {
                ride(cast, ground, player);
            }
        }
    }

    private static void ride(PrimordialEntity cast, MovingGround shape, LocalPlayer player) {
        int t = cast.age();
        double dx = player.getX() - cast.getX();
        double dz = player.getZ() - cast.getZ();
        int here = shape.pieceAt(dx, dz);
        for (int p = 0; p < shape.pieces(); p++) {
            long key = (long) cast.getId() << 8 | p;
            int land = shape.landAt(p);
            // From when the ground under it starts coming out until the server has written it back
            // where it lands, which on a busy server can be well after the landing.
            boolean held = t < land + SETTLE || MovingGroundMesh.holding(cast.getId(), p);
            if (t < shape.removeFrom(p) || !held || here != p) {
                ON.remove(key);
                continue;
            }
            double ground = MovingGroundMesh.standAt(cast.getId(), p, player.getBlockX(), player.getBlockZ());
            if (Double.isNaN(ground)) {
                continue;
            }
            double top = ground + (t < land ? shape.lift(p, dx, dz, t) : shape.landing(p));
            double y = player.getY();
            boolean was = ON.contains(key);
            if (y > top + 0.3D || y < top - (was ? 3.0D : 1.5D)) {
                if (y < top - 3.0D) {
                    ON.remove(key);
                }
                continue;
            }
            ON.add(key);
            Vec3 v = player.getDeltaMovement();
            double rise = t < land ? shape.lift(p, dx, dz, t + 1) - shape.lift(p, dx, dz, t) : 0.0D;
            player.setPos(player.getX(), top, player.getZ());
            player.setDeltaMovement(v.x, rise, v.z);
            player.setOnGround(true);
            player.fallDistance = 0.0F;
        }
    }

    /** Whether this client's player is riding a piece of the cast with this id. */
    public static boolean riding(int castId) {
        for (long key : ON) {
            if (key >> 8 == castId) {
                return true;
            }
        }
        return false;
    }
}
