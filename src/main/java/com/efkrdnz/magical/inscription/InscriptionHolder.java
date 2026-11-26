package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.inscription.core.Trigger;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/** One player's inscribed items at work: what runs, what has just happened to it, and the key. Saved nowhere. */
final class InscriptionHolder {
    static final int STRUCK_TICKS = 20;
    static final int STRIKER_TICKS = 40;

    private record Met(LivingEntity who, long tick) {
    }

    final ResourceKey<Level> dimension;
    final Map<Place, Working> running = new EnumMap<>(Place.class);
    private final Map<Place, Integer> moments = new EnumMap<>(Place.class);
    private final Map<Place, Met> struck = new EnumMap<>(Place.class);
    private Met striker;

    long lastSwing = Long.MIN_VALUE / 2;
    long lastDown = Long.MIN_VALUE / 2;
    boolean down;
    boolean sneaking;
    boolean pouring;
    boolean owesSync;

    InscriptionHolder(ResourceKey<Level> dimension) {
        this.dimension = dimension;
    }

    void happened(Place place, Trigger moment) {
        moments.merge(place, moment.bit(), (a, b) -> a | b);
    }

    int takeMoments(Place place) {
        Integer bits = moments.remove(place);
        return bits == null ? 0 : bits;
    }

    void struck(Place place, LivingEntity who, long tick) {
        struck.put(place, new Met(who, tick));
    }

    void struckBy(LivingEntity who, long tick) {
        striker = new Met(who, tick);
    }

    LivingEntity struck(Place place, long tick) {
        return still(struck.get(place), tick, STRUCK_TICKS);
    }

    LivingEntity striker(long tick) {
        return still(striker, tick, STRIKER_TICKS);
    }

    private static LivingEntity still(Met met, long tick, int lasts) {
        return met == null || tick - met.tick() > lasts || tick < met.tick() ? null : met.who();
    }

    /** The first place whose item has a contact of this kind, or null. */
    Place with(Trigger trigger) {
        for (Place place : Place.values()) {
            Working item = running.get(place);
            if (item != null && item.run.has(trigger)) {
                return place;
            }
        }
        return null;
    }
}
