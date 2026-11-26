package com.efkrdnz.magical.inscription.core;

import java.util.List;
import java.util.Locale;

/** What a caster casts: a line of verses or one skill, where it comes out, and what it is thrown at. */
public record Spell(Kind kind, List<String> ids, From from, At at) {
    public static final int MAX_VERSES = 6;
    public static final int MAX_ID_LENGTH = 80;
    public static final Spell NONE = new Spell(Kind.VERSES, List.of(), From.PLATE, At.LOOK);

    public enum Kind { VERSES, SKILL }

    public enum From { PLATE, EYES, FEET }

    public enum At { LOOK, STRUCK, STRIKER, SELF, NEAREST, UP, TRAVEL }

    public Spell {
        kind = kind == null ? Kind.VERSES : kind;
        from = from == null ? From.PLATE : from;
        at = at == null ? At.LOOK : at;
        ids = ids == null ? List.of() : ids.stream()
                .filter(id -> id != null && !id.isBlank() && id.length() <= MAX_ID_LENGTH)
                .limit(kind == Kind.SKILL ? 1 : MAX_VERSES).toList();
    }

    public static Spell verses(String... ids) {
        return new Spell(Kind.VERSES, List.of(ids), From.PLATE, At.LOOK);
    }

    public static Spell skill(String id) {
        return new Spell(Kind.SKILL, List.of(id), From.EYES, At.LOOK);
    }

    public boolean isEmpty() {
        return ids.isEmpty();
    }

    public Spell with(From next) {
        return new Spell(kind, ids, next, at);
    }

    public Spell with(At next) {
        return new Spell(kind, ids, from, next);
    }

    public Spell withIds(Kind nextKind, List<String> next) {
        return new Spell(nextKind, next, from, at);
    }

    public static String key(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }

    /** The constant of this key, or {@code fallback}. */
    public static <E extends Enum<E>> E byKey(Class<E> type, String key, E fallback) {
        for (E value : type.getEnumConstants()) {
            if (key(value).equals(key)) {
                return value;
            }
        }
        return fallback;
    }
}
