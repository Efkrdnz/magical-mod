package com.efkrdnz.magical.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Every Torn Firmament block has every file a block needs, as written by
 * {@code scripts/firmament_blocks.py}. A missing texture is a magenta cube, a missing loot table a
 * block that drops nothing, and a missing climbable tag a vine nobody can climb.
 */
class FirmamentAssetsTest {
    private static final Set<String> NO_LOOT = Set.of("rift_light", "upfall");
    private static final Set<String> TWO_HALVES = Set.of("lumen_frond");
    private static final Map<String, String> TOOLS = Map.of(
            "starmoss", "hoe", "rift_veined_stone", "pickaxe", "rift_veined_deepslate", "pickaxe",
            "torn_crust", "pickaxe", "seam_stone", "pickaxe", "rift_crystal", "pickaxe");

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static JsonObject json(String path) throws IOException {
        try (InputStream in = FirmamentAssetsTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "missing " + path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static boolean exists(String path) throws IOException {
        try (InputStream in = FirmamentAssetsTest.class.getResourceAsStream(path)) {
            return in != null;
        }
    }

    @Test
    void thereAreTwelveBlocks() {
        assertEquals(12, MagicalFirmament.paths().size());
        assertEquals(12, new HashSet<>(MagicalFirmament.paths()).size());
    }

    @Test
    void everyBlockHasItsStateModelItemTextureLootAndName() throws IOException {
        JsonObject lang = json("/assets/magical/lang/en_us.json");
        String folder = "/assets/magical/textures/block/firmament/";
        for (String path : MagicalFirmament.paths()) {
            json("/assets/magical/blockstates/" + path + ".json");
            json("/assets/magical/items/" + path + ".json");
            json("/assets/magical/models/block/" + path + (TWO_HALVES.contains(path) ? "_bottom" : "") + ".json");
            assertTrue(exists(folder + path + ".png") || exists(folder + path + "_top.png"), "texture for " + path);
            if (!NO_LOOT.contains(path)) {
                json("/data/magical/loot_table/blocks/" + path + ".json");
            }
            assertTrue(lang.has("block.magical." + path), "name for " + path);
        }
        assertTrue(lang.has("itemGroup.magical.torn_firmament"));
    }

    @Test
    void theAnimatedBlocksAnimateAndTheSkyIsDrawn() throws IOException {
        json("/assets/magical/textures/block/firmament/rift_light.png.mcmeta");
        json("/assets/magical/textures/block/firmament/upfall.png.mcmeta");
        for (String sky : new String[] {"planet", "shards", "seam", "star"}) {
            assertTrue(exists("/assets/magical/textures/environment/firmament_" + sky + ".png"), sky);
        }
    }

    @Test
    void theVineIsClimbableAndTheToolsAreTagged() throws IOException {
        assertTrue(json("/data/minecraft/tags/block/climbable.json").toString().contains("magical:veil_vine"));
        for (Map.Entry<String, String> tool : TOOLS.entrySet()) {
            String tag = json("/data/minecraft/tags/block/mineable/" + tool.getValue() + ".json").toString();
            assertTrue(tag.contains("magical:" + tool.getKey()), tool.getKey() + " is mined with a " + tool.getValue());
        }
    }

    @Test
    void theDimensionAndItsSixBiomesAreData() throws IOException {
        JsonObject type = json("/data/magical/dimension_type/torn_firmament.json");
        assertEquals(1536, type.get("height").getAsInt());
        assertEquals(-64, type.get("min_y").getAsInt());
        JsonObject source = json("/data/magical/dimension/torn_firmament.json").getAsJsonObject("generator").getAsJsonObject("biome_source");
        for (String zone : new String[] {"plateau", "fractures", "drift", "shardfield", "rift", "abyss"}) {
            assertEquals("magical:firmament_" + zone, source.get(zone).getAsString());
            assertTrue(json("/data/magical/worldgen/biome/firmament_" + zone + ".json").get("carvers").isJsonArray(),
                    "carvers must be a list in 1.21.4");
        }
    }
}
