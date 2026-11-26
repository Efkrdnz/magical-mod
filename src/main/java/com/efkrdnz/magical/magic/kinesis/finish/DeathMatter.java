package com.efkrdnz.magical.magic.kinesis.finish;

import java.util.List;
import java.util.Locale;

/** What comes out of a creature, by what it is called. Pure; {@code DeathMatterTest} pins it. */
public enum DeathMatter {
    FLESH, ROT, BONE, ICHOR, IRON, STONE, SLIME, MAGMA, ENDER, SNOW, PLANT, SPIRIT, SCULK;

    /** Words that count anywhere in a name, and words that have to stand alone; the first row that fits is the answer. */
    private record Row(DeathMatter matter, List<String> anywhere, List<String> alone) {}

    private static final List<Row> ROWS = List.of(
            new Row(BONE, List.of("skelet", "skull"), List.of("bone", "bones", "stray", "bogged", "lich")),
            new Row(ROT, List.of("zomb", "zoglin", "ghoul", "corpse", "undead"), List.of("husk", "drowned", "rotten", "mummy")),
            new Row(ICHOR, List.of("spider", "silverfish", "endermite", "scorpion", "beetle", "centipede", "insect", "mantis", "arachn", "roach", "wasp"),
                    List.of("bee", "ant", "moth", "bug", "fly", "tick")),
            new Row(SNOW, List.of("snow"), List.of("ice", "frost", "yeti")),
            new Row(IRON, List.of("automat", "mecha", "robot", "clockwork"), List.of("iron", "steel", "copper", "brass")),
            new Row(STONE, List.of("golem", "gargoyle", "stone"), List.of("rock", "statue")),
            new Row(MAGMA, List.of("magma", "blaze", "lava", "infern"), List.of("flame", "ember")),
            new Row(SLIME, List.of("slime", "jelly"), List.of("ooze", "blob")),
            new Row(ENDER, List.of("shulker"), List.of("enderman", "ender")),
            new Row(PLANT, List.of("creeper", "creaking", "treant", "fung", "mushroom"), List.of("ent", "plant", "vine", "leaf")),
            new Row(SPIRIT, List.of("ghost", "phantom", "wraith", "spectre", "specter", "spirit", "ghast", "breeze"), List.of("vex", "allay", "soul", "shade")),
            new Row(SCULK, List.of("sculk"), List.of("warden")));

    /** By the path of its id; flesh for anything that gives nothing away. */
    public static DeathMatter named(String path) {
        String name = path.toLowerCase(Locale.ROOT);
        List<String> words = List.of(name.split("[^a-z]+"));
        for (Row row : ROWS) {
            if (row.anywhere.stream().anyMatch(name::contains) || row.alone.stream().anyMatch(words::contains)) {
                return row.matter;
            }
        }
        return FLESH;
    }

    /** Soft all through: something that has a spine to come out with its head. */
    public boolean isFleshy() {
        return this == FLESH || this == ROT || this == ENDER;
    }

    /** Runs and drips, rather than breaks. */
    public boolean isWet() {
        return isFleshy() || this == ICHOR || this == SLIME || this == SCULK;
    }
}
