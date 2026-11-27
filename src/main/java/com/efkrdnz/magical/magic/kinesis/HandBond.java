package com.efkrdnz.magical.magic.kinesis;

import java.util.List;
import net.minecraft.resources.ResourceLocation;

/**
 * What else a wielder of the ghost hands may hold that makes something of the two together: an Authority, or a
 * class line of its own. The skills come with both halves, and go when either is lost. What of it a wielder has
 * is {@link HandBonds}. Pure; {@code HandBondTest} pins it.
 */
public enum HandBond {
    SPACE("authority_of_space", "rend_crack", "rend_tear", "rend_shut", "rend_stow", "rend_fold"),
    SOUL("authority_of_soul", "reap_pull", "reap_leave", "reap_animate", "reap_exchange"),
    SOUND("authority_of_sound", "resound_snap", "resound_perform", "resound_clap", "resound_feedback", "resound_fork", "resound_shatter"),
    /** The Sword Summoner line, which grows with both. */
    STEEL(new Part("swordhand_cut", 0, 0), new Part("swordhand_catch", 1, 1), new Part("swordhand_draw", 1, 1), new Part("swordhand_host", 2, 2), new Part("swordhand_pincushion", 2, 2), new Part("swordhand_long_cut", 4, 3)),
    MIND("authority_of_mind", "puppet_string", "puppet_work", "puppet_hang", "puppet_knot", "puppet_cradle", "puppet_giant"),
    /** No stance of its own: it is Brawl's Chaos meter, and Mayhem when it is full. */
    CHAOS("authority_of_chaos", "brawl_mayhem");

    /** The rung that can touch what an Authority owns. */
    public static final int RUNG = KinesisLadder.RUNGS - 1;

    /** A skill of a bond: from which rung of Telekinesis, and from which of the other half. */
    public record Part(String skill, int rung, int level) {}

    private final String path;
    private final List<Part> parts;

    HandBond(String authority, String... skills) {
        path = authority;
        parts = List.of(skills).stream().map(skill -> new Part(skill, KinesisLadder.RUNGS - 1, 0)).toList();
    }

    HandBond(Part... parts) {
        path = null;
        this.parts = List.of(parts);
    }

    public boolean isAuthority() {
        return path != null;
    }

    /** The id path of its Authority; null for one that is none. */
    public String path() {
        return path;
    }

    public List<Part> parts() {
        return parts;
    }

    /** Null for a skill that is none of it. */
    public Part part(String skill) {
        return parts.stream().filter(part -> part.skill().equals(skill)).findFirst().orElse(null);
    }

    /** Paths of the hidden skills the hands gain. */
    public List<String> skills() {
        return parts.stream().map(Part::skill).toList();
    }

    /** Null for no Authority, and for one the hands do not answer to. */
    public static HandBond of(ResourceLocation authority) {
        return authority == null ? null : byPath(authority.getPath());
    }

    public static HandBond byPath(String path) {
        for (HandBond bond : values()) {
            if (bond.path != null && bond.path.equals(path)) {
                return bond;
            }
        }
        return null;
    }
}
