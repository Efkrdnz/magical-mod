package com.efkrdnz.magical.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.Direction;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class VeilFacesTest {
    @Test
    void everyFaceIsSpannedByTwoAxesAcrossItsNormal() {
        for (Direction face : Direction.values()) {
            Direction u = VeilFaces.uAxis(face);
            Direction v = VeilFaces.vAxis(face);
            assertNotEquals(face.getAxis(), u.getAxis(), face + " u runs along its own normal");
            assertNotEquals(face.getAxis(), v.getAxis(), face + " v runs along its own normal");
            assertNotEquals(u.getAxis(), v.getAxis(), face + " u and v are the same axis");
            assertEquals(Direction.AxisDirection.POSITIVE, u.getAxisDirection());
            assertEquals(Direction.AxisDirection.POSITIVE, v.getAxisDirection());
        }
    }

    @Test
    void everyCornerLiesOnItsOwnSideOfTheCube() {
        for (Direction face : Direction.values()) {
            float plane = face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1.0F : 0.0F;
            Set<String> corners = new HashSet<>();
            for (int i = 0; i < 4; i++) {
                Vector3f corner = VeilFaces.corner(face, i);
                assertEquals(plane, component(corner, face.getAxis()), 1.0E-6F, face + " corner " + i + " is off its plane");
                corners.add(corner.x + "," + corner.y + "," + corner.z);
            }
            assertEquals(4, corners.size(), face + " repeats a corner");
        }
    }

    @Test
    void theCornerUvIsWhereTheCornerSitsOnTheFace() {
        for (Direction face : Direction.values()) {
            for (int i = 0; i < 4; i++) {
                Vector3f corner = VeilFaces.corner(face, i);
                assertEquals(VeilFaces.cornerU(i), component(corner, VeilFaces.uAxis(face).getAxis()), 1.0E-6F);
                assertEquals(VeilFaces.cornerV(i), component(corner, VeilFaces.vAxis(face).getAxis()), 1.0E-6F);
            }
        }
    }

    @Test
    void everyFaceWindsCounterClockwiseSeenFromOutside() {
        for (Direction face : Direction.values()) {
            Vector3f a = VeilFaces.corner(face, VeilFaces.drawOrder(face, 0));
            Vector3f b = VeilFaces.corner(face, VeilFaces.drawOrder(face, 1));
            Vector3f c = VeilFaces.corner(face, VeilFaces.drawOrder(face, 2));
            Vector3f winding = new Vector3f(b).sub(a).cross(new Vector3f(c).sub(a));
            Vector3f outward = new Vector3f(face.getStepX(), face.getStepY(), face.getStepZ());
            assertTrue(winding.dot(outward) > 0.0F, face + " winds into the cube, so culling would drop its front");
        }
    }

    @Test
    void theDrawOrderVisitsEveryCornerOnce() {
        for (Direction face : Direction.values()) {
            Set<Integer> seen = new HashSet<>();
            for (int n = 0; n < 4; n++) {
                seen.add(VeilFaces.drawOrder(face, n));
            }
            assertEquals(Set.of(0, 1, 2, 3), seen, face.toString());
        }
    }

    @Test
    void theEdgeMaskKeepsOneBitPerOpenEdge() {
        assertEquals(0, VeilFaces.edgeMask(false, false, false, false));
        assertEquals(1, VeilFaces.edgeMask(true, false, false, false));
        assertEquals(2, VeilFaces.edgeMask(false, true, false, false));
        assertEquals(4, VeilFaces.edgeMask(false, false, true, false));
        assertEquals(8, VeilFaces.edgeMask(false, false, false, true));
        assertEquals(15, VeilFaces.edgeMask(true, true, true, true));
    }

    @Test
    void theNormalSurvivesTheTripThroughAColourByte() {
        for (Direction face : Direction.values()) {
            int[] rgb = VeilFaces.encodeNormal(face);
            assertEquals(face.getStepX(), Math.round(rgb[0] / 255.0F * 2.0F - 1.0F));
            assertEquals(face.getStepY(), Math.round(rgb[1] / 255.0F * 2.0F - 1.0F));
            assertEquals(face.getStepZ(), Math.round(rgb[2] / 255.0F * 2.0F - 1.0F));
        }
    }

    @Test
    void theShaderDeclaresEveryUniformTheRenderTypeSets() throws IOException {
        JsonObject program = json("assets/magical/shaders/core/rendertype_nebula_veil.json");
        Set<String> declared = new HashSet<>();
        for (JsonElement uniform : program.getAsJsonArray("uniforms")) {
            declared.add(uniform.getAsJsonObject().get("name").getAsString());
        }
        for (String name : new String[] {"ScreenSize", "VeilFocus", "VeilTime", "FogStart", "FogEnd", "FogColor", "FogShape"}) {
            assertTrue(declared.contains(name), "rendertype_nebula_veil.json does not declare " + name);
        }
        String fragment = text("assets/magical/shaders/core/rendertype_nebula_veil.fsh");
        assertTrue(fragment.contains("PERIOD = " + (int) VeilFaces.PERIOD + ".0"), "the shader's noise period is not VeilFaces.PERIOD");
        assertTrue(fragment.contains("TIME_WRAP = " + VeilFaces.TIME_WRAP + ".0"), "the shader's clock wrap is not VeilFaces.TIME_WRAP");
        assertTrue(fragment.contains("BEAT = 80.0") && VeilFaces.TIME_WRAP % 80L == 0L, "the heartbeat does not divide the clock wrap");
        assertTrue(fragment.contains("gl_FragCoord") && !fragment.contains("VeilCamera"),
                "the nebula is read off the screen, as the End portal is, not pinned to the world");
    }

    @Test
    void theBlockShipsItsAssets() throws IOException {
        assertNotNull(json("assets/magical/blockstates/nebula_veil.json"));
        assertNotNull(json("assets/magical/models/block/nebula_veil.json"));
        assertNotNull(json("assets/magical/items/nebula_veil.json"));
        assertNotNull(json("data/magical/loot_table/blocks/nebula_veil.json"));
        assertNotNull(stream("assets/magical/textures/block/nebula_veil.png"));
        assertTrue(text("data/minecraft/tags/block/mineable/pickaxe.json").contains("\"magical:nebula_veil\""), "no pickaxe tag");
        assertTrue(text("assets/magical/lang/en_us.json").contains("\"block.magical.nebula_veil\""), "no name");
    }

    private static float component(Vector3f vector, Direction.Axis axis) {
        return switch (axis) {
            case X -> vector.x;
            case Y -> vector.y;
            case Z -> vector.z;
        };
    }

    private static InputStream stream(String path) {
        // Through the class, not its loader: the loader finds vanilla's own copy of a shared tag first.
        return VeilFacesTest.class.getResourceAsStream("/" + path);
    }

    private static String text(String path) throws IOException {
        try (InputStream in = stream(path)) {
            assertNotNull(in, path + " is missing");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static JsonObject json(String path) throws IOException {
        try (InputStream in = stream(path)) {
            assertNotNull(in, path + " is missing");
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
