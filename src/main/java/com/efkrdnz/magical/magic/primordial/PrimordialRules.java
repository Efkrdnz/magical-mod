package com.efkrdnz.magical.magic.primordial;

import com.efkrdnz.magical.magic.MagicSkillTuning;

/** Shared server/client geometry; no world access and no hidden numerical perk multipliers. */
public final class PrimordialRules {
    public enum Kind { DOOM, GENESIS, DAWN, SUNDER, THE_DEEP, BEFORE }
    public static final int OMEN = 120;
    public static final int TERRAIN_CAP = 220000;
    public static final int SCANS_PER_TICK = 2048;
    private PrimordialRules() {}
    public static double radius(Kind kind, String perk, int size) {
        double base = switch (kind) {
            case DOOM -> perk.equals("starfall") ? 100 : perk.equals("patient") ? 64 : perk.equals("seed") ? 14 : 40;
            case GENESIS -> perk.equals("spire") ? 48 : perk.equals("wildwood") ? 110 : perk.equals("archipelago") ? 90 : 80;
            case DAWN -> perk.equals("noon") ? 100 : 140;
            case SUNDER -> 100;
            case THE_DEEP -> perk.equals("brine_wall") ? 150 : 120;
            case BEFORE -> perk.equals("silence") ? 200 : perk.equals("unmade") ? 50 : 100;
        };
        return Math.min(240, base * Math.max(0.5, Math.min(1.5, 1 + size * 0.045)));
    }
    public static int duration(Kind kind, String perk, int duration) {
        int base = switch (kind) {
            case DOOM -> perk.equals("patient") ? 1200 : 400;
            case GENESIS -> perk.equals("wildwood") ? 700 : 800;
            case SUNDER -> 600;
            case DAWN -> perk.equals("long_dusk") ? 2400 : perk.equals("noon") ? 500 : 800;
            case THE_DEEP -> 800;
            case BEFORE -> 1200;
        };
        return Math.max(200, Math.round(base * Math.max(0.5F, 1 + duration * 0.06F)));
    }
    /** Speed shortens the manifestation while the fixed six-second omen remains answerable. */
    public static int duration(Kind kind, String perk, int duration, int speed) {
        return Math.max(100, (int) Math.round(duration(kind, perk, duration) / tempo(speed)));
    }
    public static int omen(int speed) { return OMEN; }
    public static double tempo(int speed) { return Math.max(0.5, Math.min(2, 1 + speed * 0.09)); }
    public static double height(String perk, int size, int maxHeight) {
        return Math.min(maxHeight, perk.equals("spire") ? maxHeight : 150 * Math.max(0.6, 1 + size * 0.04));
    }
    /** A cap on the health slice keeps Damage tuning useful without making every hit an execution. */
    public static float doomSlice(int damage) { return Math.max(0.35F, Math.min(0.95F, 0.70F + damage * 0.025F)); }
    public static int manaCost(int pool, int efficiency) {
        return Math.max(1, (int) Math.ceil(pool * Math.max(0.65, Math.min(1, 1 - efficiency * 0.03))));
    }
    public static boolean inDisc(double x, double z, double radius) { return x * x + z * z <= radius * radius; }
    public static double progress(double tick, double duration) { return Math.max(0, Math.min(1, tick / Math.max(1, duration))); }
    public static double wave(double tick, double duration, double radius, int speed) {
        return Math.min(radius, radius * progress(tick * tempo(speed), duration));
    }
    public static MagicSkillTuning emptyTuning() { return MagicSkillTuning.DEFAULT; }
}
