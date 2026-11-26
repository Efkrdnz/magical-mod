package com.efkrdnz.magical.client.renderer.primordial;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;

/**
 * Every Primordial this client knows of, kept as they join and leave the level, so the depth copy,
 * the screen and the particles never have to scan every entity to learn that there is none.
 */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class PrimordialCasts {
    private static final Set<PrimordialEntity> LIVE = new LinkedHashSet<>();

    private PrimordialCasts() {}

    /** The casts in the level being played, a fresh list. */
    public static List<PrimordialEntity> live() {
        Minecraft minecraft = Minecraft.getInstance();
        List<PrimordialEntity> out = new ArrayList<>(LIVE.size());
        for (PrimordialEntity cast : LIVE) {
            if (!cast.isRemoved() && cast.level() == minecraft.level) {
                out.add(cast);
            }
        }
        return out;
    }

    public static boolean any() {
        Minecraft minecraft = Minecraft.getInstance();
        for (PrimordialEntity cast : LIVE) {
            if (!cast.isRemoved() && cast.level() == minecraft.level) {
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void joined(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() && event.getEntity() instanceof PrimordialEntity cast) {
            LIVE.add(cast);
        }
    }

    @SubscribeEvent
    public static void left(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() && event.getEntity() instanceof PrimordialEntity cast) {
            LIVE.remove(cast);
        }
    }

    @SubscribeEvent
    public static void loggedOut(ClientPlayerNetworkEvent.LoggingOut event) {
        LIVE.clear();
    }
}
