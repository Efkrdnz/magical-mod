package com.efkrdnz.magical.client.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.network.ChaosMeterPayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

/** This player's own Chaos meter, as the server last told it, for the gauge beside the hands. */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class ClientChaos {
    private static float chaos;
    private static boolean raging;
    private static boolean bonded;

    private ClientChaos() {}

    public static void receive(ChaosMeterPayload payload) {
        chaos = Math.max(0.0F, Math.min(100.0F, payload.chaos()));
        raging = payload.raging();
        bonded = payload.bonded();
    }

    /** 0 to 1. */
    public static float share() {
        return chaos / 100.0F;
    }

    public static boolean isRaging() {
        return raging;
    }

    /** Whether there is a meter to show. */
    public static boolean isBonded() {
        return bonded;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        chaos = 0.0F;
        raging = false;
        bonded = false;
    }
}
