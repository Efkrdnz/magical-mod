package com.efkrdnz.magical.client.apex;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.apex.EventHorizonEntity;
import com.efkrdnz.magical.magic.apex.EventHorizon;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Pulls this client's own player toward every Event Horizon core within reach.
 *
 * <p>The other half of {@link EventHorizonEntity}, and the same split the Space laws and the Keel
 * use: the server cannot deliver a velocity to a player's own client ({@code client/SpaceLawClient}
 * says why), so the server cuts the player's gravity attribute - which is synced - and keeps the
 * consequences, and the fall toward the core is made here, where the player's velocity lives.
 * {@code PlayerTickEvent.Pre} runs before the player's own physics and input, so the pull is the
 * velocity the rest of the tick works against and input can still fight it.
 */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class EventHorizonClient {

    private EventHorizonClient() {}

    @SubscribeEvent
    public static void beforePlayerPhysics(PlayerTickEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        ClientLevel level = minecraft.level;
        if (player == null || level == null || event.getEntity() != player
                || player.isSpectator() || player.getAbilities().flying) {
            return;
        }
        long now = level.getGameTime();
        for (EventHorizonEntity well : level.getEntitiesOfClass(EventHorizonEntity.class,
                player.getBoundingBox().inflate(EventHorizonEntity.CLIENT_REACH))) {
            if (well.exempts(player.getId())) {
                continue;
            }
            implode(well, player, now);
            well.pull(player, well.strengthAt(now), well.pinsAt(now));
        }
    }

    /**
     * The Implosion's throw on this client's own player, once: the server hits them but cannot move
     * them. A window of a few ticks rather than the one tick, because a client's game time can step
     * over a tick when it catches up.
     */
    private static void implode(EventHorizonEntity well, LocalPlayer player, long now) {
        int t = well.tickAt(now);
        if (!well.armed() || well.thrownHere || t < EventHorizon.IMPLOSION || t >= EventHorizon.IMPLOSION + 5) {
            return;
        }
        well.thrownHere = true;
        Vec3 off = player.getBoundingBox().getCenter().subtract(well.position());
        if (off.length() > well.implosionRadius()) {
            return;
        }
        double[] v = EventHorizon.throwVelocity(off.x, off.y, off.z);
        player.setDeltaMovement(v[0], v[1], v[2]);
    }
}
