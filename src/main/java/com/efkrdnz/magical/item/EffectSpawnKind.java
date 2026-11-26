package com.efkrdnz.magical.item;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

/**
 * The drawn effects a spawner item can place, and the properties its screen asks for. Each field is
 * an NBT float on the entity (or, for {@code Lift}, how far above the clicked block the effect
 * hangs), with the range the server holds it to. Pure: the item, the screen, the payload and the
 * server all read the same table, and the server clamps whatever a client sends.
 */
public enum EffectSpawnKind {
    UNSTABLE_CORE("unstable_core",
            new Field("Size", 0.1F, 64.0F, 1.0F),
            new Field("Lift", 0.0F, 32.0F, 2.0F)),
    TOWER_AURA("tower_aura",
            new Field("Radius", 2.0F, 256.0F, 26.0F),
            new Field("Height", 4.0F, 1024.0F, 320.0F),
            // The radius at the crown; the aura bends from Radius to it (TowerAuraShape).
            new Field("TopRadius", 2.0F, 256.0F, 26.0F));

    /** One property: its NBT key, its range, and the value a fresh spawner starts with. */
    public record Field(String key, float min, float max, float fallback) {
        public float clamp(float value) {
            return Float.isFinite(value) ? Mth.clamp(value, min, max) : fallback;
        }

        public String langKey() {
            return "screen.magical.effect_spawner.field." + key.toLowerCase(java.util.Locale.ROOT);
        }
    }

    private final String path;
    private final List<Field> fields;

    EffectSpawnKind(String path, Field... fields) {
        this.path = path;
        this.fields = List.of(fields);
    }

    /** The entity's registry path, which also names the spawner ({@code <path>_spawner}). */
    public String path() {
        return path;
    }

    public List<Field> fields() {
        return fields;
    }

    public static EffectSpawnKind byOrdinal(int ordinal) {
        EffectSpawnKind[] kinds = values();
        return ordinal >= 0 && ordinal < kinds.length ? kinds[ordinal] : null;
    }

    public float[] defaults() {
        float[] values = new float[fields.size()];
        for (int i = 0; i < values.length; i++) {
            values[i] = fields.get(i).fallback();
        }
        return values;
    }

    /** Every value held inside its field's range; a missing or non-numeric one is the field's default. */
    public float[] sanitize(float[] values) {
        float[] safe = new float[fields.size()];
        for (int i = 0; i < safe.length; i++) {
            Field field = fields.get(i);
            safe[i] = values != null && i < values.length ? field.clamp(values[i]) : field.fallback();
        }
        return safe;
    }

    /** The values a spawner last placed with, read back from its custom data. */
    public float[] read(CompoundTag tag) {
        float[] values = defaults();
        for (int i = 0; i < values.length; i++) {
            String key = fields.get(i).key();
            if (tag.contains(key)) {
                values[i] = tag.getFloat(key);
            }
        }
        return sanitize(values);
    }

    public CompoundTag write(float[] values) {
        float[] safe = sanitize(values);
        CompoundTag tag = new CompoundTag();
        for (int i = 0; i < safe.length; i++) {
            tag.putFloat(fields.get(i).key(), safe[i]);
        }
        return tag;
    }
}
