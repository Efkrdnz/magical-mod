package com.efkrdnz.magical.inscription.examples;

import com.efkrdnz.magical.inscription.core.DesignFile;
import com.efkrdnz.magical.inscription.core.DesignText;
import com.efkrdnz.magical.inscription.core.Examples;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The shipped examples as each side holds them: what the server read out of its data packs, and what
 * it last sent this client. A list on screen reads the client's copy, and the integrated server's own
 * copy before the first one arrives.
 */
public final class ExampleShelf {
    public static final int MAX = 512;
    public static final int MAX_KEY = 64;

    /** One example and the text it was read from, which is what goes over the wire. */
    public record Shelved(DesignFile.Entry entry, String text) {
        public String key() {
            return entry.key();
        }
    }

    private static volatile List<Shelved> server = List.of();
    private static volatile List<Shelved> client = List.of();
    private static volatile int clientVersion;

    private ExampleShelf() {
    }

    public static List<Shelved> server() {
        return server;
    }

    public static List<Shelved> client() {
        return client;
    }

    /** What a screen or the creative tab shows: the client's copy, or the server's in single player. */
    public static List<Shelved> shown() {
        List<Shelved> held = client;
        return held.isEmpty() ? server : held;
    }

    /** Bumped each time the client's copy changes, so a list can tell it is stale. */
    public static int clientVersion() {
        return clientVersion;
    }

    public static void setServer(Map<String, String> texts) {
        server = shelve(texts);
    }

    public static void setClient(Map<String, String> texts) {
        client = shelve(texts);
        clientVersion++;
    }

    public static Optional<Shelved> find(List<Shelved> shelf, String key) {
        return shelf.stream().filter(shelved -> shelved.key().equals(key)).findFirst();
    }

    /** Every text that reads as a design, at most {@link #MAX} of them, in {@link Examples#ORDER}. */
    static List<Shelved> shelve(Map<String, String> texts) {
        List<Shelved> out = new ArrayList<>();
        for (Map.Entry<String, String> each : texts.entrySet()) {
            String key = each.getKey();
            String text = each.getValue();
            if (out.size() >= MAX || key == null || key.isEmpty() || key.length() > MAX_KEY || text == null
                    || text.length() > DesignText.MAX_CHARS) {
                continue;
            }
            DesignFile.Read read = DesignFile.read(key, text);
            if (read.ok()) {
                out.add(new Shelved(read.entry(), text));
            }
        }
        out.sort((a, b) -> Examples.ORDER.compare(a.entry(), b.entry()));
        return List.copyOf(out);
    }
}
