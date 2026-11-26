package com.efkrdnz.magical.inscription.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.List;

/**
 * A design as text a person can read, edit and send to a friend.
 *
 * <pre>{@code
 * {
 *   "magical_inscription": 1,
 *   "name": "Spark Edge",
 *   "plate": "blade",
 *   "rows": [">/*", ...],
 *   "parts": [{"at": [1, 0], "trigger": "swing"}, {"at": [2, 0], "spell": {"verses": ["magical:needle"]}}]
 * }
 * }</pre>
 *
 * <p>A row is one character a cell: a space or a dot for nothing, a box-drawing line for a conduit with
 * those arms, {@code =} for a conduit that joins everything round it, a capital letter, a digit or a dash
 * for lettering, and a symbol for a part: {@code o} end, {@code c} capacitor, {@code r} resistor, {@code i}
 * inductor, {@code >} source, {@code <} exhaust, {@code +} junction, {@code @} link, {@code *} caster,
 * {@code |} gap, {@code /} contact, {@code #} a forge rune (which its part names: {@code "rune": "slash"}). A part with nothing said of it faces east with its least value. What a
 * plate has no room for and what nobody can read is dropped and counted, never smuggled in.
 */
public final class DesignText {
    public static final String KEY = "magical_inscription";
    public static final int VERSION = 1;
    public static final int MAX_CHARS = 24_000;
    private static final int MAX_PARTS_READ = 512;
    /** A conduit by its arms: east 1, south 2, west 4, north 8. */
    private static final String ARMS = "·╶╷┌╴─┐┬╵└│├┘┴┤┼";
    private static final char JOINS_ALL = '=';
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /** Why a paste was not a design. */
    public enum Problem { EMPTY, TOO_LONG, NOT_JSON, NOT_A_DESIGN, NEWER_VERSION, BAD_PLATE }

    /** A drawing and how much of the text could not be used, or a problem. */
    public record Read(Drawing drawing, int dropped, Problem problem) {
        public boolean ok() {
            return problem == null;
        }

        private static Read failed(Problem problem) {
            return new Read(null, 0, problem);
        }
    }

    private DesignText() {
    }

    public static String write(Drawing drawing) {
        Design design = drawing.design();
        PlateKind plate = design.plate();
        JsonObject root = new JsonObject();
        root.addProperty(KEY, VERSION);
        if (!drawing.name().isEmpty()) {
            root.addProperty("name", drawing.name());
        }
        root.addProperty("plate", plate.key());
        if (drawing.light() != Drawing.LIGHT) {
            root.addProperty("light", String.format("%06X", drawing.light()));
        }
        if (!drawing.flourish().isEmpty()) {
            JsonObject flourish = new JsonObject();
            flourish.addProperty("text", drawing.flourish().text());
            flourish.addProperty("edge", drawing.flourish().edge().key());
            root.add("flourish", flourish);
        }
        JsonArray rows = new JsonArray();
        JsonArray parts = new JsonArray();
        for (int y = 0; y < plate.height(); y++) {
            StringBuilder row = new StringBuilder();
            for (int x = 0; x < plate.width(); x++) {
                Mark mark = design.at(x, y);
                row.append(symbol(mark));
                JsonObject part = mark == null ? null : part(mark, x, y);
                if (part != null) {
                    parts.add(part);
                }
            }
            rows.add(row.toString().stripTrailing());
        }
        root.add("rows", rows);
        if (!parts.isEmpty()) {
            root.add("parts", parts);
        }
        return compacted(GSON.toJson(root));
    }

    /** As {@link #write} prints a design, for a file that adds its own fields to one. */
    static String pretty(JsonObject root) {
        return compacted(GSON.toJson(root));
    }

    /** Each part on one line: a list of a hundred numbers down a page is not a thing to read. */
    private static String compacted(String json) {
        return json.replaceAll("\\[\\s+(\\d+),\\s+(\\d+)\\s+]", "[$1, $2]");
    }

    private static char symbol(Mark mark) {
        if (mark == null) {
            return ' ';
        }
        return switch (mark.kind()) {
            case CONDUIT -> ARMS.charAt(mark.value());
            case LETTER -> (char) mark.value();
            default -> mark.kind().symbol();
        };
    }

    private static JsonObject part(Mark mark, int x, int y) {
        if (mark.is(MarkKind.CONDUIT)) {
            return null;
        }
        JsonObject out = new JsonObject();
        JsonArray at = new JsonArray();
        at.add(x);
        at.add(y);
        out.add("at", at);
        if (mark.facing() != Facing.EAST) {
            out.addProperty("facing", mark.facing().name().toLowerCase(java.util.Locale.ROOT));
        }
        if (mark.is(MarkKind.RUNE)) {
            String rune = RuneIndex.id(mark.value());
            if (rune != null) {
                out.addProperty("rune", rune);
            }
        } else if (mark.is(MarkKind.CONTACT)) {
            out.addProperty("trigger", mark.trigger().key());
            if (mark.flag()) {
                out.addProperty("closed", true);
            }
        } else if (!mark.is(MarkKind.LETTER) && mark.value() != mark.kind().least()) {
            out.addProperty("value", mark.value());
        }
        if (mark.spell() != null && !mark.spell().equals(Spell.NONE)) {
            out.add("spell", spell(mark.spell()));
        }
        return out.size() > 1 ? out : null;
    }

    private static JsonObject spell(Spell spell) {
        JsonObject out = new JsonObject();
        if (spell.kind() == Spell.Kind.SKILL && !spell.isEmpty()) {
            out.addProperty("skill", spell.ids().get(0));
        } else {
            JsonArray verses = new JsonArray();
            spell.ids().forEach(verses::add);
            out.add("verses", verses);
        }
        out.addProperty("from", Spell.key(spell.from()));
        out.addProperty("at", Spell.key(spell.at()));
        return out;
    }

    // ------------------------------------------------------------------ reading

    public static Read read(String text) {
        if (text == null || text.isBlank()) {
            return Read.failed(Problem.EMPTY);
        }
        if (text.length() > MAX_CHARS) {
            return Read.failed(Problem.TOO_LONG);
        }
        JsonObject root;
        try {
            JsonElement parsed = JsonParser.parseString(text);
            if (!parsed.isJsonObject()) {
                return Read.failed(Problem.NOT_JSON);
            }
            root = parsed.getAsJsonObject();
        } catch (JsonParseException | IllegalStateException | StackOverflowError e) {
            return Read.failed(Problem.NOT_JSON);
        }
        int version = number(root.get(KEY), 0);
        if (version <= 0) {
            return Read.failed(Problem.NOT_A_DESIGN);
        }
        if (version > VERSION) {
            return Read.failed(Problem.NEWER_VERSION);
        }
        PlateKind plate = PlateKind.byKey(string(root.get("plate")));
        return plate == null ? Read.failed(Problem.BAD_PLATE) : new Reader(plate).read(root);
    }

    private static final class Reader {
        private final PlateKind plate;
        private final Mark[] marks;
        private final boolean[] named;
        private int dropped;

        private Reader(PlateKind plate) {
            this.plate = plate;
            this.marks = new Mark[plate.cells()];
            this.named = new boolean[plate.cells()];
        }

        private Read read(JsonObject root) {
            rows(array(root.get("rows")));
            parts(array(root.get("parts")));
            unnamedRunes();
            Drawing drawing = new Drawing(Design.of(plate, marks), string(root.get("name")), light(string(root.get("light"))),
                    flourish(root.get("flourish")));
            return new Read(drawing, dropped, null);
        }

        private void rows(JsonArray rows) {
            for (int y = 0; y < rows.size(); y++) {
                String row = string(rows.get(y));
                for (int x = 0; x < row.length(); x++) {
                    char c = row.charAt(x);
                    if (c == ' ' || c == '.') {
                        continue;
                    }
                    Mark mark = mark(c);
                    if (mark == null || !plate.has(x, y)) {
                        dropped++;
                    } else {
                        marks[plate.cell(x, y)] = mark;
                    }
                }
            }
        }

        private static Mark mark(char c) {
            if (c == JOINS_ALL) {
                return Mark.conduit(15);
            }
            if (ARMS.indexOf(c) >= 0) {
                return Mark.conduit(ARMS.indexOf(c));
            }
            MarkKind kind = MarkKind.bySymbol(c);
            if (kind != null) {
                return Mark.of(kind, Facing.EAST, kind.least());
            }
            return Dwarfish.has(c) && !Character.isLowerCase(c) ? Mark.letter(c) : null;
        }

        private void parts(JsonArray parts) {
            for (int i = 0; i < parts.size(); i++) {
                if (i >= MAX_PARTS_READ || !parts.get(i).isJsonObject()) {
                    dropped++;
                    continue;
                }
                JsonObject part = parts.get(i).getAsJsonObject();
                JsonArray at = array(part.get("at"));
                int x = at.size() == 2 ? number(at.get(0), -1) : -1;
                int y = at.size() == 2 ? number(at.get(1), -1) : -1;
                Mark mark = plate.has(x, y) ? marks[plate.cell(x, y)] : null;
                if (mark == null || mark.is(MarkKind.CONDUIT)) {
                    dropped++;
                    continue;
                }
                marks[plate.cell(x, y)] = detailed(mark, part);
                if (mark.is(MarkKind.RUNE) && RuneIndex.of(string(part.get("rune"))) >= 0) {
                    named[plate.cell(x, y)] = true;
                }
            }
        }

        /** A rune is named by its part, never by its symbol alone: one nobody named is dropped, not guessed. */
        private void unnamedRunes() {
            for (int cell = 0; cell < marks.length; cell++) {
                if (marks[cell] != null && marks[cell].is(MarkKind.RUNE) && !named[cell]) {
                    marks[cell] = null;
                    dropped++;
                }
            }
        }

        private Mark detailed(Mark mark, JsonObject part) {
            Mark out = mark.facing(Spell.byKey(Facing.class, string(part.get("facing")), mark.facing()));
            if (mark.is(MarkKind.RUNE)) {
                int rune = RuneIndex.of(string(part.get("rune")));
                return rune < 0 ? out : out.value(rune);
            }
            if (mark.is(MarkKind.CONTACT)) {
                Trigger trigger = Trigger.byKey(string(part.get("trigger")));
                dropped += trigger == null ? 1 : 0;
                return trigger == null ? out : out.value(trigger.ordinal()).flag(truth(part.get("closed")));
            }
            if (!mark.is(MarkKind.LETTER)) {
                out = out.value(number(part.get("value"), mark.value()));
            }
            return mark.is(MarkKind.CASTER) && part.get("spell") instanceof JsonObject spell ? out.spell(spell(spell)) : out;
        }

        private static Spell spell(JsonObject spell) {
            String skill = string(spell.get("skill"));
            List<String> ids = new ArrayList<>();
            for (JsonElement verse : array(spell.get("verses"))) {
                if (ids.size() < Spell.MAX_VERSES) {
                    ids.add(string(verse));
                }
            }
            return new Spell(skill.isEmpty() ? Spell.Kind.VERSES : Spell.Kind.SKILL, skill.isEmpty() ? ids : List.of(skill),
                    Spell.byKey(Spell.From.class, string(spell.get("from")), Spell.From.PLATE),
                    Spell.byKey(Spell.At.class, string(spell.get("at")), Spell.At.LOOK));
        }
    }

    /** What is written along the edge; nothing when it is not there or is not that. */
    private static Flourish flourish(JsonElement element) {
        if (!(element instanceof JsonObject flourish)) {
            return Flourish.NONE;
        }
        return new Flourish(string(flourish.get("text")), Flourish.Edge.byKey(string(flourish.get("edge"))));
    }

    private static int light(String hex) {
        try {
            return hex.isEmpty() ? Drawing.LIGHT : Integer.parseInt(hex, 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            return Drawing.LIGHT;
        }
    }

    private static JsonArray array(JsonElement element) {
        return element instanceof JsonArray array ? array : new JsonArray();
    }

    private static String string(JsonElement element) {
        return element instanceof JsonPrimitive primitive && primitive.isString() ? primitive.getAsString() : "";
    }

    private static boolean truth(JsonElement element) {
        return element instanceof JsonPrimitive primitive && primitive.isBoolean() && primitive.getAsBoolean();
    }

    private static int number(JsonElement element, int fallback) {
        try {
            return element instanceof JsonPrimitive primitive && primitive.isNumber() ? primitive.getAsInt() : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
