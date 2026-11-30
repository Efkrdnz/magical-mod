package com.efkrdnz.magical.magic.blast;

import com.efkrdnz.magical.magic.MagicAttribute;
import java.util.EnumMap;
import java.util.Map;

/**
 * What makes one attribute's blast its own: the sequence it plays out, on both sides. Pure, so the
 * server's timing and the client's drawing read the same numbers.
 *
 * <ul>
 *   <li><b>Inferno</b> (Fire) - the nuke: a wind front throws everything out, then the afterwind
 *       draws air back in under the rising column, and the ground is left burning.</li>
 *   <li><b>Radiance</b> (Divine) - light and nothing else: a blinding flash, a pillar and halos, and
 *       only what the light can see is hurt.</li>
 *   <li><b>Collapse</b> (Dark) - a black cloud blooms, stops, and spirals back into a black hole that
 *       drags everything in, then snaps shut and takes a sphere of the ground with it.</li>
 *   <li>Deluge (Water) a travelling wall of water; Fracture (Spatial) scatters bodies; Requiem (Soul)
 *       lifts souls; Hemorrhage (Blood) and Abyss (Eldritch) linger as a cloud that keeps biting;
 *       Cascade (Chaos) sets off more blasts; Quake (Primordial) throws bodies up; Sigil (Arcane) and
 *       Bladestorm (Sword) are the plain front with their own look; Tempest (Wind) throws hardest,
 *       twisting what it throws, and its afterwind is a whirlwind that spins and lifts what is near.</li>
 * </ul>
 *
 * @param frontShare     share of the damage the travelling front deals as it passes
 * @param lineOfSight    cover stops it entirely: only what the centre can see is hurt
 * @param afterwindTicks ticks of the inward draw after the front, at tempo 1
 * @param collapseTicks  ticks of the collapse into the middle, at tempo 1 (0: none)
 * @param lingerTicks    ticks the cloud stays to bite, at tempo 1 (0: none)
 * @param cluster        how many lesser blasts follow, at random places inside the radius
 * @param knockUp        upward throw the front adds, blocks a tick at the heart
 * @param displace       blocks a body is thrown through space as the front passes (0: none)
 * @param souls          a soul rises out of everything the front hits
 */
public record BlastSignature(
        Kind kind,
        float frontShare,
        boolean lineOfSight,
        int afterwindTicks,
        int collapseTicks,
        int lingerTicks,
        int cluster,
        float knockUp,
        float displace,
        boolean souls) {

    public enum Kind {
        SIGIL, INFERNO, DELUGE, FRACTURE, REQUIEM, RADIANCE, COLLAPSE, HEMORRHAGE, CASCADE, QUAKE, ABYSS, BLADESTORM, TEMPEST
    }

    /** The plain front, for anything with no sequence of its own. */
    public static final BlastSignature PLAIN = new BlastSignature(Kind.SIGIL, 1.0F, false, 0, 0, 0, 0, 0.0F, 0.0F, false);

    private static final Map<MagicAttribute, BlastSignature> TABLE = new EnumMap<>(MagicAttribute.class);

    static {
        put(MagicAttribute.ARCANE, PLAIN);
        put(MagicAttribute.FIRE, new BlastSignature(Kind.INFERNO, 1.0F, false, 50, 0, 0, 0, 0.0F, 0.0F, false));
        put(MagicAttribute.WATER, new BlastSignature(Kind.DELUGE, 1.0F, false, 0, 0, 0, 0, 0.1F, 0.0F, false));
        put(MagicAttribute.SPATIAL, new BlastSignature(Kind.FRACTURE, 1.0F, false, 0, 0, 0, 0, 0.0F, 6.0F, false));
        put(MagicAttribute.SOUL, new BlastSignature(Kind.REQUIEM, 1.0F, false, 0, 0, 0, 0, 0.0F, 0.0F, true));
        put(MagicAttribute.DIVINE, new BlastSignature(Kind.RADIANCE, 1.0F, true, 0, 0, 0, 0, 0.0F, 0.0F, false));
        // A fraction on the way out; the rest when it snaps shut.
        put(MagicAttribute.DARK, new BlastSignature(Kind.COLLAPSE, 0.35F, false, 0, 50, 0, 0, 0.0F, 0.0F, false));
        put(MagicAttribute.BLOOD, new BlastSignature(Kind.HEMORRHAGE, 0.7F, false, 0, 0, 120, 0, 0.0F, 0.0F, false));
        put(MagicAttribute.CHAOS, new BlastSignature(Kind.CASCADE, 0.6F, false, 0, 0, 0, 5, 0.0F, 0.0F, false));
        put(MagicAttribute.PRIMORDIAL, new BlastSignature(Kind.QUAKE, 1.0F, false, 0, 0, 0, 0, 0.9F, 0.0F, false));
        put(MagicAttribute.ELDRITCH, new BlastSignature(Kind.ABYSS, 0.7F, false, 0, 0, 140, 0, 0.0F, 0.0F, false));
        put(MagicAttribute.SWORD, new BlastSignature(Kind.BLADESTORM, 1.0F, false, 0, 0, 0, 0, 0.0F, 0.0F, false));
        // The front throws hardest and twists what it throws; its afterwind is a whirl, not a draw.
        put(MagicAttribute.WIND, new BlastSignature(Kind.TEMPEST, 1.0F, false, 60, 0, 0, 0, 0.5F, 0.0F, false));
    }

    private static void put(MagicAttribute attribute, BlastSignature signature) {
        TABLE.put(attribute, signature);
    }

    public static BlastSignature of(MagicAttribute attribute) {
        BlastSignature signature = TABLE.get(attribute);
        return signature != null ? signature : PLAIN;
    }

    static boolean complete() {
        return TABLE.size() == MagicAttribute.values().length;
    }

    /** Share of the damage dealt at the end rather than by the front: a collapse's snap, a cloud's bites. */
    public float laterShare() {
        return 1.0F - frontShare;
    }
}
