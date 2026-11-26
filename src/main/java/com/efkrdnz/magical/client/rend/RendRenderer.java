package com.efkrdnz.magical.client.rend;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.rend.RendScene.Told;
import com.efkrdnz.magical.client.renderer.iris.IrisCompat;
import com.efkrdnz.magical.entity.rend.AirCrackEntity;
import com.efkrdnz.magical.entity.rend.AirShatterEntity;
import com.efkrdnz.magical.entity.rend.TearEntity;
import com.efkrdnz.magical.entity.rend.TearEntity.State;
import com.efkrdnz.magical.magic.kinesis.rend.GateMath.Face;
import com.efkrdnz.magical.magic.kinesis.rend.ShatterCone;
import com.efkrdnz.magical.magic.kinesis.rend.SqueezePose;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Quaternionf;

/**
 * Cracks, openings and the front of a shatter, drawn over the finished frame with {@link RendScene}. It has
 * to be last: what is seen through broken air is the picture, hands and water and all. The world's depth
 * still stands, so a wall hides them, and a hand reaching through an opening is cut off where it goes in.
 */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class RendRenderer {
    private static final int MOST = 14;
    private static final double FARTHEST = 128.0D;
    private static final float CRACK_QUAD = 1.62F;
    /** How far past its tips and its sides an opening troubles the air. */
    private static final float ROUND = 1.7F;
    /** A pane of the front every so many blocks. */
    private static final double PANES = 5.0D;
    private static final float PANE_TICKS = 20.0F;
    private static final int SEEDS = 61;
    /** The ball of a pressed domain, round and up. */
    private static final int AROUND = 48;
    private static final int UPWARD = 24;

    private RendRenderer() {}

    public static void registerShaders(net.neoforged.neoforge.client.event.RegisterShadersEvent event) {
        RendScene.register(event);
    }

    private record Thing(Vec3 at, double reach, Runnable draw) {}

    /** One frame. */
    private static final class Frame {
        final Vec3 camera;
        final Vec3 look;
        final float partial;
        final double time;
        final RendShards shards;
        final List<Thing> things = new ArrayList<>();

        Frame(Camera camera, float partial, double time) {
            this.camera = camera.getPosition();
            this.look = new Vec3(camera.getLookVector());
            this.partial = partial;
            this.time = time;
            this.shards = new RendShards(this.camera, camera.rotation());
        }

        boolean sees(Vec3 at, double reach) {
            Vec3 to = at.subtract(camera);
            return to.lengthSqr() < (FARTHEST + reach) * (FARTHEST + reach) && to.dot(look) > -reach;
        }

        void add(Vec3 at, double reach, Runnable draw) {
            if (sees(at, reach)) {
                things.add(new Thing(at, reach, draw));
            }
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || minecraft.level == null || IrisCompat.isRenderingShadowPass()) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Frame frame = new Frame(event.getCamera(), partial, minecraft.level.getGameTime() + partial);
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof AirCrackEntity crack) {
                crack(frame, crack);
            } else if (entity instanceof TearEntity tear) {
                tear(frame, tear);
            } else if (entity instanceof AirShatterEntity front) {
                shatter(frame, front);
            }
        }
        for (ClientRend.Press press : ClientRend.presses()) {
            wall(frame, press);
        }
        if (frame.things.isEmpty() && frame.shards.isEmpty()) {
            return;
        }
        Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        ProjectionType type = RenderSystem.getProjectionType();
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        try {
            // At this stage the event's model-view is the projection: the camera is rebuilt from itself.
            modelView.identity().rotate(event.getCamera().rotation().conjugate(new Quaternionf()));
            RenderSystem.setProjectionMatrix(new Matrix4f(event.getProjectionMatrix()), ProjectionType.PERSPECTIVE);
            draw(frame);
        } finally {
            modelView.popMatrix();
            RenderSystem.setProjectionMatrix(projection, type);
        }
    }

    private static void draw(Frame frame) {
        List<Thing> nearest = frame.things.stream()
                .sorted(Comparator.comparingDouble((Thing thing) -> thing.at().distanceToSqr(frame.camera))).limit(MOST).toList();
        for (int i = nearest.size() - 1; i >= 0; i--) {
            nearest.get(i).draw().run();
        }
        if (!frame.shards.isEmpty()) {
            RendScene.draw(Told.shards(), frame.time, VertexFormat.Mode.TRIANGLES, frame.shards::write);
        }
    }

    private static void web(Frame frame, Face face, float radius, float opened, float seed, float since, float brittle) {
        if (opened <= 0.01F || radius <= 0.01F) {
            return;
        }
        frame.add(face.at(), radius * CRACK_QUAD, () -> quad(frame, face, radius * CRACK_QUAD, radius * CRACK_QUAD,
                new Told(RendScene.CRACK, new float[] {radius, opened, seed, since}, new float[] {brittle, 0.0F, 0.0F, 0.0F}, Told.NONE, eye(frame, face))));
    }

    private static Vec3 eye(Frame frame, Face face) {
        Vec3 off = frame.camera.subtract(face.at());
        return new Vec3(off.dot(face.right()), off.dot(face.up()), off.dot(face.normal()));
    }

    private static void quad(Frame frame, Face face, float wide, float high, Told told) {
        RendScene.draw(told, frame.time, VertexFormat.Mode.QUADS, builder -> {
            corner(builder, frame, face, -wide, -high);
            corner(builder, frame, face, wide, -high);
            corner(builder, frame, face, wide, high);
            corner(builder, frame, face, -wide, high);
        });
    }

    private static void corner(BufferBuilder builder, Frame frame, Face face, float x, float y) {
        Vec3 at = face.at().add(face.right().scale(x)).add(face.up().scale(y)).subtract(frame.camera);
        builder.addVertex((float) at.x, (float) at.y, (float) at.z).setUv(x, y).setColor(255, 255, 255, 255);
    }

    private static float seed(Entity entity) {
        return entity.getId() % SEEDS * 0.83F + 0.17F;
    }

    // ---- a wall that is drawn in ----

    /** Glass from its inside, bent where the hands press and everywhere else giving. */
    private static void wall(Frame frame, ClientRend.Press press) {
        float since = press.since + frame.partial;
        float much = 1.0F - Mth.clamp((since - 8.0F) / (SqueezePose.TICKS - 8.0F), 0.0F, 1.0F);
        if (much <= 0.01F) {
            return;
        }
        // Just inside the wall that is always there.
        double radius = press.domain.shownRadius(frame.partial) * 0.985D;
        Vec3 middle = press.domain.getPosition(frame.partial);
        Vec3 axis = press.axis;
        Told told = new Told(RendScene.WALL, new float[] {(float) radius, much, seed(press.domain), since},
                new float[] {press.way, press.domain.density() - 1.0F, 0.0F, 0.0F},
                new float[] {(float) axis.x, (float) axis.y, (float) axis.z, 0.0F}, frame.camera.subtract(middle));
        frame.add(middle, radius, () -> RendScene.draw(told, frame.time, VertexFormat.Mode.QUADS, builder -> ball(builder, middle.subtract(frame.camera), radius)));
    }

    private static void ball(BufferBuilder builder, Vec3 middle, double radius) {
        for (int up = 0; up < UPWARD; up++) {
            for (int round = 0; round < AROUND; round++) {
                onBall(builder, middle, radius, round, up);
                onBall(builder, middle, radius, round + 1, up);
                onBall(builder, middle, radius, round + 1, up + 1);
                onBall(builder, middle, radius, round, up + 1);
            }
        }
    }

    private static void onBall(BufferBuilder builder, Vec3 middle, double radius, int round, int up) {
        double angle = Math.PI * 2.0D * round / AROUND;
        double rise = Math.PI * up / UPWARD - Math.PI * 0.5D;
        double level = Math.cos(rise) * radius;
        builder.addVertex((float) (middle.x + Math.cos(angle) * level), (float) (middle.y + Math.sin(rise) * radius), (float) (middle.z + Math.sin(angle) * level))
                .setUv((float) angle, (float) rise).setColor(255, 255, 255, 255);
    }

    // ---- cracks ----

    private static void crack(Frame frame, AirCrackEntity crack) {
        Face face = Face.of(crack.position(), crack.normal());
        float radius = crack.shownRadius(frame.partial);
        float opened = crack.opened(frame.partial);
        float since = crack.sinceBlow(frame.partial);
        boolean isBrittle = crack.stage() > 1;
        web(frame, face, radius, opened * opened * (3.0F - 2.0F * opened), seed(crack), since, isBrittle ? 1.0F : 0.0F);
        if (!frame.sees(crack.position(), radius * 2.0D)) {
            return;
        }
        int base = crack.getId() * 131;
        int adrift = isBrittle ? 16 : 7;
        for (int i = 0; i < adrift; i++) {
            int n = base + i;
            double angle = RendShards.hash(n, 11.0F) * Mth.TWO_PI + frame.time * 0.008D * (RendShards.hash(n, 12.0F) - 0.5F);
            double out = radius * (0.12D + 0.75D * RendShards.hash(n, 13.0F));
            double off = (RendShards.hash(n, 14.0F) - 0.5D) * 0.7D + 0.06D * Math.sin(frame.time * 0.06D + n);
            Vec3 at = face.at().add(face.right().scale(Math.cos(angle) * out)).add(face.up().scale(Math.sin(angle) * out)).add(face.normal().scale(off));
            frame.shards.add(at, n, 0.16F, (float) frame.time * 0.03F, 0.85F * opened);
        }
        burst(frame, face, base + 500, isBrittle ? 34 : 20, since, 16.0F, 0.20F, 0.16F);
    }

    /** Splinters thrown off a blow, mostly back at whoever struck it. */
    private static void burst(Frame frame, Face face, int base, int count, float since, float life, float speed, float size) {
        if (since >= life) {
            return;
        }
        for (int i = 0; i < count; i++) {
            int n = base + i;
            double angle = RendShards.hash(n, 21.0F) * Mth.TWO_PI;
            double out = 0.4D + RendShards.hash(n, 22.0F);
            double back = (RendShards.hash(n, 23.0F) - 0.7D) * 1.3D;
            double run = speed * since * (1.0D - since / life * 0.45D) * 1.5D;
            Vec3 way = face.right().scale(Math.cos(angle) * out).add(face.up().scale(Math.sin(angle) * out)).add(face.normal().scale(back));
            Vec3 at = face.at().add(way.scale(run + 0.1D)).add(0.0D, -0.004D * since * since, 0.0D);
            frame.shards.add(at, n, size, since * 0.35F, 1.0F - since / life);
        }
    }

    // ---- openings ----

    private static void tear(Frame frame, TearEntity tear) {
        float width = tear.shownWidth(frame.partial);
        float height = tear.shownHeight(frame.partial);
        Vec3 way = tear.way();
        Vec3 middle = tear.position().add(0.0D, tear.rise(height), 0.0D);
        Face face = Face.of(middle, way);
        State state = tear.state();
        float age = tear.age(frame.partial);
        float since = tear.stateAge(frame.partial);
        boolean isRipping = state == State.RIPPING;
        float seed = seed(tear);
        if (isRipping) {
            if (age < 4.0F) {
                return;
            }
            // First a crack where the hands went in, and then the crack is a tear.
            Face hands = Face.of(tear.position(), way);
            float grown = Mth.clamp((age - 4.0F) / 6.0F, 0.0F, 1.0F);
            float left = 1.0F - Mth.clamp((width - 0.5F) / 2.6F, 0.0F, 1.0F);
            web(frame, hands, 0.5F + 1.7F * grown * (2.0F - grown), left * left, seed + 3.0F, age - 4.0F, 0.5F);
            burst(frame, hands, tear.getId() * 97, 24, age - 4.0F, 16.0F, 0.16F, 0.15F);
            if (width < 0.02F) {
                return;
            }
        }
        float much = state == State.CLOSING || state == State.SHUTTING ? 1.0F - Mth.clamp((since - 9.0F) / 3.0F, 0.0F, 1.0F) : 1.0F;
        if (much <= 0.01F) {
            return;
        }
        float strain = isRipping ? 0.35F + 0.65F * Math.min(1.0F, age / 90.0F) : 0.0F;
        int sky = tear.farSky();
        float[] far = sky < 0 ? Told.NONE
                : new float[] {(sky >> 16 & 255) / 255.0F, (sky >> 8 & 255) / 255.0F, (sky & 255) / 255.0F, 1.0F};
        Told told = new Told(RendScene.OPENING, new float[] {Math.max(0.01F, width), height, seed, much},
                new float[] {isRipping ? 1.0F : 0.0F, strain, isRipping ? 100.0F : since, 0.0F}, far, eye(frame, face));
        float wide = width * 0.5F + ROUND;
        float high = height * 0.5F * 1.45F + 0.6F;
        frame.add(middle, Math.max(wide, high), () -> quad(frame, face, wide, high, told));
        if (!frame.sees(middle, Math.max(wide, high))) {
            return;
        }
        edges(frame, tear, face, width, height, strain, much);
        if (!isRipping && state != State.SEAM) {
            burst(frame, face, tear.getId() * 101, 30, since, 18.0F, 0.12F + 0.03F * width, 0.2F);
        }
    }

    /** Splinters hanging off the torn edge, shaken while it is being pulled. */
    private static void edges(Frame frame, TearEntity tear, Face face, float width, float height, float strain, float much) {
        int count = Math.min(70, 8 + (int) (height * 5.0F));
        for (int i = 0; i < count; i++) {
            int n = tear.getId() * 173 + i;
            double v = RendShards.hash(n, 31.0F) * 2.0D - 1.0D;
            double side = RendShards.hash(n, 32.0F) < 0.5F ? -1.0D : 1.0D;
            double edge = Math.pow(1.0D - v * v, 0.72D) * width * 0.5D;
            double off = 0.05D + 0.55D * RendShards.hash(n, 33.0F) * RendShards.hash(n, 34.0F);
            double shake = strain * 0.03D * Math.sin(frame.time * 2.7D + n);
            double depth = (RendShards.hash(n, 35.0F) - 0.5D) * 0.5D + 0.05D * Math.sin(frame.time * 0.05D + n);
            Vec3 at = face.at().add(face.right().scale(side * (edge + off) + shake))
                    .add(face.up().scale(v * height * 0.5D + 0.04D * Math.sin(frame.time * 0.04D + n * 1.7D))).add(face.normal().scale(depth));
            frame.shards.add(at, n, 0.13F + 0.015F * height, (float) frame.time * (0.015F + 0.05F * strain), 0.9F * much);
        }
    }

    // ---- the front ----

    private static void shatter(Frame frame, AirShatterEntity front) {
        ShatterCone cone = front.cone();
        float age = front.age(frame.partial);
        Face face = Face.of(cone.from(), cone.way());
        float seed = seed(front);
        if (age < ShatterCone.WINDUP) {
            // It draws itself in, and bulges, and shakes.
            float u = age / ShatterCone.WINDUP;
            float shake = u * 0.08F;
            Vec3 at = cone.from().add(face.right().scale(Math.sin(age * 5.1D) * shake)).add(face.up().scale(Math.cos(age * 6.3D) * shake));
            web(frame, Face.of(at, cone.way()), 3.6F + 1.2F * u * u, 1.0F, seed, 6.0F * (1.0F - u), 1.0F);
            return;
        }
        float since = age - ShatterCone.WINDUP;
        web(frame, face, 4.8F, 1.0F - Mth.clamp(since / 12.0F, 0.0F, 1.0F), seed, since, 1.0F);
        burst(frame, face, front.getId() * 211, 60, since, 22.0F, 0.34F, 0.34F);
        double reached = cone.reached(age);
        int index = 1;
        for (double along = PANES * 0.6D; along <= cone.length(); along += PANES, index++) {
            float met = met(cone, along);
            float t = age - met;
            if (along > reached || t < 0.0F || t > PANE_TICKS) {
                continue;
            }
            float u = t / PANE_TICKS;
            Face pane = Face.of(cone.from().add(cone.way().scale(along)), cone.way());
            float radius = (float) cone.radius(along) * (0.75F + 0.8F * (1.0F - (float) Math.exp(-t * 0.5F)));
            web(frame, pane, radius, 1.0F - u * u, seed + index * 7.3F, t, 1.0F);
        }
        flying(frame, front, cone, face, age, reached);
    }

    /** The tick the front came to that far along. */
    private static float met(ShatterCone cone, double along) {
        return (float) (ShatterCone.WINDUP + along / cone.length() * (cone.runs() - ShatterCone.WINDUP));
    }

    /** What the air in front of it is now. */
    private static void flying(Frame frame, AirShatterEntity front, ShatterCone cone, Face face, float age, double reached) {
        for (int i = 0; i < 190; i++) {
            int n = front.getId() * 307 + i;
            double along = cone.length() * Math.sqrt(RendShards.hash(n, 41.0F));
            float t = age - met(cone, along);
            float life = 18.0F + 18.0F * RendShards.hash(n, 42.0F);
            if (along > reached || t < 0.0F || t > life) {
                continue;
            }
            double angle = RendShards.hash(n, 43.0F) * Mth.TWO_PI;
            double out = cone.radius(along) * Math.sqrt(RendShards.hash(n, 44.0F));
            double slow = (1.0D - Math.exp(-t * 0.12D)) / 0.12D;
            double run = slow * (0.25D + 0.5D * RendShards.hash(n, 45.0F));
            Vec3 at = cone.from().add(cone.way().scale(along + run))
                    .add(face.right().scale(Math.cos(angle) * (out + slow * 0.12D))).add(face.up().scale(Math.sin(angle) * (out + slow * 0.12D)))
                    .add(0.0D, -0.006D * t * t, 0.0D);
            frame.shards.add(at, n, 0.35F + 0.5F * RendShards.hash(n, 46.0F), t * 0.3F, 1.0F - t / life);
        }
    }
}
