package com.efkrdnz.magical.magic.kinesis.finish;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** What a creature is made of, by what it is called. */
class DeathMatterTest {
    private static void is(DeathMatter matter, String... names) {
        for (String name : names) {
            assertEquals(matter, DeathMatter.named(name), name);
        }
    }

    @Test
    void vanilla() {
        is(DeathMatter.FLESH, "pig", "cow", "villager", "player", "piglin", "horse", "chicken", "elephant", "giraffe");
        is(DeathMatter.ROT, "zombie", "husk", "drowned", "zombified_piglin", "zoglin", "zombie_villager", "giant_zombie");
        is(DeathMatter.BONE, "skeleton", "stray", "bogged", "wither_skeleton", "skeleton_horse");
        is(DeathMatter.ICHOR, "spider", "cave_spider", "silverfish", "endermite", "bee");
        is(DeathMatter.IRON, "iron_golem");
        is(DeathMatter.SNOW, "snow_golem");
        is(DeathMatter.STONE, "clay_golem", "gargoyle");
        is(DeathMatter.SLIME, "slime");
        is(DeathMatter.MAGMA, "magma_cube", "blaze");
        is(DeathMatter.ENDER, "enderman", "shulker");
        is(DeathMatter.PLANT, "creeper", "creaking");
        is(DeathMatter.SPIRIT, "vex", "allay", "phantom", "ghast", "breeze");
        is(DeathMatter.SCULK, "warden");
    }

    @Test
    void whatOthersCallTheirs() {
        is(DeathMatter.ROT, "ghoul", "rotten_corpse");
        is(DeathMatter.ICHOR, "giant_ant", "fire_scorpion", "dune_beetle");
        is(DeathMatter.BONE, "bone_knight", "lich_skeleton");
        is(DeathMatter.PLANT, "ent", "walking_treant");
        is(DeathMatter.IRON, "steam_automaton", "mecha_wolf");
        is(DeathMatter.SPIRIT, "wraith", "ghost_pirate");
        is(DeathMatter.FLESH, "goblin", "sentinel_hound", "pink_sheep", "");
    }
}
