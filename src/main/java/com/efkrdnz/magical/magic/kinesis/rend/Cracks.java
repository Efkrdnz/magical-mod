package com.efkrdnz.magical.magic.kinesis.rend;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import net.minecraft.world.phys.Vec3;

/**
 * One wielder's cracks in the air, oldest first. Nothing in it changes: every verb answers with the
 * cracks as they are after it. Pure; {@code CracksTest} pins it.
 */
public record Cracks(List<Crack> standing) {
    /** A seventh ends the oldest. */
    public static final int MOST = 6;
    /** The blow that would take a crack past this one shatters it. */
    public static final int LAST_STAGE = 2;
    /** How far apart two cracks can be and still be one place. */
    public static final double LINKED = 64.0D;
    /** Of the punch that went in. */
    public static final float LINKED_SHARE = 0.6F;
    public static final Cracks NONE = new Cracks(List.of());

    /**
     * @param id        its entity
     * @param dimension where it stands
     * @param normal    the way the punch that left it went
     * @param stage     1 as it is left
     * @param until     the tick it closes
     */
    public record Crack(int id, String dimension, Vec3 at, Vec3 normal, int stage, long until) {
        /** Another blow would shatter it. */
        public boolean isBrittle() {
            return stage >= LAST_STAGE;
        }

        private Crack struck(long until) {
            return new Crack(id, dimension, at, normal, stage + 1, until);
        }
    }

    public Cracks {
        standing = List.copyOf(standing);
    }

    /** One more, at the end; the oldest go where there is no room. */
    public Cracks leave(Crack crack) {
        List<Crack> now = new ArrayList<>(standing);
        now.add(crack);
        return new Cracks(now.subList(Math.max(0, now.size() - MOST), now.size()));
    }

    /** One spread by a blow, its clock started again. A brittle one is not spread, it shatters ({@link #without}). */
    public Cracks strike(int id, long until) {
        return map(crack -> crack.id == id && !crack.isBrittle() ? crack.struck(until) : crack);
    }

    public Cracks without(int id) {
        return keep(crack -> crack.id != id);
    }

    public Cracks keep(Predicate<Crack> kept) {
        return new Cracks(standing.stream().filter(kept).toList());
    }

    public Crack get(int id) {
        return standing.stream().filter(crack -> crack.id == id).findFirst().orElse(null);
    }

    /** The next one by age, round, in the same dimension; null for the only one there. */
    public Crack after(int id) {
        Crack from = get(id);
        if (from == null) {
            return null;
        }
        int start = standing.indexOf(from);
        for (int step = 1; step < standing.size(); step++) {
            Crack next = standing.get((start + step) % standing.size());
            if (next.dimension.equals(from.dimension)) {
                return next;
            }
        }
        return null;
    }

    /** Every other one close enough to be the same place. */
    public List<Crack> linked(int id) {
        Crack from = get(id);
        return from == null ? List.of() : standing.stream()
                .filter(crack -> crack.id != id && crack.dimension.equals(from.dimension) && crack.at.distanceToSqr(from.at) <= LINKED * LINKED)
                .toList();
    }

    /** The first one a fist going from here meets: within {@code width} of the line, and nearest along it. */
    public Crack met(String dimension, Vec3 eye, Vec3 look, double reach, double width) {
        Crack best = null;
        double nearest = Double.MAX_VALUE;
        for (Crack crack : standing) {
            Vec3 to = crack.at.subtract(eye);
            double along = to.dot(look);
            if (crack.dimension.equals(dimension) && along >= 0.0D && along <= reach && along < nearest
                    && to.subtract(look.scale(along)).lengthSqr() <= width * width) {
                best = crack;
                nearest = along;
            }
        }
        return best;
    }

    private Cracks map(UnaryOperator<Crack> change) {
        return new Cracks(standing.stream().map(change).toList());
    }
}
