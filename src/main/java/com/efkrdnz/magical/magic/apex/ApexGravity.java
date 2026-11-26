package com.efkrdnz.magical.magic.apex;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.mixin.ServerGamePacketListenerImplAccessor;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

/**
 * The server's half of a gravity well on a body: a transient cut on its gravity attribute.
 *
 * <p>The attribute is synced, so a player's own client stops falling toward the floor by itself
 * and {@link GravityWell} supplies the fall toward the core; for a mob the server's own physics
 * reads the same attribute. Transient, so a logout, a crash or a restart leaves nothing in a save,
 * and the modifier is taken off again when the body leaves the field or the well ends.
 *
 * <p>Up to three wells can stand in one dimension and their fields can overlap, so a body may be
 * held by more than one at once. Each well writes the cut it wants; the body wears the strongest,
 * and the modifier goes when the last well lets go. Two modifiers side by side would add up past
 * a whole gravity and turn it upside down.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class ApexGravity {
    public static final ResourceLocation MODIFIER = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "apex_gravity");

    /** Body uuid to the body and the cut every well holding it wants. */
    private static final Map<UUID, Held> HELD = new HashMap<>();

    private ApexGravity() {}

    /** One well's cut on one body; a cut of nothing is a release. */
    public static void hold(UUID well, LivingEntity body, double cut) {
        if (cut <= 0.0D) {
            release(well, body);
            return;
        }
        Held held = HELD.computeIfAbsent(body.getUUID(), id -> new Held(body));
        held.body = body;
        held.cuts.put(well, cut);
        apply(held);
    }

    /** One well lets go of one body. */
    public static void release(UUID well, LivingEntity body) {
        Held held = HELD.get(body.getUUID());
        if (held == null) {
            return;
        }
        held.cuts.remove(well);
        apply(held);
        if (held.cuts.isEmpty()) {
            HELD.remove(body.getUUID());
        }
    }

    /** One well lets go of everything it holds: it has ended. */
    public static void releaseAll(UUID well) {
        Iterator<Held> it = HELD.values().iterator();
        while (it.hasNext()) {
            Held held = it.next();
            if (held.cuts.remove(well) != null) {
                apply(held);
            }
            if (held.cuts.isEmpty()) {
                it.remove();
            }
        }
    }

    /** True while any well holds this body. */
    public static boolean held(LivingEntity body) {
        return HELD.containsKey(body.getUUID());
    }

    /** The cut a body wears now, 0 when nothing holds it. */
    public static double cutOn(LivingEntity body) {
        AttributeInstance gravity = body.getAttribute(Attributes.GRAVITY);
        AttributeModifier modifier = gravity == null ? null : gravity.getModifier(MODIFIER);
        return modifier == null ? 0.0D : -modifier.amount();
    }

    private static void apply(Held held) {
        // Every tick a well holds a player and once as it lets go: vanilla's floating counter keeps
        // climbing at zero gravity even though its limit is infinite, and would kick a player the
        // tick their gravity came back (see ServerGamePacketListenerImplAccessor).
        if (held.body instanceof ServerPlayer player && player.connection != null) {
            ((ServerGamePacketListenerImplAccessor) player.connection).magical$setAboveGroundTickCount(0);
        }
        AttributeInstance gravity = held.body.getAttribute(Attributes.GRAVITY);
        if (gravity == null) {
            return;
        }
        double cut = 0.0D;
        for (double each : held.cuts.values()) {
            cut = Math.max(cut, each);
        }
        AttributeModifier current = gravity.getModifier(MODIFIER);
        if (cut <= 0.0D) {
            if (current != null) {
                gravity.removeModifier(MODIFIER);
            }
            return;
        }
        // Only on a change: the attribute is synced, and the cut moves in quarters precisely so a
        // body crossing the blend is re-sent a handful of times rather than every tick.
        if (current == null || current.amount() != -cut) {
            gravity.addOrUpdateTransientModifier(new AttributeModifier(MODIFIER, -cut, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (Held held : HELD.values()) {
            held.cuts.clear();
            apply(held);
        }
        HELD.clear();
    }

    private static final class Held {
        private LivingEntity body;
        private final Map<UUID, Double> cuts = new HashMap<>();

        private Held(LivingEntity body) {
            this.body = body;
        }
    }
}
