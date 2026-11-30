package com.efkrdnz.magical.magic.golem;

import com.efkrdnz.magical.magic.MagicAttribute;
import java.util.EnumMap;
import java.util.Map;

/**
 * What a golem's attribute makes of it, as opposed to how big it is ({@link GolemRank}). Pure, one
 * row an attribute, and {@code GolemNatureTest} fails on an attribute without one.
 *
 * <p>The blasts already differ by attribute without saying so here - a Fire slam burns, a Water bolt
 * throws hardest, a Dark death collapses into a hole and a Chaos slam cascades - because they are
 * {@link com.efkrdnz.magical.magic.blast.MagicExplosionService} blasts in the golem's attribute. What
 * this table adds is the body: how much a blade or a fist takes off it, what it heals from, how it
 * moves, and what its blow carries.
 *
 * @param physical   share of a blow with no attribute (a sword, an arrow, a fall) the stone lets through
 * @param regen      what heals it, at {@link #REGEN_SHARE} of its health a second while it holds
 * @param lifesteal  share of what its blow takes that comes back to it
 * @param volley     bolts a cast, fanned
 * @param shuffles   each bolt is an attribute of its own choosing (never its own twice in a row)
 * @param blinks     steps through space to close on a target too far for its slam, and away when hemmed in
 * @param fireproof  fire and lava do nothing to it
 * @param sweeps     its blow cuts everything round what it hit
 * @param nightMight its blows land harder where it is dark
 * @param deflects   the wind round it turns an arrow or a thrown thing aside before it lands
 */
public record GolemNature(
        float physical,
        Regen regen,
        float lifesteal,
        int volley,
        boolean shuffles,
        boolean blinks,
        boolean fireproof,
        boolean sweeps,
        float nightMight,
        boolean deflects) {

    /** What a golem's stone mends in. */
    public enum Regen {
        NONE, WATER, DAYLIGHT, DARKNESS, KILLS
    }

    /** A second's healing, as a share of max health, while its {@link Regen} holds. */
    public static final float REGEN_SHARE = 0.01F;
    /** A kill nearby mends this share of max health for a {@link Regen#KILLS} golem. */
    public static final float KILL_SHARE = 0.08F;
    /** Within this, a death feeds a soul golem. */
    public static final float KILL_REACH = 16.0F;
    /** How far a blink goes, and how often. */
    public static final float BLINK_RANGE = 10.0F;
    public static final int BLINK_COOLDOWN = 80;
    /** Degrees between the bolts of a volley. */
    public static final float VOLLEY_SPREAD = 12.0F;
    /** How far round its target a sweeping blow reaches. */
    public static final float SWEEP_REACH = 2.5F;
    /** Below this block light and sky light, a {@link #nightMight} golem is in the dark. */
    public static final int DARK_BELOW = 7;

    private static final Map<MagicAttribute, GolemNature> TABLE = new EnumMap<>(MagicAttribute.class);

    static {
        // Runes hold it together: three bolts a cast, a body of ordinary stone.
        put(MagicAttribute.ARCANE, new GolemNature(0.85F, Regen.NONE, 0.0F, 3, false, false, false, false, 0.0F, false));
        put(MagicAttribute.FIRE, new GolemNature(0.85F, Regen.NONE, 0.0F, 1, false, false, true, false, 0.0F, false));
        // Water closes over its own wounds wherever it is wet.
        put(MagicAttribute.WATER, new GolemNature(0.9F, Regen.WATER, 0.0F, 1, false, false, false, false, 0.0F, false));
        put(MagicAttribute.SPATIAL, new GolemNature(0.9F, Regen.NONE, 0.0F, 1, false, true, false, false, 0.0F, false));
        // Soul feeds on what dies near it.
        put(MagicAttribute.SOUL, new GolemNature(1.0F, Regen.KILLS, 0.0F, 1, false, false, false, false, 0.0F, false));
        put(MagicAttribute.DIVINE, new GolemNature(0.85F, Regen.DAYLIGHT, 0.0F, 1, false, false, false, false, 0.0F, false));
        put(MagicAttribute.DARK, new GolemNature(0.85F, Regen.DARKNESS, 0.0F, 1, false, false, false, false, 0.35F, false));
        put(MagicAttribute.BLOOD, new GolemNature(1.0F, Regen.NONE, 0.3F, 1, false, false, false, false, 0.0F, false));
        put(MagicAttribute.CHAOS, new GolemNature(1.0F, Regen.NONE, 0.0F, 2, true, false, false, false, 0.0F, false));
        // The world's own stone: a blade barely marks it.
        put(MagicAttribute.PRIMORDIAL, new GolemNature(0.55F, Regen.NONE, 0.0F, 1, false, false, false, false, 0.0F, false));
        put(MagicAttribute.ELDRITCH, new GolemNature(0.9F, Regen.DARKNESS, 0.0F, 1, false, false, false, false, 0.0F, false));
        // Edges for a body: it turns blades and its blow cuts wide.
        put(MagicAttribute.SWORD, new GolemNature(0.65F, Regen.NONE, 0.0F, 1, false, false, false, true, 0.0F, false));
        // A body of moving air: light, a fan of four gusts a cast, and arrows turned aside round it.
        put(MagicAttribute.WIND, new GolemNature(1.0F, Regen.NONE, 0.0F, 4, false, false, false, false, 0.0F, true));
    }

    private static void put(MagicAttribute attribute, GolemNature nature) {
        TABLE.put(attribute, nature);
    }

    public static GolemNature of(MagicAttribute attribute) {
        GolemNature nature = TABLE.get(attribute);
        return nature != null ? nature : TABLE.get(MagicAttribute.ARCANE);
    }

    /**
     * A titan's body: the strongest of each of its attributes' traits - the hardest stone, the most
     * lifesteal, the widest volley, any blink, fireproofing, sweep or shuffle. What heals it is asked
     * of every attribute in turn ({@code GolemEntity}), so its {@link #regen} here is only the first's.
     */
    public static GolemNature combined(java.util.List<MagicAttribute> attributes) {
        if (attributes.isEmpty()) {
            return of(MagicAttribute.ARCANE);
        }
        GolemNature first = of(attributes.get(0));
        float physical = first.physical;
        Regen regen = first.regen;
        float lifesteal = first.lifesteal;
        int volley = first.volley;
        boolean shuffles = first.shuffles;
        boolean blinks = first.blinks;
        boolean fireproof = first.fireproof;
        boolean sweeps = first.sweeps;
        float nightMight = first.nightMight;
        boolean deflects = first.deflects;
        for (int i = 1; i < attributes.size(); i++) {
            GolemNature n = of(attributes.get(i));
            physical = Math.min(physical, n.physical);
            regen = regen == Regen.NONE ? n.regen : regen;
            lifesteal = Math.max(lifesteal, n.lifesteal);
            volley = Math.max(volley, n.volley);
            shuffles |= n.shuffles;
            blinks |= n.blinks;
            fireproof |= n.fireproof;
            sweeps |= n.sweeps;
            nightMight = Math.max(nightMight, n.nightMight);
            deflects |= n.deflects;
        }
        return new GolemNature(physical, regen, lifesteal, volley, shuffles, blinks, fireproof, sweeps, nightMight, deflects);
    }

    static boolean complete() {
        return TABLE.size() == MagicAttribute.values().length;
    }
}
