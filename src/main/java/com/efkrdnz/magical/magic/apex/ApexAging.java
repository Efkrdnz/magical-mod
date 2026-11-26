package com.efkrdnz.magical.magic.apex;

import com.efkrdnz.magical.MagicalMod;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

/**
 * The years Ten Thousand Years takes off a body: a transient cut on its max health, a
 * {@link TenThousandYears#SLICE} a wave that caught it, given back when the cast ends.
 *
 * <p>Modelled on {@link ApexGravity}: two casts can overlap, and each holds the slices it took; the
 * body wears the most any one cast holds, never the sum, so two catastrophes cannot age a body past
 * what one could. Transient, so a logout, a crash or a restart leaves nothing in a save; released on
 * server stop and when a player changes dimension, which a cast cannot follow.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class ApexAging {
    public static final ResourceLocation MODIFIER = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "apex_aging");

    /** Body uuid to the body and the slices each cast holding it took. */
    private static final Map<UUID, Held> HELD = new HashMap<>();

    private ApexAging() {}

    /** One cast now holds this many slices of one body (capped at {@link TenThousandYears#MAX_SLICES}). */
    public static void take(UUID cast, LivingEntity body, int slices) {
        int capped = Math.min(TenThousandYears.MAX_SLICES, slices);
        if (capped <= 0) {
            release(cast, body);
            return;
        }
        Held held = HELD.computeIfAbsent(body.getUUID(), id -> new Held(body));
        held.body = body;
        held.slices.put(cast, capped);
        apply(held);
    }

    /** One cast gives one body its years back. */
    public static void release(UUID cast, LivingEntity body) {
        Held held = HELD.get(body.getUUID());
        if (held == null) {
            return;
        }
        held.slices.remove(cast);
        apply(held);
        if (held.slices.isEmpty()) {
            HELD.remove(body.getUUID());
        }
    }

    /** One cast has ended: every body it aged gets its years back. */
    public static void releaseAll(UUID cast) {
        Iterator<Held> it = HELD.values().iterator();
        while (it.hasNext()) {
            Held held = it.next();
            if (held.slices.remove(cast) != null) {
                apply(held);
            }
            if (held.slices.isEmpty()) {
                it.remove();
            }
        }
    }

    /** The slices a body wears now, 0 when nothing holds it. */
    public static int slicesOn(LivingEntity body) {
        AttributeInstance max = body.getAttribute(Attributes.MAX_HEALTH);
        AttributeModifier modifier = max == null ? null : max.getModifier(MODIFIER);
        return modifier == null ? 0 : (int) Math.round(-modifier.amount() / TenThousandYears.SLICE);
    }

    private static void apply(Held held) {
        AttributeInstance max = held.body.getAttribute(Attributes.MAX_HEALTH);
        if (max == null) {
            return;
        }
        int slices = 0;
        for (int each : held.slices.values()) {
            slices = Math.max(slices, each);
        }
        AttributeModifier current = max.getModifier(MODIFIER);
        if (slices <= 0) {
            if (current != null) {
                max.removeModifier(MODIFIER);
            }
            return;
        }
        double amount = -TenThousandYears.SLICE * slices;
        if (current == null || current.amount() != amount) {
            max.addOrUpdateTransientModifier(new AttributeModifier(MODIFIER, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            if (held.body.getHealth() > held.body.getMaxHealth()) {
                held.body.setHealth(held.body.getMaxHealth());
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (Held held : HELD.values()) {
            held.slices.clear();
            apply(held);
        }
        HELD.clear();
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        Held held = HELD.remove(event.getEntity().getUUID());
        if (held != null) {
            held.body = event.getEntity();
            held.slices.clear();
            apply(held);
        }
    }

    private static final class Held {
        private LivingEntity body;
        private final Map<UUID, Integer> slices = new HashMap<>();

        private Held(LivingEntity body) {
            this.body = body;
        }
    }
}
