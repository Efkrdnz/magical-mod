package com.efkrdnz.magical.registry;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Every arcane machine has every file a block needs, as written by
 * {@code scripts/arcane-machinery-art.py}: a missing blockstate is a magenta cube, a missing loot table
 * a machine that drops nothing when broken, a missing tag one a pickaxe does not mine.
 */
class ArcaneMachineryAssetsTest {
    private static final List<String> BLOCKS = List.of("mana_conduit", "mana_cell", "mana_kiln", "ley_font", "arcane_turret", "arcane_relay");

    private static JsonObject json(String path) throws IOException {
        try (InputStream in = ArcaneMachineryAssetsTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "missing " + path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static boolean exists(String path) throws IOException {
        try (InputStream in = ArcaneMachineryAssetsTest.class.getResourceAsStream(path)) {
            return in != null;
        }
    }

    @Test
    void everyMachineHasItsStateItemLootRecipeAndName() throws IOException {
        JsonObject lang = json("/assets/magical/lang/en_us.json");
        String pickaxe = json("/data/minecraft/tags/block/mineable/pickaxe.json").toString();
        for (String path : BLOCKS) {
            json("/assets/magical/blockstates/" + path + ".json");
            json("/assets/magical/items/" + path + ".json");
            json("/data/magical/loot_table/blocks/" + path + ".json");
            json("/data/magical/recipe/" + path + ".json");
            assertTrue(lang.has("block.magical." + path), "name for " + path);
            assertTrue(pickaxe.contains("magical:" + path), path + " is mined with a pickaxe");
        }
    }

    @Test
    void theCoreIsAnItemWithAPictureAndARecipe() throws IOException {
        json("/assets/magical/items/machine_core.json");
        json("/assets/magical/models/item/machine_core.json");
        json("/data/magical/recipe/machine_core.json");
        assertTrue(exists("/assets/magical/textures/item/machine_core.png"));
        assertTrue(json("/assets/magical/lang/en_us.json").has("item.magical.machine_core"));
    }

    @Test
    void theHeadTheTurretTurnsHasAModel() throws IOException {
        json("/assets/magical/blockstates/arcane_turret_head.json");
        json("/assets/magical/models/block/arcane_turret_head.json");
    }

    @Test
    void aCellKeepsItsManaWhenBroken() throws IOException {
        assertTrue(json("/data/magical/loot_table/blocks/mana_cell.json").toString().contains("magical:stored_mana"));
    }

    @Test
    void theConduitAnimatesAndTheShaderIsThere() throws IOException {
        json("/assets/magical/textures/block/machine/conduit.png.mcmeta");
        json("/assets/magical/shaders/core/rendertype_mana_flow.json");
        assertTrue(exists("/assets/magical/shaders/core/rendertype_mana_flow.vsh"));
        assertTrue(exists("/assets/magical/shaders/core/rendertype_mana_flow.fsh"));
    }
}
