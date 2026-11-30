package com.efkrdnz.magical.client.renderer.golem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.client.model.geo.GeoModel;
import com.efkrdnz.magical.client.model.geo.GeoModelParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/**
 * The placeholder golem is the contract the real model copies, so it is held to it: it parses, it has
 * every bone the renderer moves, it stands on y 0 and faces -Z, and its glow layer is clear wherever
 * it does not glow (the eyes render type blends rather than adds, so an opaque dark pixel would paint
 * the body black). The pose is pinned too: arms over the head at the height of a slam and down in the
 * ground at its end, a cast reaching forward, and walking legs that swing against each other.
 */
class GolemAssetsTest {
    private static final String MODEL = "/assets/magical/models/entity/golem/golem.geo.json";
    private static final String TEXTURE = "/assets/magical/textures/entity/golem/golem.png";
    private static final String GLOW = "/assets/magical/textures/entity/golem/golem_glow.png";
    private static final String[] BONES = {GolemRenderer.BODY, GolemRenderer.HEAD, GolemRenderer.ARM_LEFT, GolemRenderer.ARM_RIGHT,
            GolemRenderer.LEG_LEFT, GolemRenderer.LEG_RIGHT, GolemRenderer.CORE};

    @Test
    void thePlaceholderHasEveryBoneTheRendererMoves() throws IOException {
        GeoModel model = GeoModelParser.parse(text(MODEL));
        for (String bone : BONES) {
            assertNotNull(model.bone(bone), "the placeholder golem has no " + bone);
        }
        float lowest = Float.MAX_VALUE;
        float highest = -Float.MAX_VALUE;
        for (GeoModel.Bone bone : model.bones()) {
            for (GeoModel.Cube cube : bone.cubes()) {
                lowest = Math.min(lowest, cube.origin()[1]);
                highest = Math.max(highest, cube.origin()[1] + cube.size()[1]);
            }
        }
        assertEquals(0.0F, lowest, "the feet stand on y 0");
        // The entity is 2.7 blocks tall at rank 1: the model must not stand out of its own box.
        assertTrue(highest <= 2.7F * 16.0F, "the placeholder is taller than its hit box: " + highest);
    }

    @Test
    void theGlowIsClearWhereItDoesNotGlowAndLitWhereItDoes() throws IOException {
        BufferedImage glow = image(GLOW);
        BufferedImage body = image(TEXTURE);
        assertEquals(body.getWidth(), glow.getWidth());
        int lit = 0;
        for (int y = 0; y < glow.getHeight(); y++) {
            for (int x = 0; x < glow.getWidth(); x++) {
                int argb = glow.getRGB(x, y);
                if (argb >>> 24 == 0) {
                    continue;
                }
                int brightness = ((argb >> 16) & 0xFF) + ((argb >> 8) & 0xFF) + (argb & 0xFF);
                assertTrue(brightness > 600, "an opaque dark pixel in the glow at " + x + "," + y);
                lit++;
            }
        }
        assertTrue(lit > 20, "the glow lights almost nothing");
    }

    @Test
    void theBodyIsGreyscaleSoTheTintIsTheOnlyHue() throws IOException {
        BufferedImage body = image(TEXTURE);
        for (int y = 0; y < body.getHeight(); y++) {
            for (int x = 0; x < body.getWidth(); x++) {
                int argb = body.getRGB(x, y);
                int r = (argb >> 16) & 0xFF;
                int g = (argb >> 8) & 0xFF;
                int b = argb & 0xFF;
                assertTrue(r == g && g == b, "a coloured pixel in the body at " + x + "," + y);
            }
        }
    }

    @Test
    void aSlamRaisesTheArmsAndBringsThemDown() {
        GolemPose pose = new GolemPose();
        pose.set(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F - GolemPose.STRIKE, 0.0F);
        assertEquals(GolemPose.RAISED, pose.armRightX, 1.0E-5F);
        assertEquals(pose.armRightX, pose.armLeftX, 1.0E-6F);
        assertEquals(1.0F, pose.glow, 1.0E-6F);
        pose.set(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F);
        assertEquals(GolemPose.STRUCK, pose.armRightX, 1.0E-5F);
        assertEquals(GolemPose.LUNGE, pose.bodyX, 1.0E-5F);
    }

    @Test
    void aCastReachesForwardAndAWalkSwingsTheLegsApart() {
        GolemPose pose = new GolemPose();
        pose.set(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F);
        assertEquals(GolemPose.REACH, pose.armRightX, 1.0E-5F);
        assertTrue(pose.armRightZ > 0.0F && pose.armLeftZ < 0.0F);
        pose.set(0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        assertEquals(-pose.legLeftX, pose.legRightX, 1.0E-6F);
        assertTrue(Math.abs(pose.legRightX) > 0.5F);
        pose.set(0.0F, 0.0F, 0.0F, 0.0F, GolemPose.BLOW_PEAK, 0.0F, 0.0F, 0.0F);
        assertEquals(GolemPose.BLOW_HIGH, pose.armRightX, 1.0E-5F);
        pose.set(0.0F, 0.0F, 30.0F, -20.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        assertEquals(Math.toRadians(30.0D), pose.headY, 1.0E-5D);
    }

    @Test
    void aTitanIsPaintedBodyArmsAndLegsInItsAttributes() {
        assertEquals(0, GolemRenderer.regionOf(GolemRenderer.ARM_LEFT, 1));
        assertEquals(1, GolemRenderer.regionOf(GolemRenderer.ARM_RIGHT, 2));
        assertEquals(0, GolemRenderer.regionOf(GolemRenderer.LEG_LEFT, 2));
        assertEquals(2, GolemRenderer.regionOf(GolemRenderer.LEG_LEFT, 3));
        assertEquals(0, GolemRenderer.regionOf(GolemRenderer.HEAD, 3));
        assertEquals(0, GolemRenderer.regionOf("antler", 3), "a bone the code does not know is the body's");
    }

    private static String text(String path) throws IOException {
        try (InputStream in = GolemAssetsTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static BufferedImage image(String path) throws IOException {
        try (InputStream in = GolemAssetsTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            return ImageIO.read(in);
        }
    }
}
