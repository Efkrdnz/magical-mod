package com.efkrdnz.magical.magic.blast;

import com.efkrdnz.magical.MagicalMod;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * What every blast on the server may spend on the ground in one tick, together: time, cells looked
 * at, blocks broken and items dropped. Ten blasts at once share one tick's worth rather than taking
 * ten times as long to tick, so a war of them digs slower instead of stalling the server.
 *
 * <p>The binding limit is <b>time</b> ({@link #NANOS}). A broken block costs whatever vanilla's
 * update of it costs - neighbours, light, the packet - which differs by machine and by what the
 * block was, so a count of blocks that is safe on one server is a 66 ms tick on another (measured:
 * a destruction-30 crater at 600 blocks a tick). Craters dig in small chunks until the tick's few
 * milliseconds are gone, so a big one simply takes a little longer to open.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class BlastBudget {
    /** Cells looked at a tick, across every crater. */
    public static final int LOOKS = 12000;
    /** Blocks broken a tick, across every crater, at most: the time budget usually stops it first. */
    public static final int TAKES = 600;
    /** Nanoseconds of the server tick every crater together may spend digging. */
    public static final long NANOS = 4_000_000L;
    /** Blocks broken between looks at the clock. */
    static final int CHUNK = 24;
    /** Items dropped a tick, across every crater: a big crater would otherwise flood the level with them. */
    public static final int DROPS = 24;
    /** No one crater takes more than this share of a tick's looks, so the first of many never starves the rest. */
    static final int LOOKS_EACH = 6000;

    private static int looks = LOOKS;
    private static int takes = TAKES;
    private static int drops = DROPS;
    private static long deadline = Long.MAX_VALUE;
    private static boolean started;

    private BlastBudget() {}

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Pre event) {
        looks = LOOKS;
        takes = TAKES;
        drops = DROPS;
        started = false;
    }

    /** Whether there is digging time left this tick; the clock starts with the first crater to ask. */
    static boolean timeLeft() {
        long now = System.nanoTime();
        if (!started) {
            started = true;
            deadline = now + NANOS;
        }
        return now < deadline;
    }

    static int looksAvailable() {
        return Math.min(looks, LOOKS_EACH);
    }

    static int takesAvailable() {
        return takes;
    }

    static void spend(int looked, int taken) {
        looks = Math.max(0, looks - looked);
        takes = Math.max(0, takes - taken);
    }

    static boolean drop() {
        if (drops <= 0) {
            return false;
        }
        drops--;
        return true;
    }
}
