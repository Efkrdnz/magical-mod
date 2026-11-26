package com.efkrdnz.magical.magic.kinesis.puppet;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/**
 * Cat's Cradle: a web of wire between the fingers of both hands, shoved along the aim. Five lines across and five up
 * and down, six wide and five high once it has opened, a finger's gap between them. Pure, and asked by both sides:
 * the server by where it cuts, the client by where it draws. {@code CradleWebTest} pins it.
 *
 * @param from    where it begins, between the hands
 * @param forward the way it goes
 * @param right   across it
 * @param up      up it
 */
public record CradleWeb(Vec3 from, Vec3 forward, Vec3 right, Vec3 up) {
    public static final double WIDTH = 6.0D;
    public static final double HEIGHT = 5.0D;
    /** Lines each way. */
    public static final int LINES = 5;
    public static final double REACH = 14.0D;
    /** Ticks it takes to get there, and what it stays after, snapped. */
    public static final int TICKS = 10;
    public static final int SNAPPED = 6;
    /** Of the whole of it, what it is as it leaves the hands, and the tick it is open. */
    private static final double CLOSED = 0.2D;
    private static final double OPENS = 3.0D;
    /** How far ahead of the eyes the hands hold it. */
    public static final double HELD = 0.9D;
    /** How far above the eyes its middle is, so that its lowest line goes just over the ground under the feet. */
    public static final double LIFT = 0.95D;
    /** Points a line is drawn and judged by: each can catch on what it meets and stay, while the rest goes on. */
    public static final int POINTS = 13;

    /** One line of it: across ({@code index < LINES}) or up and down. */
    public record Strand(int index, Vec3 a, Vec3 b) {
        public boolean isAcross() {
            return index < LINES;
        }
    }

    /** Along the aim from the eyes. */
    public static CradleWeb of(Vec3 eye, Vec3 look) {
        Vec3 forward = look.lengthSqr() < 1.0E-8D ? new Vec3(0.0D, 0.0D, 1.0D) : look.normalize();
        CradleWeb level = at(eye, forward);
        return at(eye.add(forward.scale(HELD)).add(level.up().scale(LIFT)), forward);
    }

    /** Beginning here, and going this way. */
    public static CradleWeb at(Vec3 from, Vec3 way) {
        Vec3 forward = way.lengthSqr() < 1.0E-8D ? new Vec3(0.0D, 0.0D, 1.0D) : way.normalize();
        Vec3 right = forward.cross(new Vec3(0.0D, 1.0D, 0.0D));
        right = right.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
        Vec3 up = right.cross(forward).normalize();
        return new CradleWeb(from, forward, right, up);
    }

    /** One of a line's {@link #POINTS}, where it is at a tick. */
    public Vec3 point(int line, int point, double tick) {
        Strand strand = line(line, tick);
        return strand.a().lerp(strand.b(), point / (POINTS - 1.0D));
    }

    /** How far it has gone at a tick, and it never goes back. */
    public static double along(double tick) {
        double u = Math.max(0.0D, Math.min(1.0D, tick / TICKS));
        return REACH * u * (2.0D - u);
    }

    /** How open it is at a tick, of its whole size. */
    public static double open(double tick) {
        double u = Math.max(0.0D, Math.min(1.0D, tick / OPENS));
        return CLOSED + (1.0D - CLOSED) * u * u * (3.0D - 2.0D * u);
    }

    public Vec3 centre(double tick) {
        return from.add(forward.scale(along(tick)));
    }

    /** Every line, where it is at a tick. */
    public List<Strand> lines(double tick) {
        List<Strand> lines = new ArrayList<>(LINES * 2);
        for (int i = 0; i < LINES * 2; i++) {
            lines.add(line(i, tick));
        }
        return lines;
    }

    public Strand line(int index, double tick) {
        Vec3 centre = centre(tick);
        double open = open(tick);
        double halfWide = WIDTH * 0.5D * open;
        double halfHigh = HEIGHT * 0.5D * open;
        if (index < LINES) {
            Vec3 at = centre.add(up.scale(halfHigh * spread(index)));
            return new Strand(index, at.subtract(right.scale(halfWide)), at.add(right.scale(halfWide)));
        }
        Vec3 at = centre.add(right.scale(halfWide * spread(index - LINES)));
        return new Strand(index, at.subtract(up.scale(halfHigh)), at.add(up.scale(halfHigh)));
    }

    /** From -1 to 1, a line's place among its five. */
    private static double spread(int i) {
        return 2.0D * i / (LINES - 1.0D) - 1.0D;
    }
}
