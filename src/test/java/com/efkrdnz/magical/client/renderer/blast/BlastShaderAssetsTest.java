package com.efkrdnz.magical.client.renderer.blast;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * A uniform a program does not declare is set to nothing without a word, and a kind the renderer
 * writes that the shader has no branch for draws as whatever its last branch is - so the files are
 * read against each other.
 */
class BlastShaderAssetsTest {
    private static final String CORE = "/assets/magical/shaders/core/rendertype_";

    @Test
    void everyUniformEachBlastShaderReadsIsDeclared() throws IOException {
        for (String name : new String[] {"blast_glow", "blast_smoke", "blast_shock"}) {
            JsonObject json = JsonParser.parseString(read(CORE + name + ".json")).getAsJsonObject();
            Set<String> declared = new HashSet<>();
            for (JsonElement uniform : json.getAsJsonArray("uniforms")) {
                declared.add(uniform.getAsJsonObject().get("name").getAsString());
            }
            for (JsonElement sampler : json.getAsJsonArray("samplers")) {
                declared.add(sampler.getAsJsonObject().get("name").getAsString());
            }
            for (String file : new String[] {CORE + name + ".vsh", CORE + name + ".fsh"}) {
                Matcher matcher = Pattern.compile("uniform\\s+\\w+\\s+(\\w+)\\s*;").matcher(read(file));
                while (matcher.find()) {
                    assertTrue(declared.contains(matcher.group(1)), file + " reads " + matcher.group(1) + ", which the program does not declare");
                }
            }
        }
        JsonObject shock = JsonParser.parseString(read(CORE + "blast_shock.json")).getAsJsonObject();
        String names = shock.toString();
        for (String uniform : new String[] {"BlastMode", "BlastTime", "BlastA", "BlastB", "ScreenSize"}) {
            assertTrue(names.contains("\"" + uniform + "\""), "BlastShock sets " + uniform);
        }
    }

    @Test
    void theShadersHaveABranchForEveryKindTheRendererWrites() throws IOException {
        String glow = read(CORE + "blast_glow.fsh");
        int highest = Math.max(Math.max(MagicExplosionRenderer.PILLAR, MagicExplosionRenderer.RUNES), MagicExplosionRenderer.RAY);
        for (int kind = 0; kind < highest; kind++) {
            assertTrue(glow.contains("b.kind < " + kind + ".5"), "the glow shader has no branch for kind " + kind);
        }
        String smoke = read(CORE + "blast_smoke.fsh");
        for (int kind = 0; kind < MagicExplosionRenderer.STEM; kind++) {
            assertTrue(smoke.contains("b.kind < " + kind + ".5"), "the smoke shader has no branch for kind " + kind);
        }
        assertNotNull(BlastShaderAssetsTest.class.getResourceAsStream("/assets/magical/shaders/include/blast.glsl"));
    }

    private static String read(String path) throws IOException {
        try (InputStream in = BlastShaderAssetsTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
