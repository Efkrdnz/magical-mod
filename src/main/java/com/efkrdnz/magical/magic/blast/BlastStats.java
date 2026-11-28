package com.efkrdnz.magical.magic.blast;

import com.efkrdnz.magical.entity.blast.MagicExplosionEntity;
import com.mojang.logging.LogUtils;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;

/**
 * {@code /magical-debug blast stats on|off}: when on, every blast that ends says what it cost the
 * server thread - its worst tick, its average, how many ticks and how many blocks - to its owner and
 * to the log. Off by default; the timing itself is two clock reads a tick and always taken.
 */
public final class BlastStats {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static volatile boolean enabled;

    private BlastStats() {}

    public static void enable(boolean on) {
        enabled = on;
    }

    public static boolean enabled() {
        return enabled;
    }

    /** A tick of one blast that took over 10 ms: when in its sequence, and what it broke. */
    public static void slow(MagicExplosionEntity blast, int age, long nanos, int broke) {
        if (enabled) {
            LOGGER.info("[blast stats] slow tick: {} at age {}: {} ms, {} blocks", blast.spec().attribute(), age,
                    String.format(Locale.ROOT, "%.2f", nanos / 1.0E6D), broke);
        }
    }

    public static void report(MagicExplosionEntity blast, long nanos, long worst, int ticks, int broken,
                              long front, long pull, long dig, int dugAt) {
        if (!enabled || ticks <= 0) {
            return;
        }
        BlastSpec spec = blast.spec();
        String line = String.format(Locale.ROOT, "%s blast (radius %.0f, destruction %.0f, visual %.0f): worst tick %.2f ms, average %.3f ms over %d ticks, %d blocks%s; front %.1f ms, pulls %.1f ms, ground %.1f ms in all",
                spec.attribute().name().toLowerCase(Locale.ROOT), spec.radius(), spec.destruction(), spec.visualSize(),
                worst / 1.0E6D, nanos / 1.0E6D / ticks, ticks, broken, dugAt >= 0 ? " (dug by age " + dugAt + ")" : "",
                front / 1.0E6D, pull / 1.0E6D, dig / 1.0E6D);
        LOGGER.info("[blast stats] {}", line);
        if (blast.owner() instanceof ServerPlayer player) {
            player.sendSystemMessage(Component.literal(line));
        }
    }
}
