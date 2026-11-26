package com.efkrdnz.magical.inscription.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A design kept as a file: the share text of {@link DesignText} with a line on what it does and a few
 * tags. Anything else a file holds is the reader's business and is passed over, as the share text
 * passes over what it does not know.
 */
public final class DesignFile {
    public static final int MAX_ABOUT = 96;
    public static final int MAX_TAGS = 8;
    public static final int MAX_TAG = 24;
    public static final int MAX_FILE_NAME = 48;
    private static final String FALLBACK_NAME = "design";
    /** What Windows takes for a device whatever follows the dot. */
    private static final java.util.regex.Pattern RESERVED = java.util.regex.Pattern.compile("con|prn|aux|nul|com[0-9]|lpt[0-9]");

    /** One design and what is said of it. {@code key} is what it is called by: its file, or its data id. */
    public record Entry(String key, Drawing drawing, String about, List<String> tags) {
        public Entry {
            key = key == null ? "" : key;
            about = DesignFile.about(about);
            tags = tags == null ? List.of() : List.copyOf(tags);
        }

        public PlateKind plate() {
            return drawing.design().plate();
        }

        public String name() {
            return drawing.name().isEmpty() ? key : drawing.name();
        }
    }

    /** What reading a file came to: an entry and how much of it was dropped, or why there is none. */
    public record Read(Entry entry, int dropped, DesignText.Problem problem) {
        public boolean ok() {
            return problem == null;
        }

        static Read failed(DesignText.Problem problem) {
            return new Read(null, 0, problem);
        }
    }

    private DesignFile() {
    }

    public static Read read(String key, String text) {
        DesignText.Read design = DesignText.read(text);
        if (!design.ok()) {
            return Read.failed(design.problem());
        }
        JsonObject root = JsonParser.parseString(text).getAsJsonObject();
        JsonElement about = root.get("about");
        String said = about != null && about.isJsonPrimitive() ? about.getAsString() : "";
        return new Read(new Entry(key, design.drawing(), said, tags(root.get("tags"))), design.dropped(), null);
    }

    /** The share text, with {@code about} and {@code tags} after the name. */
    public static String write(Entry entry) {
        JsonObject design;
        try {
            design = JsonParser.parseString(DesignText.write(entry.drawing())).getAsJsonObject();
        } catch (JsonParseException | IllegalStateException e) {
            throw new IllegalStateException("the share text did not read back", e);
        }
        JsonObject root = new JsonObject();
        boolean said = false;
        for (Map.Entry<String, JsonElement> field : design.entrySet()) {
            root.add(field.getKey(), field.getValue());
            boolean after = field.getKey().equals("name") || !design.has("name") && field.getKey().equals(DesignText.KEY);
            if (after && !said) {
                said = true;
                if (!entry.about().isEmpty()) {
                    root.addProperty("about", entry.about());
                }
                if (!entry.tags().isEmpty()) {
                    JsonArray tags = new JsonArray();
                    entry.tags().forEach(tags::add);
                    root.add("tags", tags);
                }
            }
        }
        return DesignText.pretty(root);
    }

    /** One line, no longer than {@link #MAX_ABOUT}: what a list has room for. */
    public static String about(String raw) {
        if (raw == null) {
            return "";
        }
        String line = raw.replaceAll("\\p{Cntrl}", " ").replaceAll("\\s+", " ").strip();
        return line.length() > MAX_ABOUT ? line.substring(0, MAX_ABOUT).stripTrailing() : line;
    }

    /** Lower case letters, digits and dashes; a tag that is left with nothing is no tag, and none twice. */
    public static List<String> tags(JsonElement raw) {
        List<String> out = new ArrayList<>();
        if (raw == null || !raw.isJsonArray()) {
            return out;
        }
        for (JsonElement element : raw.getAsJsonArray()) {
            if (out.size() >= MAX_TAGS) {
                break;
            }
            String tag = element.isJsonPrimitive() ? tag(element.getAsString()) : "";
            if (!tag.isEmpty() && !out.contains(tag)) {
                out.add(tag);
            }
        }
        return out;
    }

    static String tag(String raw) {
        String tag = raw.toLowerCase(Locale.ROOT).replaceAll("[\\s_]+", "-").replaceAll("[^a-z0-9-]", "")
                .replaceAll("-{2,}", "-").replaceAll("^-|-$", "");
        return tag.length() > MAX_TAG ? tag.substring(0, MAX_TAG).replaceAll("-$", "") : tag;
    }

    /** A name a file can have on any system: what a design is called, made safe, without {@code .json}. */
    public static String fileName(String name) {
        String safe = name == null ? "" : name.toLowerCase(Locale.ROOT).replaceAll("[\\s.]+", "_")
                .replaceAll("[^a-z0-9_-]", "").replaceAll("_{2,}", "_").replaceAll("^[_-]+|[_-]+$", "");
        if (safe.length() > MAX_FILE_NAME) {
            safe = safe.substring(0, MAX_FILE_NAME).replaceAll("[_-]+$", "");
        }
        if (safe.isEmpty()) {
            return FALLBACK_NAME;
        }
        return RESERVED.matcher(safe).matches() ? "_" + safe : safe;
    }
}
