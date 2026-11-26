package com.efkrdnz.magical.client.resound;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.kinesis.ResoundHandsRenderer;
import com.efkrdnz.magical.client.rend.RendScene;
import com.efkrdnz.magical.client.renderer.iris.IrisCompat;
import com.efkrdnz.magical.client.resound.ClientResound.Act;
import com.efkrdnz.magical.client.resound.ClientResound.Show;
import com.efkrdnz.magical.client.resound.ResoundScene.Told;
import com.efkrdnz.magical.entity.resound.ThunderclapEntity;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.sound.Crossing;
import com.efkrdnz.magical.magic.kinesis.sound.Feedback;
import com.efkrdnz.magical.magic.kinesis.sound.SoundPose;
import com.efkrdnz.magical.magic.kinesis.sound.ThunderFront;
import com.efkrdnz.magical.network.ResoundShowPayload;
import com.efkrdnz.magical.network.ResoundShowPayload.Kind;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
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

/** Every sound there is to see, over the finished frame, as {@code RendRenderer} draws what is broken. */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class ResoundRenderer {
    private static final int MOST = 40;
    private static final double FARTHEST = 160.0D;
    private static final int AROUND = 32;
    private static final int UPWARD = 16;
    /** A shell wider than this is cut finer. */
    private static final double BIG = 6.0D;
    private static final int RINGS = 8;
    private static final int SPOKES = 40;
    private static final int CIRCLE = 56;
    /** Plates that follow the first, and how far apart. */
    private static final int PLATES = 4;
    private static final double BOWL = 0.34D;
    private static final float FRONT_FADE = 6.0F;
    private static final int THUNDER_RGB = 0xFFE7B8;
    private static final int RING_RGB = 0xFFD98A;

    private ResoundRenderer() {}

    private record Thing(double far, Told told, java.util.function.Consumer<BufferBuilder> mesh) {}

    private static final class Frame {
        final Vec3 camera;
        final float partial;
        final List<Thing> things = new ArrayList<>();

        Frame(Vec3 camera, float partial) {
            this.camera = camera;
            this.partial = partial;
        }

        void add(Vec3 at, double reach, Told told, java.util.function.Consumer<BufferBuilder> mesh) {
            double far = at.distanceTo(camera);
            if (far < FARTHEST + reach) {
                things.add(new Thing(far, told, mesh));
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
        Frame frame = new Frame(event.getCamera().getPosition(), partial);
        gather(frame, minecraft);
        if (frame.things.isEmpty()) {
            return;
        }
        double time = minecraft.level.getGameTime() + partial;
        Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        ProjectionType type = RenderSystem.getProjectionType();
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        try {
            // At this stage the event's model-view is the projection: the camera is rebuilt from itself.
            modelView.identity().rotate(event.getCamera().rotation().conjugate(new Quaternionf()));
            RenderSystem.setProjectionMatrix(new Matrix4f(event.getProjectionMatrix()), ProjectionType.PERSPECTIVE);
            List<Thing> nearest = frame.things.stream().sorted(Comparator.comparingDouble(Thing::far)).limit(MOST).toList();
            int picture = RendScene.frame();
            for (int i = nearest.size() - 1; i >= 0; i--) {
                ResoundScene.draw(nearest.get(i).told(), picture, time, nearest.get(i).mesh());
            }
        } finally {
            modelView.popMatrix();
            RenderSystem.setProjectionMatrix(projection, type);
        }
    }

    private static void gather(Frame frame, Minecraft minecraft) {
        List<Show> shows = ClientResound.shows();
        for (Show show : shows) {
            switch (show.payload.kind()) {
                case SHELL -> shell(frame, show);
                case FRONT -> front(frame, show);
                case RAY -> ray(frame, show);
            }
        }
        for (int i = 0; i < shows.size(); i++) {
            for (int j = i + 1; j < shows.size(); j++) {
                crossing(frame, shows.get(i), shows.get(j));
            }
        }
        for (int wielder : ClientResound.ringing()) {
            Entity entity = minecraft.level.getEntity(wielder);
            Act act = ClientResound.act(wielder, HandPair.LEFT);
            if (entity != null && act != null) {
                ball(frame, minecraft, entity, act.age(frame.partial));
            }
        }
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof ThunderclapEntity thunder) {
                thunder(frame, thunder);
            }
        }
    }

    // ---- the sounds ----

    private static float[] four(double a, double b, double c, double d) {
        return new float[] {(float) a, (float) b, (float) c, (float) d};
    }

    private static void shell(Frame frame, Show show) {
        float age = show.age(frame.partial);
        double radius = Math.max(0.12D, show.burst.radius(age));
        float gone = Mth.clamp((age - show.burst.ticks()) / Math.max(1.0F, show.life() - show.burst.ticks()), 0.0F, 1.0F);
        Vec3 centre = show.payload.from().subtract(frame.camera);
        // From inside it is all that is seen: fainter.
        double wide = centre.length() < radius + 0.5D ? 0.45D : 1.0D;
        Told told = new Told(ResoundScene.SHELL, four(radius, wide * (1.0D - gone * gone), show.payload.note(), gone),
                four(centre.x, centre.y, centre.z, (show.payload.from().x * 1.7D + show.payload.from().z * 2.3D) % 6.0D), show.payload.rgb());
        frame.add(show.payload.from(), radius, told, builder -> sphere(builder, centre, radius, radius > BIG ? 3 : 1));
    }

    private static void crossing(Frame frame, Show one, Show other) {
        ResoundShowPayload a = one.payload;
        ResoundShowPayload b = other.payload;
        if (a.kind() != Kind.SHELL || b.kind() != Kind.SHELL || a.wielder() != b.wielder() || a.hand() == 0 || b.hand() == 0 || a.hand() == b.hand()) {
            return;
        }
        float age = Math.max(one.age(frame.partial), other.age(frame.partial));
        Crossing ring = Crossing.of(a.from(), one.burst.radius(one.age(frame.partial)), b.from(), other.burst.radius(other.age(frame.partial)));
        if (ring == null) {
            return;
        }
        double left = 1.0D - age / Math.max(one.life(), other.life());
        Told told = new Told(ResoundScene.RING, four(ring.radius(), Mth.clamp(left * 2.0D, 0.0D, 1.0D), (a.note() + b.note()) * 0.5D, age), four(0, 0, 0, 0), RING_RGB);
        frame.add(ring.centre(), ring.radius(), told, builder -> circle(builder, frame.camera, ring));
    }

    private static void front(Frame frame, Show show) {
        float age = show.age(frame.partial);
        double at = show.burst.radius(age);
        double radius = Mth.lerp(at / Math.max(0.1D, show.payload.reach()), 0.5D, show.payload.wide());
        float fade = Mth.clamp(1.0F - (age - show.burst.ticks()) / FRONT_FADE, 0.0F, 1.0F);
        Vec3 way = show.payload.way();
        plate(frame, show.payload.from().add(way.scale(at)), way, radius, four(radius, 0.9D * fade, show.payload.note(), 0.25D), four(0, age, 0, 0), show.payload.rgb());
    }

    private static void thunder(Frame frame, ThunderclapEntity thunder) {
        ThunderFront front = thunder.front();
        float age = thunder.age(frame.partial);
        double charge = thunder.charge();
        double at = front.reached(age);
        if (at <= 0.0D) {
            return;
        }
        double ends = Math.max(0.0D, age - front.runs()) / 8.0D;
        for (int i = 0; i <= PLATES; i++) {
            double place = at - i * (1.2D + 3.4D * charge) - ends * 6.0D;
            double fade = (1.0D - i / (PLATES + 1.0D)) * (1.0D - ends) * Math.min(1.0D, place * 0.5D);
            if (place <= 0.2D || fade <= 0.02D) {
                continue;
            }
            double radius = front.radius(place) * (1.0D - 0.04D * i);
            plate(frame, front.from().add(front.way().scale(place)), front.way(), radius,
                    four(radius, 0.95D * fade, 6.0D + 10.0D * charge, 0.15D + 0.85D * charge), four(i * 0.5D, age, 0, 0), THUNDER_RGB);
        }
    }

    private static void plate(Frame frame, Vec3 at, Vec3 way, double radius, float[] a, float[] b, int rgb) {
        Vec3 right = way.cross(new Vec3(0.0D, 1.0D, 0.0D));
        Vec3 side = right.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
        Vec3 up = side.cross(way);
        Vec3 centre = at.subtract(frame.camera);
        frame.add(at, radius, new Told(ResoundScene.PLATE, a, b, rgb), builder -> bowl(builder, centre, way, side, up, radius));
    }

    private static void ray(Frame frame, Show show) {
        float age = show.age(frame.partial);
        Vec3 from = show.payload.from().subtract(frame.camera);
        Vec3 to = from.add(show.payload.way());
        double length = show.payload.way().length();
        float fade = 1.0F - age / show.life();
        Vec3 middle = from.lerp(to, 0.5D);
        Vec3 across = show.payload.way().cross(middle);
        Vec3 wide = across.lengthSqr() < 1.0E-8D ? new Vec3(0.0D, 1.0D, 0.0D) : across.normalize();
        Vec3 half = wide.scale(0.22D + 0.3D * show.payload.wide());
        Told told = new Told(ResoundScene.NEEDLE, four(length, fade, show.payload.note(), age), four(0, 0, 0, 0), show.payload.rgb());
        frame.add(show.payload.from(), length, told, builder -> {
            int pieces = Math.max(1, (int) (length / 4.0D));
            for (int i = 0; i < pieces; i++) {
                Vec3 p = from.lerp(to, i / (double) pieces);
                Vec3 q = from.lerp(to, (i + 1.0D) / pieces);
                float u0 = (float) (length * i / pieces);
                float u1 = (float) (length * (i + 1) / pieces);
                vertex(builder, p.subtract(half), u0, -1.0F);
                vertex(builder, q.subtract(half), u1, -1.0F);
                vertex(builder, q.add(half), u1, 1.0F);
                vertex(builder, p.add(half), u0, 1.0F);
            }
        });
    }

    private static void ball(Frame frame, Minecraft minecraft, Entity wielder, float t) {
        boolean own = wielder == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
        Vec3 at = ResoundHandsRenderer.Stand.of(wielder, own, frame.partial).at(SoundPose.between(t));
        double charge = Feedback.charge(t);
        double strain = Feedback.strain(t);
        double radius = (0.09D + 0.19D * charge + 0.10D * strain) * (1.0D + 0.06D * Math.sin(t * 5.0D));
        Vec3 centre = at.subtract(frame.camera);
        Told told = new Told(ResoundScene.BALL, four(radius, 0.12D + 0.88D * charge, 12.0D, strain), four(centre.x, centre.y, centre.z, 0.0D), THUNDER_RGB);
        frame.add(at, radius, told, builder -> sphere(builder, centre, radius, 1));
    }

    // ---- the shapes ----

    private static void vertex(BufferBuilder builder, Vec3 at, float u, float v) {
        builder.addVertex((float) at.x, (float) at.y, (float) at.z).setUv(u, v).setColor(255, 255, 255, 255);
    }

    private static Vec3 on(double round, double up) {
        double a = Math.PI * 2.0D * round;
        double b = Math.PI * (up - 0.5D);
        return new Vec3(Math.cos(a) * Math.cos(b), Math.sin(b), Math.sin(a) * Math.cos(b));
    }

    private static void sphere(BufferBuilder builder, Vec3 centre, double radius, int fine) {
        int around = AROUND * fine;
        int upward = UPWARD * fine;
        for (int i = 0; i < around; i++) {
            for (int j = 0; j < upward; j++) {
                double u0 = i / (double) around;
                double u1 = (i + 1.0D) / around;
                double v0 = j / (double) upward;
                double v1 = (j + 1.0D) / upward;
                vertex(builder, centre.add(on(u0, v0).scale(radius)), (float) u0, (float) v0);
                vertex(builder, centre.add(on(u1, v0).scale(radius)), (float) u1, (float) v0);
                vertex(builder, centre.add(on(u1, v1).scale(radius)), (float) u1, (float) v1);
                vertex(builder, centre.add(on(u0, v1).scale(radius)), (float) u0, (float) v1);
            }
        }
    }

    /** A plate that leads in the middle and trails at its rim. */
    private static void bowl(BufferBuilder builder, Vec3 centre, Vec3 way, Vec3 side, Vec3 up, double radius) {
        for (int i = 0; i < RINGS; i++) {
            for (int j = 0; j < SPOKES; j++) {
                bowled(builder, centre, way, side, up, radius, i, j);
                bowled(builder, centre, way, side, up, radius, i + 1, j);
                bowled(builder, centre, way, side, up, radius, i + 1, j + 1);
                bowled(builder, centre, way, side, up, radius, i, j + 1);
            }
        }
    }

    private static void bowled(BufferBuilder builder, Vec3 centre, Vec3 way, Vec3 side, Vec3 up, double radius, int i, int j) {
        double r = i / (double) RINGS;
        double angle = Math.PI * 2.0D * j / SPOKES;
        double x = Math.cos(angle) * r * radius;
        double y = Math.sin(angle) * r * radius;
        Vec3 at = centre.add(side.scale(x)).add(up.scale(y)).subtract(way.scale(BOWL * radius * r * r));
        vertex(builder, at, (float) x, (float) y);
    }

    private static void circle(BufferBuilder builder, Vec3 camera, Crossing ring) {
        double thick = Math.min(0.55D, 0.18D + ring.radius() * 0.25D);
        for (int i = 0; i < CIRCLE; i++) {
            for (int k = 0; k < 4; k++) {
                int step = k == 1 || k == 2 ? i + 1 : i;
                double turn = step / (double) CIRCLE;
                Vec3 at = ring.on(turn).subtract(camera);
                Vec3 along = ring.on(turn + 0.01D).subtract(ring.on(turn - 0.01D));
                Vec3 across = along.cross(at);
                Vec3 wide = across.lengthSqr() < 1.0E-8D ? ring.axis() : across.normalize();
                float v = k < 2 ? -1.0F : 1.0F;
                vertex(builder, at.add(wide.scale(v * thick)), (float) turn, v);
            }
        }
    }
}
