package com.efkrdnz.magical.magic.primordial;

import com.efkrdnz.magical.MagicalConfig;
import com.efkrdnz.magical.MagicalMod;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The server's time for Primordial ground work this tick, shared by every live cast:
 * {@code primordialMillisPerTick} of work actually spent, however late in the tick the casts get
 * their turn. A cast asks for its {@link #deadline}, works until it, and says what it spent
 * ({@link #spend}); the next cast this tick gets what is left.
 *
 * <p>It used to be a deadline measured from the start of the server tick. The casts tick with the
 * entities, which on a living world is often eight or more milliseconds into the tick, so a cast got
 * nothing at all on most ticks - the 32 cells {@link PrimordialEdits#apply} always takes - and a
 * moving piece's ground fell seconds behind its drawing.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class PrimordialBudget {
    private static volatile long spent;

    private PrimordialBudget() {}

    @SubscribeEvent
    public static void onTickStart(ServerTickEvent.Pre event) {
        spent = 0L;
    }

    /** When the calling cast's ground work must stop: now, plus what is left of this tick's allowance. */
    public static long deadline() {
        return now() + Math.max(0L, allowance() - spent);
    }

    /** Counts {@code nanos} of ground work against this tick's allowance. */
    public static void spend(long nanos) {
        spent += Math.max(0L, nanos);
    }

    private static long allowance() {
        return MagicalConfig.PRIMORDIAL_MILLIS_PER_TICK.get() * 1_000_000L;
    }

    public static long now() {
        return System.nanoTime();
    }
}
