package com.efkrdnz.magical.client.fx.primordial;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.hud.MagicalClientConfig;
import com.efkrdnz.magical.client.renderer.iris.IrisCompat;
import com.efkrdnz.magical.client.renderer.primordial.PrimordialCasts;
import com.efkrdnz.magical.client.renderer.primordial.PrimordialDepth;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.PrimordialRules;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * The Primordials on the screen. At the start of each frame every live cast adds what it wants to a
 * {@link ScreenMix} (read off synced state and the eye, nothing sent for it); the camera, the field of
 * view, the fog and the master volume take their share as the frame is set up, and once the world is
 * drawn {@link #process} runs the post pass (post_effect/primordial.json) over it, from a hook in
 * GameRenderer right where vanilla runs its own. The pass is skipped while every effect is zero.
 *
 * <p>Under an Iris shader pack the pass is not run, because the pack owns the frame; the tint, the
 * dark and the flash fall back to plain quads over the screen instead.
 */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class PrimordialScreen {
    private static final ResourceLocation CHAIN = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "primordial");
    private static final ScreenMix MIX = new ScreenMix();
    private static final Matrix4f PROJECTION = new Matrix4f();
    private static final Matrix4f VIEW = new Matrix4f();
    private static Vec3 camera = Vec3.ZERO;
    private static boolean matrices;
    private static float ducked = 1.0F;
    private static float clock;

    private PrimordialScreen() {}

    @SubscribeEvent
    public static void frame(RenderFrameEvent.Pre event) {
        MIX.reset();
        matrices = false;
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        float strength = MagicalClientConfig.primordialScreen();
        if (player != null && minecraft.level != null && strength > 0.0F && PrimordialCasts.any()) {
            float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
            Vec3 eye = player.getEyePosition(partial);
            for (PrimordialEntity cast : PrimordialCasts.live()) {
                if (cast.kind() == PrimordialRules.Kind.DOOM) {
                    DoomScreen.contribute(cast, partial, player, eye, MIX);
                } else if (cast.kind() == PrimordialRules.Kind.DAWN) {
                    DawnScreen.contribute(cast, partial, player, eye, MIX);
                } else if (cast.kind() == PrimordialRules.Kind.SUNDER) {
                    SunderScreen.contribute(cast, partial, player, eye, MIX);
                } else if (cast.kind() == PrimordialRules.Kind.GENESIS) {
                    GenesisScreen.contribute(cast, partial, player, eye, MIX);
                } else if (cast.kind() == PrimordialRules.Kind.THE_DEEP) {
                    DeepScreen.contribute(cast, partial, player, eye, MIX);
                } else if (cast.kind() == PrimordialRules.Kind.BEFORE) {
                    BeforeScreen.contribute(cast, partial, player, eye, MIX);
                }
            }
            MIX.scale(strength);
            if (MagicalClientConfig.current().reducedMotion()) {
                MIX.calm();
            }
            clock = (minecraft.level.getGameTime() % 24000L) + partial;
        }
        duck(minecraft);
    }

    @SubscribeEvent
    public static void stage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS) {
            return;
        }
        PROJECTION.set(event.getProjectionMatrix());
        VIEW.set(event.getModelViewMatrix());
        camera = event.getCamera().getPosition();
        matrices = true;
    }

    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles event) {
        if (MIX.roll != 0.0F) {
            event.setRoll(event.getRoll() + MIX.roll);
        }
        float shake = MIX.shake;
        if (shake <= 0.0F) {
            return;
        }
        float t = clock;
        float yaw = Mth.sin(t * 1.93F) + 0.6F * Mth.sin(t * 4.71F + 1.3F) + 0.3F * Mth.sin(t * 9.17F + 0.4F);
        float pitch = Mth.sin(t * 2.37F + 0.7F) + 0.6F * Mth.sin(t * 5.53F + 2.1F) + 0.3F * Mth.sin(t * 11.3F);
        float roll = Mth.sin(t * 1.61F + 2.4F) + 0.5F * Mth.sin(t * 6.07F);
        event.setYaw(event.getYaw() + yaw * shake * 0.55F);
        event.setPitch(event.getPitch() + pitch * shake * 0.4F);
        event.setRoll(event.getRoll() + roll * shake * 0.8F);
    }

    @SubscribeEvent
    public static void fov(ViewportEvent.ComputeFov event) {
        if (MIX.fovKick > 0.0F) {
            event.setFOV(event.getFOV() * (1.0F + MIX.fovKick));
        }
    }

    @SubscribeEvent
    public static void fog(ViewportEvent.ComputeFogColor event) {
        float a = Mth.clamp(MIX.fogAmount, 0.0F, 1.0F);
        if (a <= 0.0F) {
            return;
        }
        event.setRed(Mth.lerp(a, event.getRed(), MIX.fogR));
        event.setGreen(Mth.lerp(a, event.getGreen(), MIX.fogG));
        event.setBlue(Mth.lerp(a, event.getBlue(), MIX.fogB));
    }

    /** Pulls the fog in round an eye under water: the Deep's sea is seen only a little way through. */
    @SubscribeEvent
    public static void fogDistance(ViewportEvent.RenderFog event) {
        if (MIX.fogFar >= ScreenMix.NO_FOG) {
            return;
        }
        event.setNearPlaneDistance(Math.min(event.getNearPlaneDistance(), MIX.fogFar * 0.05F));
        event.setFarPlaneDistance(Math.min(event.getFarPlaneDistance(), MIX.fogFar));
        event.setCanceled(true);
    }

    /** Runs the pass over the finished world; called from the GameRenderer hook. */
    public static void process(GraphicsResourceAllocator pool) {
        if (MIX.imageIdle() || IrisCompat.isShaderPackInUse()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        PrimordialDepth.registerForPost();
        PostChain chain = minecraft.getShaderManager().getPostChain(CHAIN, LevelTargetBundle.MAIN_TARGETS);
        if (chain == null) {
            return;
        }
        chain.setUniform("Time", clock);
        chain.setUniform("Desaturate", MIX.desaturate);
        chain.setUniform("TintR", MIX.tintR);
        chain.setUniform("TintG", MIX.tintG);
        chain.setUniform("TintB", MIX.tintB);
        chain.setUniform("TintAmount", MIX.tintAmount);
        chain.setUniform("Vignette", MIX.vignette);
        chain.setUniform("Chroma", MIX.chroma);
        chain.setUniform("Invert", MIX.invert);
        chain.setUniform("Whiteout", MIX.whiteout);
        chain.setUniform("Grain", MIX.grain);
        chain.setUniform("Glitch", MIX.glitch);
        chain.setUniform("Tear", MIX.tear);
        chain.setUniform("Wobble", MIX.wobble);
        chain.setUniform("Darken", MIX.darken);
        chain.setUniform("EdgeBurn", MIX.edgeBurn);
        chain.setUniform("EdgeRot", MIX.edgeRot);
        chain.setUniform("Haze", MIX.haze);
        chain.setUniform("Caustics", MIX.caustics);
        lens(chain);
        flare(chain);
        colourStop(chain, minecraft);
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.resetTextureMatrix();
        chain.process(minecraft.getMainRenderTarget(), pool);
        minecraft.getMainRenderTarget().bindWrite(true);
    }

    /** Puts the lens where the star that looms largest is on the screen, at its size there. */
    private static void lens(PostChain chain) {
        float strength = 0.0F;
        float[] at = MIX.lensAt == null || MIX.lensStrength <= 0.0F ? null : project(MIX.lensAt);
        if (at != null) {
            chain.setUniform("LensX", at[0]);
            chain.setUniform("LensY", at[1]);
            chain.setUniform("LensRadius", (float) (MIX.lensRadius / at[2] * PROJECTION.m11() * 0.5D));
            strength = MIX.lensStrength;
        }
        chain.setUniform("LensStrength", strength);
    }

    /** Puts the flare where its light is on the screen. */
    private static void flare(PostChain chain) {
        float strength = 0.0F;
        float[] at = MIX.flareAt == null || MIX.flareStrength <= 0.0F ? null : project(MIX.flareAt);
        if (at != null) {
            chain.setUniform("FlareX", at[0]);
            chain.setUniform("FlareY", at[1]);
            strength = MIX.flareStrength;
        }
        chain.setUniform("FlareStrength", strength);
    }

    /**
     * Hands the post pass Before's dome in view space, with what it needs to turn a depth back into a
     * point: the projection's two scales and the depth range.
     */
    private static void colourStop(PostChain chain, Minecraft minecraft) {
        float strength = 0.0F;
        if (MIX.stopAt != null && MIX.stopStrength > 0.0F && matrices && PrimordialDepth.valid()) {
            Vec3 rel = MIX.stopAt.subtract(camera);
            Vector3f centre = VIEW.transformPosition(new Vector3f((float) rel.x, (float) rel.y, (float) rel.z));
            Vector3f up = VIEW.transformDirection(new Vector3f(0.0F, 1.0F, 0.0F));
            chain.setUniform("StopX", centre.x);
            chain.setUniform("StopY", centre.y);
            chain.setUniform("StopZ", centre.z);
            chain.setUniform("StopUpX", up.x);
            chain.setUniform("StopUpY", up.y);
            chain.setUniform("StopUpZ", up.z);
            chain.setUniform("StopR", MIX.stopRadius);
            chain.setUniform("StopBelow", MIX.stopBelow);
            chain.setUniform("ProjX", PROJECTION.m00());
            chain.setUniform("ProjY", PROJECTION.m11());
            chain.setUniform("DepthNear", GameRenderer.PROJECTION_Z_NEAR);
            chain.setUniform("DepthFar", minecraft.gameRenderer.getDepthFar());
            strength = MIX.stopStrength;
        }
        chain.setUniform("StopStrength", strength);
    }

    /** Where a point in the world is on the screen (0..1 each way) and how far off, or null behind the eye. */
    private static float[] project(Vec3 point) {
        if (!matrices) {
            return null;
        }
        Vec3 rel = point.subtract(camera);
        Vector4f clip = new Matrix4f(PROJECTION).mul(VIEW).transform(new Vector4f((float) rel.x, (float) rel.y, (float) rel.z, 1.0F));
        double distance = rel.length();
        if (clip.w <= 0.05F || distance <= 1.0D) {
            return null;
        }
        return new float[] {clip.x / clip.w * 0.5F + 0.5F, clip.y / clip.w * 0.5F + 0.5F, (float) distance};
    }

    /** With a shader pack on, a plain wash over the screen stands in for the pass. */
    @SubscribeEvent
    public static void fallback(RenderGuiEvent.Pre event) {
        if (!IrisCompat.isShaderPackInUse() || MIX.imageIdle()) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        float dark = Math.min(0.85F, MIX.darken + MIX.vignette * 0.35F + MIX.desaturate * 0.15F + MIX.edgeRot * 0.3F
                + MIX.stopStrength * 0.05F);
        if (dark > 0.004F) {
            graphics.fill(0, 0, w, h, argb(dark, 0.0F, 0.0F, 0.0F));
        }
        if (MIX.caustics > 0.004F) {
            graphics.fill(0, 0, w, h, argb(MIX.caustics * 0.12F, 0.2F, 0.55F, 0.6F));
        }
        if (MIX.tintAmount > 0.004F) {
            graphics.fill(0, 0, w, h, argb(MIX.tintAmount * 0.35F, MIX.tintR, MIX.tintG, MIX.tintB));
        }
        if (MIX.edgeBurn > 0.004F) {
            graphics.fill(0, 0, w, h, argb(MIX.edgeBurn * 0.25F, 1.0F, 0.45F, 0.1F));
        }
        if (MIX.whiteout > 0.004F) {
            graphics.fill(0, 0, w, h, argb(MIX.whiteout, 1.0F, 1.0F, 1.0F));
        }
    }

    private static int argb(float a, float r, float g, float b) {
        int alpha = (int) (Mth.clamp(a, 0.0F, 1.0F) * 255.0F);
        int red = (int) (Mth.clamp(r, 0.0F, 1.0F) * 255.0F);
        int green = (int) (Mth.clamp(g, 0.0F, 1.0F) * 255.0F);
        int blue = (int) (Mth.clamp(b, 0.0F, 1.0F) * 255.0F);
        return alpha * 0x1000000 + red * 0x10000 + green * 0x100 + blue;
    }

    /** Lowers the master volume while a landing wants it, and gives it back once, after. */
    private static void duck(Minecraft minecraft) {
        float target = MIX.duck;
        if (target >= 0.999F && ducked >= 0.999F) {
            return;
        }
        float base = minecraft.options.getSoundSourceVolume(SoundSource.MASTER);
        if (base > 0.0F) {
            minecraft.getSoundManager().updateSourceVolume(SoundSource.MASTER, base * target);
        }
        ducked = target;
    }
}
