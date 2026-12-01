package com.efkrdnz.magical.client.soul;

import com.efkrdnz.magical.network.SoulSightPayload;
import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;
import net.minecraft.client.Minecraft;

/** What Soul Sight shows this client: whether it is open, since when, and each soul in reach with its weight. */
public final class ClientSoulSight {
    /** Ticks the sight takes to open or to close. */
    public static final float FADE = 12.0F;
    private static final Int2FloatOpenHashMap WEIGHTS = new Int2FloatOpenHashMap();
    private static boolean open;
    private static long changedAt = Long.MIN_VALUE / 2;

    private ClientSoulSight() {}

    public static void receive(SoulSightPayload payload) {
        long now = now();
        if (payload.open() != open) {
            open = payload.open();
            changedAt = now;
        }
        if (payload.open()) {
            WEIGHTS.clear();
            payload.souls().forEach(soul -> WEIGHTS.put(soul.entity(), soul.weight()));
        }
    }

    /** How open it is, 0..1, with the fade either way. */
    public static float much(float partial) {
        float since = (now() - changedAt) + partial;
        float t = Math.max(0.0F, Math.min(1.0F, since / FADE));
        return open ? t : 1.0F - t;
    }

    /** 1 as it opens, to 0. */
    public static float pulse(float partial) {
        if (!open) {
            return 0.0F;
        }
        float since = (now() - changedAt) + partial;
        return Math.max(0.0F, 1.0F - since / (FADE * 2.0F));
    }

    public static Int2FloatOpenHashMap weights() {
        return WEIGHTS;
    }

    public static boolean showing() {
        return open || much(0.0F) > 0.0F;
    }

    public static void clear() {
        open = false;
        changedAt = Long.MIN_VALUE / 2;
        WEIGHTS.clear();
    }

    private static long now() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level == null ? 0L : minecraft.level.getGameTime();
    }
}
