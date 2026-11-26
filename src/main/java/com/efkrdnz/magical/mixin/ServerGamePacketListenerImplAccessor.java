package com.efkrdnz.magical.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Reaches vanilla's flight-kick counter, so a body a gravity well is holding does not run it up.
 *
 * <p>{@code ServerGamePacketListenerImpl} counts every tick a player hangs with no block under them
 * and kicks them for "floating too long" once the count passes {@code getMaximumFlyingTicks}, which
 * divides 80 by the gravity attribute. Event Horizon cuts that attribute to nothing, so the limit is
 * infinite while the well holds them - but the count keeps climbing, and the tick the well lets go
 * and gravity comes back, a player who hung at the core for ten seconds is already past 80 and is
 * kicked in mid-air. {@code ApexGravity} zeroes it while a well holds a player and once as it lets
 * go, so a released player falls with exactly the grace a player stepping off a cliff has.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public interface ServerGamePacketListenerImplAccessor {
    @Accessor("aboveGroundTickCount")
    int magical$aboveGroundTickCount();

    @Accessor("aboveGroundTickCount")
    void magical$setAboveGroundTickCount(int ticks);
}
