package com.efkrdnz.magical.inscription;

import java.nio.file.Files;
import java.nio.file.Path;

/** The project's own folder, which is above where the tests are run from. */
final class Project {
    private Project() {
    }

    static Path at(String path) {
        for (Path at = Path.of("").toAbsolutePath(); at != null; at = at.getParent()) {
            if (Files.isDirectory(at.resolve("src/main/java"))) {
                return at.resolve(path);
            }
        }
        throw new AssertionError("no src/main/java above " + Path.of("").toAbsolutePath());
    }
}
