package com.efkrdnz.magical.inscription.core;

import java.util.Locale;

/** Eleven devices of ours, written in the share text and read by the same reader a paste goes through. */
public enum Preset {
    SPARK_EDGE("""
            {"magical_inscription": 1, "name": "Spark Edge", "plate": "blade", "rows": ["", "",
              ">─/─SPARK─*─o"],
             "parts": [{"at": [2, 2], "trigger": "swing"},
               {"at": [10, 2], "spell": {"verses": ["magical:needle"], "from": "plate", "at": "look"}}]}
            """),
    BANKED_EDGE("""
            {"magical_inscription": 1, "name": "Banked Edge", "plate": "blade", "flourish": {"text": "KEEP THE STORM", "edge": "top"}, "rows": ["", "",
              "o─ccc─/─i─STORM*EDGE─o"],
             "parts": [{"at": [2, 2], "value": 2}, {"at": [3, 2], "value": 2}, {"at": [4, 2], "value": 2},
               {"at": [6, 2], "trigger": "switch"}, {"at": [8, 2], "value": 2},
               {"at": [15, 2], "value": 2, "spell": {"verses": ["magical:endurance", "magical:storm_ring"], "from": "feet", "at": "self"}}]}
            """),
    FELLERS_ECHO("""
            {"magical_inscription": 1, "name": "Feller's Echo", "plate": "head", "rows": ["", "", "", "",
              "o─cc─/HIT─*─o"],
             "parts": [{"at": [2, 4], "value": 1}, {"at": [3, 4], "value": 1}, {"at": [5, 4], "trigger": "strike"},
               {"at": [10, 4], "value": 1, "spell": {"verses": ["magical:arc_bolt"], "from": "plate", "at": "struck"}}]}
            """),
    SEEKING_STAFF("""
            {"magical_inscription": 1, "name": "Seeking Staff", "plate": "shaft", "rows": ["", "",
              ">─/─SEEK─*─o"],
             "parts": [{"at": [2, 2], "trigger": "button"},
               {"at": [9, 2], "spell": {"verses": ["magical:needle"], "from": "plate", "at": "nearest"}}]}
            """),
    LAST_DOOR("""
            {"magical_inscription": 1, "name": "Last Door", "plate": "chest", "rows": ["", "", "",
              "  >─/──┐",
              "       │",
              "  o─c──|DOOR*─o"],
             "parts": [{"at": [4, 3], "trigger": "low"}, {"at": [4, 5], "value": 2},
               {"at": [12, 5], "value": 2, "spell": {"verses": ["magical:endurance", "magical:balm_ring"], "from": "feet", "at": "self"}}]}
            """),
    RING_OF_ANSWER("""
            {"magical_inscription": 1, "name": "Ring of Answer", "plate": "boss", "rows": ["", "",
              "   >/─┐",
              "  ┌───|─*─┐",
              "  │       │",
              "  c       │",
              "  c       │",
              "  c       │",
              "  │       │",
              "  └──o o──┘"],
             "parts": [{"at": [4, 2], "trigger": "struck"}, {"at": [2, 5], "value": 1, "facing": "north"},
               {"at": [2, 6], "value": 1, "facing": "north"}, {"at": [2, 7], "value": 1, "facing": "north"},
               {"at": [8, 3], "value": 1, "spell": {"verses": ["magical:arc_bolt"], "from": "plate", "at": "striker"}}]}
            """),
    SLOW_FRUIT("""
            {"magical_inscription": 1, "name": "Slow Fruit", "plate": "shell", "rows": [
              "  >/SAFE┐",
              " >/─────┤",
              ">─+─────|<",
              "  └THROWr┐",
              "     ┌───┘",
              "     │",
              " o─c─|r─*─o"],
             "parts": [{"at": [3, 0], "trigger": "pin"}, {"at": [2, 1], "trigger": "button"}, {"at": [8, 3], "value": 4},
               {"at": [3, 6], "value": 3}, {"at": [6, 6], "value": 2},
               {"at": [8, 6], "value": 3, "spell": {"verses": ["magical:volatile", "magical:detonation"], "from": "plate", "at": "travel"}}]}
            """),
    METRONOME("""
            {"magical_inscription": 1, "name": "Metronome", "plate": "slab", "rows": ["", "",
              "   ┌─r─┬──┐",
              "   │   │  │",
              ">/─+───|< │",
              "          │",
              "          │",
              "o─cccccc──|─*─o"],
             "parts": [{"at": [1, 4], "trigger": "stepped"}, {"at": [3, 4], "value": 1}, {"at": [5, 2], "value": 6},
               {"at": [2, 7], "value": 1}, {"at": [3, 7], "value": 1}, {"at": [4, 7], "value": 1},
               {"at": [5, 7], "value": 1}, {"at": [6, 7], "value": 1}, {"at": [7, 7], "value": 1},
               {"at": [12, 7], "value": 1, "spell": {"verses": ["magical:rime_ring"], "from": "plate", "at": "up"}}]}
            """),
    COLD_STEP("""
            {"magical_inscription": 1, "name": "Cold Step", "plate": "boots", "rows": ["", "", "", "", "",
              "o─cc/─/ICE*─o"],
             "parts": [{"at": [2, 5], "value": 1}, {"at": [3, 5], "value": 1}, {"at": [4, 5], "trigger": "sneak"},
               {"at": [6, 5], "trigger": "enemy"},
               {"at": [10, 5], "value": 1, "spell": {"verses": ["magical:rime_ring"], "from": "feet", "at": "self"}}]}
            """),
    STEPPING_STONE("""
            {"magical_inscription": 1, "name": "Stepping Stone", "plate": "charm", "rows": ["", "",
              " >─/─┐",
              "     │",
              "o─cc─|*─o"],
             "parts": [{"at": [3, 2], "trigger": "button"}, {"at": [2, 4], "value": 1}, {"at": [3, 4], "value": 1},
               {"at": [6, 4], "value": 1, "spell": {"verses": ["magical:blink_dart"], "from": "eyes", "at": "look"}}]}
            """),
    KEPT_GLINT("""
            {"magical_inscription": 1, "name": "Kept Glint", "plate": "shaft", "rows": ["", "",
              "o─cccc─/GLINT─*─o"],
             "parts": [{"at": [2, 2], "value": 1}, {"at": [3, 2], "value": 1}, {"at": [4, 2], "value": 1}, {"at": [5, 2], "value": 1},
               {"at": [7, 2], "trigger": "button"},
               {"at": [14, 2], "value": 1, "spell": {"skill": "magical:glint"}}]}
            """);

    private final DesignText.Read read;

    Preset(String text) {
        this.read = DesignText.read(text);
    }

    public Drawing drawing() {
        return read.drawing();
    }

    /** What its own text held that could not be read: nothing, and a test says so. */
    int dropped() {
        return read.ok() ? read.dropped() : -1;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Preset byKey(String key) {
        for (Preset preset : values()) {
            if (preset.key().equals(key)) {
                return preset;
            }
        }
        return null;
    }
}
