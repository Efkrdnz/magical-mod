package com.efkrdnz.magical.client.renderer.beast;

import com.efkrdnz.magical.beast.lion.AshmaneRules;
import com.efkrdnz.magical.beast.lion.SunRing;
import com.efkrdnz.magical.entity.beast.LionFireEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A lion's fire on the ground: a patch is flames scattered over its disc, burning low as it dies; the
 * Sun Roar's ring is a wall of flames on the closing circle with its gap left dark behind the lion.
 */
public class LionFireRenderer extends EntityRenderer<LionFireEntity, LionFireRenderer.State> {
    public static final class State extends EntityRenderState {
        LionFireEntity.Kind kind = LionFireEntity.Kind.PATCH;
        float radius;
        float age;
        int life;
        float gapYaw;
        int gapLevel;
        int seed;
    }

    public LionFireRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(LionFireEntity fire, State state, float partialTick) {
        super.extractRenderState(fire, state, partialTick);
        state.kind = fire.kind();
        state.radius = fire.radius();
        state.age = fire.age() + partialTick;
        state.life = fire.life();
        state.gapYaw = fire.gapYaw();
        state.gapLevel = fire.gapLevel();
        state.seed = fire.getId();
    }

    @Override
    protected AABB getBoundingBoxForCulling(LionFireEntity fire) {
        double r = fire.kind() == LionFireEntity.Kind.RING ? SunRing.START_RADIUS + 2 : fire.radius() + 1;
        return new AABB(fire.getX() - r, fire.getY() - 1, fire.getZ() - r, fire.getX() + r, fire.getY() + 4, fire.getZ() + r);
    }

    @Override
    public void render(State state, PoseStack pose, MultiBufferSource buffers, int light) {
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 eye = camera.subtract(state.x, state.y, state.z);
        VertexConsumer out = FireSprites.buffer(buffers);
        if (state.kind == LionFireEntity.Kind.PATCH) {
            patch(state, pose, out, eye);
        } else {
            ring(state, pose, out, eye);
        }
        super.render(state, pose, buffers, light);
    }

    private static void patch(State state, PoseStack pose, VertexConsumer out, Vec3 eye) {
        float left = state.life - state.age;
        float strength = Mth.clamp(Math.min(state.age / 4.0F, left / 25.0F), 0.0F, 1.0F);
        if (strength <= 0.0F) {
            return;
        }
        int n = Mth.clamp((int) (state.radius * state.radius * 2.2F), 4, 40);
        for (int i = 0; i < n; i++) {
            double a = FireSprites.hash(state.seed, i) * Math.PI * 2;
            double r = Math.sqrt(FireSprites.hash(state.seed, i + 100)) * state.radius;
            float flicker = 0.75F + 0.25F * Mth.sin(state.age * 0.7F + i * 1.7F);
            double h = (0.6 + 0.6 * FireSprites.hash(state.seed, i + 200)) * strength * flicker;
            Vec3 at = new Vec3(Math.cos(a) * r, 0.02, Math.sin(a) * r);
            FireSprites.flame(pose, out, at, eye, h * 0.85, h, i % 2 == 0, (i / 2) % 2 == 0);
        }
    }

    private static void ring(State state, PoseStack pose, VertexConsumer out, Vec3 eye) {
        double r = SunRing.radius(state.age);
        float fade = Mth.clamp((state.life - state.age) / 10.0F, 0.0F, 1.0F) * Mth.clamp(state.age / 3.0F, 0.0F, 1.0F);
        if (fade <= 0.0F) {
            return;
        }
        int n = Mth.clamp((int) Math.ceil(Math.PI * 2 * r / 0.7), 12, 160);
        for (int i = 0; i < n; i++) {
            double yaw = 360.0 * i / n;
            if (SunRing.inGap(yaw, state.gapYaw, state.gapLevel)) {
                continue;
            }
            double rad = Math.toRadians(yaw);
            Vec3 at = new Vec3(-Math.sin(rad) * r, 0.02, Math.cos(rad) * r);
            float flicker = 0.8F + 0.2F * Mth.sin(state.age * 0.9F + i * 2.3F);
            double h = (1.6 + 0.6 * FireSprites.hash(state.seed, i)) * fade * flicker;
            FireSprites.flame(pose, out, at, eye, 1.0, h, i % 2 == 0, (i / 2) % 2 == 0);
        }
    }
}
