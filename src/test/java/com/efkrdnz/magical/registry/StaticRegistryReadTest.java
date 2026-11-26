package com.efkrdnz.magical.registry;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * No static field may read one of the mod's registry holders as it is initialised. An
 * {@code @EventBusSubscriber} class is loaded while the mod is constructed, before any registry is
 * bound, so a field like {@code static final X = new TintedParticleOptions(MagicalParticles.SHARD.get(), ...)}
 * throws there and the mod does not load at all - on the client only, where no game test reaches.
 * Read the holder where it is used, or behind a lambda.
 */
class StaticRegistryReadTest {
    private static final String SOURCE = "src/main/java/com/efkrdnz/magical";
    private static final int MAX_DEPTH_TO_PROJECT_ROOT = 6;
    private static final Pattern BLOCK_COMMENT = Pattern.compile("/\\*.*?\\*/", Pattern.DOTALL);
    private static final Pattern LINE_COMMENT = Pattern.compile("//[^\\n]*");
    /** A static field and its initialiser, up to the semicolon that ends it. */
    private static final Pattern STATIC_FIELD = Pattern.compile("\\bstatic\\s+(?:final\\s+)?[\\w<>\\[\\],.? ]+?\\s+\\w+\\s*=([^;]*);");
    private static final Pattern HOLDER_READ = Pattern.compile("\\bMagical\\w*\\.[A-Z][A-Z0-9_]*\\.get\\(\\)");

    @Test
    void noStaticFieldReadsARegistryHolderAsItIsInitialised() throws IOException {
        List<String> found = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root())) {
            for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                String source = Files.readString(file, StandardCharsets.UTF_8);
                String code = LINE_COMMENT.matcher(BLOCK_COMMENT.matcher(source).replaceAll("")).replaceAll("");
                Matcher field = STATIC_FIELD.matcher(code);
                while (field.find()) {
                    String initialiser = field.group(1);
                    if (initialiser.contains("->") || initialiser.contains("::")) {
                        continue;
                    }
                    if (HOLDER_READ.matcher(initialiser).find()) {
                        found.add(file.getFileName() + ": " + field.group().replaceAll("\\s+", " "));
                    }
                }
            }
        }
        assertTrue(found.isEmpty(), "static fields read a registry holder at class load: " + found);
    }

    @Test
    void thePatternCatchesTheCaseThatOnceKeptTheModFromLoading() {
        Matcher field = STATIC_FIELD.matcher(
                "private static final ParticleOptions FROST = new TintedParticleOptions(MagicalParticles.SHARD.get(), 0xBFE6FF, 1.0F);");
        assertTrue(field.find() && HOLDER_READ.matcher(field.group(1)).find());
    }

    private static Path root() {
        Path at = Path.of("").toAbsolutePath();
        for (int up = 0; at != null && up < MAX_DEPTH_TO_PROJECT_ROOT; up++, at = at.getParent()) {
            Path source = at.resolve(SOURCE);
            if (Files.isDirectory(source)) {
                return source;
            }
        }
        throw new AssertionError("could not find " + SOURCE + " above " + Path.of("").toAbsolutePath());
    }
}
