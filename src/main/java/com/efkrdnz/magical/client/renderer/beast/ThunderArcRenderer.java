package com.efkrdnz.magical.client.renderer.beast;

import com.efkrdnz.magical.entity.beast.ThunderArcEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A Thunderhorn trail, pack arc, chain link or charged ground: jagged, flickering, fading out. */
public class ThunderArcRenderer extends EntityRenderer<ThunderArcEntity, ThunderArcRenderer.State> {
    static final int GLOW = 0x5AA8FF;
    static final int CORE = 0xF4FBFF;

    public static final class State extends EntityRenderState {
        Vec3 from = Vec3.ZERO;
        Vec3 to = Vec3.ZERO;
        ThunderArcEntity.Kind kind = ThunderArcEntity.Kind.ARC;
        float fade;
        float radius;
        int id;
        long time;
        float age;
    }

    public ThunderArcRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ThunderArcEntity arc, State state, float partialTick) {
        super.extractRenderState(arc, state, partialTick);
        Vec3 origin = new Vec3(state.x, state.y, state.z);
        state.from = arc.from().subtract(origin);
        state.to = arc.to().subtract(origin);
        state.kind = arc.kind();
        state.radius = arc.radius();
        state.id = arc.getId();
        state.time = arc.level().getGameTime();
        state.age = arc.age() + partialTick;
        float left = arc.life() - (arc.age() + partialTick);
        float fadeTicks = switch (arc.kind()) {
            case TRAIL, GROUND -> 10.0F;
            default -> arc.life();
        };
        state.fade = Math.max(0.0F, Math.min(1.0F, left / fadeTicks));
    }

    @Override
    protected AABB getBoundingBoxForCulling(ThunderArcEntity arc) {
        Vec3 a = arc.from();
        Vec3 b = arc.to();
        return new AABB(a, b).inflate(arc.radius() + 1.0);
    }

    @Override
    public void render(State state, PoseStack pose, MultiBufferSource buffers, int light) {
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 eye = camera.subtract(state.x, state.y, state.z);
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        long flicker = state.time / 2;
        switch (state.kind) {
            case TRAIL -> {
                // A trail hangs live: two strands twisting about each other, brighter while it is new.
                long seed = state.id * 7919L + flicker;
                JaggedLightning.draw(pose, out, state.from, state.to, eye, seed, 0.22, 0.32F, 0.06F, GLOW, CORE, 0.85F * state.fade);
                JaggedLightning.draw(pose, out, state.from, state.to, eye, seed + 17, 0.32, 0.2F, 0.035F, GLOW, CORE, 0.5F * state.fade);
            }
            case STREAK -> {
                // Where the wolf crossed: a hot white core that thins and dims as it fades, with a
                // second strand wandering round it.
                long seed = state.id * 4099L + flicker;
                float hot = state.fade * state.fade;
                JaggedLightning.draw(pose, out, state.from, state.to, eye, seed, 0.3, 0.55F * (0.4F + 0.6F * hot), 0.1F * (0.3F + 0.7F * hot),
                        GLOW, CORE, Math.min(1.0F, 0.4F + state.fade));
                JaggedLightning.draw(pose, out, state.from, state.to, eye, seed + 29, 0.45, 0.25F, 0.04F, GLOW, CORE, 0.6F * state.fade);
            }
            case LANCE -> {
                // A wolf gone to lightning: a bolt as thick as it was, white-hot while new, with a
                // ball of it at the far end for the first ticks - that is where the wolf is now.
                long seed = state.id * 2909L + flicker;
                float size = Math.max(0.6F, state.radius);
                float hot = state.fade * state.fade;
                JaggedLightning.draw(pose, out, state.from, state.to, eye, seed, 0.22 * size, 0.5F * size * (0.6F + 0.4F * hot),
                        0.14F * size * (0.4F + 0.6F * hot), GLOW, CORE, Math.min(1.0F, 0.35F + state.fade));
                JaggedLightning.draw(pose, out, state.from, state.to, eye, seed + 41, 0.4 * size, 0.2F * size, 0.045F * size,
                        GLOW, CORE, 0.75F * state.fade);
                JaggedLightning.draw(pose, out, state.from, state.to, eye, seed + 83, 0.55 * size, 0.16F * size, 0.035F * size,
                        GLOW, CORE, 0.55F * state.fade);
                if (state.age < 3.0F) {
                    float ball = 1.0F - state.age / 3.0F;
                    for (int i = 0; i < 6; i++) {
                        long s = seed * 31 + i;
                        Vec3 d = new Vec3(JaggedLightning.hash(s, 1), JaggedLightning.hash(s, 2), JaggedLightning.hash(s, 3));
                        if (d.lengthSqr() > 1.0E-4) {
                            JaggedLightning.draw(pose, out, state.to, state.to.add(d.normalize().scale(0.7 * size)), eye, s,
                                    0.12 * size, 0.18F * size, 0.05F * size, GLOW, CORE, ball);
                        }
                    }
                }
            }
            case ARC, CHAIN -> JaggedLightning.draw(pose, out, state.from, state.to, eye, state.id * 31L + state.time,
                    0.45, 0.4F, 0.08F, GLOW, CORE, state.fade);
            case GROUND -> {
                double r = state.radius;
                for (int i = 0; i < 4; i++) {
                    long seed = state.id * 131L + (state.time / 3) * 7 + i;
                    double a0 = JaggedLightning.hash(seed, 1) * Math.PI;
                    double a1 = a0 + Math.PI * (0.5 + 0.5 * Math.abs(JaggedLightning.hash(seed, 2)));
                    Vec3 p = state.from.add(Math.cos(a0) * r, 0.08, Math.sin(a0) * r);
                    Vec3 q = state.from.add(Math.cos(a1) * r * 0.6, 0.08, Math.sin(a1) * r * 0.6);
                    JaggedLightning.draw(pose, out, p, q, eye, seed, 0.18, 0.22F, 0.04F, GLOW, CORE, 0.7F * state.fade);
                }
            }
        }
    }
}
