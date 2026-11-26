package com.efkrdnz.magical.inscription.core;

import java.util.List;

/** Words to be found by key. An argument is a phrase, a number or a string that is shown as it is. */
public record Phrase(String key, List<Object> args) {
    public static Phrase of(String key, Object... args) {
        return new Phrase(key, List.of(args));
    }
}
