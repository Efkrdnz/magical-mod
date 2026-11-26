package com.efkrdnz.magical.client.renderer.primordial;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.renderer.iris.IrisCompat;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * A copy of the terrain depth, taken when the opaque and cutout terrain is done and before any
 * entity draws, so a Primordial can ask what ground lies behind a pixel: the decals paint it, the
 * void shell finds its seam with it. Taken only while a Primordial is in the level and no shader
 * pack owns the frame; otherwise {@link #valid()} is false and the shaders are told not to read it.
 */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class PrimordialDepth {
    /**
     * Where a post pass finds the copy: a texture input naming {@code magical:primordial_depth}, which
     * the post chain looks up as this. The main target's own depth is no use to a post pass, because
     * vanilla clears it for the hand before any post pass runs.
     */
    public static final ResourceLocation POST_INPUT = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID,
            "textures/effect/primordial_depth.png");
    /** A texture with no pixels of its own: its id is whatever {@link #textureId} is when it is bound. */
    private static final AbstractTexture POST_TEXTURE = new AbstractTexture() {
        @Override
        public int getId() {
            return textureId();
        }

        @Override
        public void releaseId() {}

        @Override
        public void close() {}
    };
    private static TextureTarget copy;
    private static boolean valid;

    private PrimordialDepth() {}

    /** Whether this frame holds a real copy. */
    public static boolean valid() {
        return valid;
    }

    /** The texture to bind: the copy when there is one, a harmless texture otherwise. */
    public static int textureId() {
        if (valid && copy != null) {
            return copy.getDepthTextureId();
        }
        return Minecraft.getInstance().getTextureManager().getTexture(MissingTextureAtlasSprite.getLocation()).getId();
    }

    /** Puts the copy where a post chain's texture input will find it; call before the chain is loaded. */
    public static void registerForPost() {
        Minecraft.getInstance().getTextureManager().register(POST_INPUT, POST_TEXTURE);
    }

    @SubscribeEvent
    public static void frame(RenderFrameEvent.Pre event) {
        valid = false;
    }

    @SubscribeEvent
    public static void stage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) {
            return;
        }
        if (!PrimordialCasts.any() || IrisCompat.isShaderPackInUse()) {
            return;
        }
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        if (copy == null || copy.width != main.width || copy.height != main.height || copy.useStencil != main.useStencil) {
            if (copy != null) {
                copy.destroyBuffers();
            }
            copy = new TextureTarget(main.width, main.height, true, main.useStencil);
        }
        copy.copyDepthFrom(main);
        main.bindWrite(false);
        valid = true;
    }
}
