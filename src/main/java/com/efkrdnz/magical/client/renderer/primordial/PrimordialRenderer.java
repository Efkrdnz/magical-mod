package com.efkrdnz.magical.client.renderer.primordial;

import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.PrimordialRules;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.phys.AABB;

/**
 * Hands each Primordial to the renderer of its own kind.
 */
public final class PrimordialRenderer extends EntityRenderer<PrimordialEntity, PrimordialRenderer.State> {
    public PrimordialRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public boolean shouldRender(PrimordialEntity cast, Frustum frustum, double x, double y, double z) {
        return cast.shouldRender(x, y, z) && frustum.isVisible(reach(cast));
    }

    @Override
    protected AABB getBoundingBoxForCulling(PrimordialEntity cast) {
        return reach(cast);
    }

    private static AABB reach(PrimordialEntity cast) {
        return switch (cast.kind()) {
            case DOOM -> DoomRenderer.reach(cast);
            case DAWN -> DawnRenderer.reach(cast);
            case SUNDER -> SunderRenderer.reach(cast);
            case GENESIS -> GenesisRenderer.reach(cast);
            case THE_DEEP -> DeepRenderer.reach(cast);
            case BEFORE -> BeforeRenderer.reach(cast);
        };
    }

    @Override
    public void extractRenderState(PrimordialEntity cast, State state, float partial) {
        super.extractRenderState(cast, state, partial);
        state.kind = cast.kind();
        if (state.kind == PrimordialRules.Kind.DOOM) {
            DoomRenderer.extract(cast, state.doom, partial);
        } else if (state.kind == PrimordialRules.Kind.DAWN) {
            DawnRenderer.extract(cast, state.dawn, partial);
        } else if (state.kind == PrimordialRules.Kind.SUNDER) {
            SunderRenderer.extract(cast, state.sunder, partial);
        } else if (state.kind == PrimordialRules.Kind.GENESIS) {
            GenesisRenderer.extract(cast, state.genesis, partial);
        } else if (state.kind == PrimordialRules.Kind.THE_DEEP) {
            DeepRenderer.extract(cast, state.deep, partial);
        } else if (state.kind == PrimordialRules.Kind.BEFORE) {
            BeforeRenderer.extract(cast, state.before, partial);
        }
    }

    @Override
    public void render(State state, PoseStack pose, MultiBufferSource buffers, int light) {
        if (state.kind == PrimordialRules.Kind.DOOM) {
            DoomRenderer.render(state.doom, pose, buffers);
        } else if (state.kind == PrimordialRules.Kind.DAWN) {
            DawnRenderer.render(state.dawn, pose, buffers);
        } else if (state.kind == PrimordialRules.Kind.SUNDER) {
            SunderRenderer.render(state.sunder, pose, buffers);
        } else if (state.kind == PrimordialRules.Kind.GENESIS) {
            GenesisRenderer.render(state.genesis, pose, buffers);
        } else if (state.kind == PrimordialRules.Kind.THE_DEEP) {
            DeepRenderer.render(state.deep, pose, buffers);
        } else if (state.kind == PrimordialRules.Kind.BEFORE) {
            BeforeRenderer.render(state.before, pose, buffers);
        }
        super.render(state, pose, buffers, light);
    }

    public static final class State extends EntityRenderState {
        PrimordialRules.Kind kind = PrimordialRules.Kind.DOOM;
        final DoomRenderer.Frame doom = new DoomRenderer.Frame();
        final DawnRenderer.Frame dawn = new DawnRenderer.Frame();
        final SunderRenderer.Frame sunder = new SunderRenderer.Frame();
        final GenesisRenderer.Frame genesis = new GenesisRenderer.Frame();
        final DeepRenderer.Frame deep = new DeepRenderer.Frame();
        final BeforeRenderer.Frame before = new BeforeRenderer.Frame();
    }
}
