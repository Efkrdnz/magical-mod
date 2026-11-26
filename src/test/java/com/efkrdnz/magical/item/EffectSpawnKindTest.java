package com.efkrdnz.magical.item;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/**
 * The spawners' table is what the server trusts in place of the client, so its ranges, defaults and
 * clamping are pinned, and every name the screen shows has a translation.
 */
class EffectSpawnKindTest {

    @Test
    void everyDefaultSitsInsideItsRange() {
        for (EffectSpawnKind kind : EffectSpawnKind.values()) {
            for (EffectSpawnKind.Field field : kind.fields()) {
                assertTrue(field.min() < field.max(), kind + " " + field.key());
                assertTrue(field.fallback() >= field.min() && field.fallback() <= field.max(), kind + " " + field.key());
            }
        }
        assertArrayEquals(new float[] {1.0F, 2.0F}, EffectSpawnKind.UNSTABLE_CORE.defaults());
        assertArrayEquals(new float[] {26.0F, 320.0F, 26.0F}, EffectSpawnKind.TOWER_AURA.defaults(),
                "a fresh tower spawner stands straight: its final radius is its radius");
    }

    @Test
    void sanitizeClampsAndFillsWhatIsMissingOrNotANumber() {
        EffectSpawnKind core = EffectSpawnKind.UNSTABLE_CORE;
        assertArrayEquals(new float[] {64.0F, 0.0F}, core.sanitize(new float[] {1000.0F, -5.0F}));
        assertArrayEquals(new float[] {1.0F, 2.0F}, core.sanitize(new float[] {Float.NaN, Float.POSITIVE_INFINITY}));
        assertArrayEquals(new float[] {3.0F, 2.0F}, core.sanitize(new float[] {3.0F}), "a short list keeps the defaults past its end");
        assertArrayEquals(new float[] {1.0F, 2.0F}, core.sanitize(null));
        assertEquals(2, core.sanitize(new float[] {1, 2, 3, 4, 5}).length, "extra values are dropped");
        assertArrayEquals(new float[] {2.0F, 4.0F, 2.0F}, EffectSpawnKind.TOWER_AURA.sanitize(new float[] {0.0F, 0.0F, 0.0F}));
    }

    @Test
    void theRememberedValuesRoundTripThroughTheItemTag() {
        float[] values = {55.0F, 371.0F, 22.0F};
        assertArrayEquals(values, EffectSpawnKind.TOWER_AURA.read(EffectSpawnKind.TOWER_AURA.write(values)));
        assertEquals(26.0F, EffectSpawnKind.TOWER_AURA.write(new float[] {Float.NaN, 10.0F}).getFloat("Radius"));
        assertArrayEquals(EffectSpawnKind.UNSTABLE_CORE.defaults(), EffectSpawnKind.UNSTABLE_CORE.read(new net.minecraft.nbt.CompoundTag()));
    }

    @Test
    void ordinalsOutsideTheTableAreNothing() {
        assertSame(EffectSpawnKind.UNSTABLE_CORE, EffectSpawnKind.byOrdinal(0));
        assertSame(EffectSpawnKind.TOWER_AURA, EffectSpawnKind.byOrdinal(1));
        assertNull(EffectSpawnKind.byOrdinal(-1));
        assertNull(EffectSpawnKind.byOrdinal(EffectSpawnKind.values().length));
    }

    @Test
    void everyNameTheScreenShowsIsTranslated() throws Exception {
        JsonObject lang;
        try (var in = getClass().getResourceAsStream("/assets/magical/lang/en_us.json")) {
            lang = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        for (EffectSpawnKind kind : EffectSpawnKind.values()) {
            assertTrue(lang.has("entity.magical." + kind.path()), kind.path());
            assertTrue(lang.has("item.magical." + kind.path() + "_spawner"), kind.path() + "_spawner");
            for (EffectSpawnKind.Field field : kind.fields()) {
                assertTrue(lang.has(field.langKey()), field.langKey());
            }
        }
        for (String key : new String[] {"itemGroup.magical.effects", "item.magical.effect_spawner.desc",
                "screen.magical.effect_spawner.title", "screen.magical.effect_spawner.at", "screen.magical.effect_spawner.place",
                "message.magical.effect_spawner.creative_only", "message.magical.effect_spawner.placed"}) {
            assertTrue(lang.has(key), key);
        }
    }
}
