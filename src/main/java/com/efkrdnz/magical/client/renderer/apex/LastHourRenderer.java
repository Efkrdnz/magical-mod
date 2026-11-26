package com.efkrdnz.magical.client.renderer.apex;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.apex.LastHourEntity;
import com.efkrdnz.magical.magic.apex.LastHour;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Last Hour's light: the dial laid on the ground - rim, hub circle and the twelve spokes between
 * the sectors in brass - every sector's floor, the twelve Roman hours standing at the rim and turned
 * to whoever looks, and the two hands, each a tapering blade on the ground with a fin standing on it
 * so it reads edge-on from inside the dial. A sector's floor says what it is about to do: brass while
 * idle, hot and brightening as the minute hand comes for it, pale for the moments after it erupts,
 * and at the tolling every sector and the hub red but the one the hour hand points at, which is gold.
 * No shader of its own: four generated sprites ({@code scripts/last-hour-art.py}) on
 * {@link ApexSkyRenderType}, tinted, read off the same {@link LastHour} clock the server strikes by.
 */
public final class LastHourRenderer extends EntityRenderer<LastHourEntity, LastHourRenderer.State> {
    private static final ResourceLocation BAND = texture("band");
    private static final ResourceLocation FILL = texture("fill");
    private static final ResourceLocation HAND = texture("hand");
    private static final ResourceLocation NUMERALS = texture("numerals");
    static final int BRASS = LastHourEntity.BRASS;
    static final int WARNING = LastHourEntity.WARNING;
    static final int HOT = 0xFF7A2E;
    static final int PALE = 0xFFF1C2;
    static final int GOLD = 0xFFD86A;
    private static final int MINUTE = 0xFFE08A;
    private static final int HOUR = 0xC8902E;
    private static final int IDLE_ALPHA = 46;
    private static final int RING_SEGMENTS = 128;
    private static final int ARCS_PER_SECTOR = 8;
    private static final float LINE_HALF = 0.9F;
    private static final float SPOKE_HALF = 0.6F;
    /** Heights over the centre's level, so the layers never fight each other for a pixel. */
    private static final float FILL_Y = 0.08F;
    private static final float LINE_Y = 0.14F;
    private static final float HAND_Y = 0.3F;
    /** A struck sector stays pale this long. */
    private static final float STRUCK_GLOW = 24.0F;
    private static final float FADE_IN = 20.0F;
    private static final int NUMERAL_COLUMNS = 4;
    private static final int NUMERAL_ROWS = 3;

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "textures/entity/apex/last_hour_" + name + ".png");
    }

    public LastHourRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    protected AABB getBoundingBoxForCulling(LastHourEntity entity) {
        return entity.getBoundingBox().inflate(entity.radius() + 12.0D);
    }

    @Override
    public void extractRenderState(LastHourEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.time = entity.tickAt(entity.level().getGameTime()) + partialTick;
        state.times = entity.times();
        state.radius = (float) entity.radius();
        state.hub = (float) entity.hub();
        state.theta0 = (float) entity.theta0();
        state.midnight = entity.castPerk().equals("midnight");
        Vec3 camera = entityRenderDispatcher.camera.getPosition().subtract(entity.getPosition(partialTick));
        state.cameraX = (float) camera.x;
        state.cameraZ = (float) camera.z;
    }

    /** Up over the winding, whole until the stroke has been held, down through the silence. */
    static float fade(LastHour.Times times, float time) {
        if (time < FADE_IN) {
            return Mth.clamp(time / FADE_IN, 0.0F, 1.0F);
        }
        float silence = times.stroke() + LastHour.STROKE_HOLD;
        if (time > silence) {
            return Mth.clamp(1.0F - (time - silence) / LastHour.SILENCE, 0.0F, 1.0F);
        }
        return 1.0F;
    }

    @Override
    public void render(State state, PoseStack pose, MultiBufferSource buffer, int packedLight) {
        LastHour.Times times = state.times;
        float fade = times == null ? 0.0F : fade(times, state.time);
        if (fade > 0.0F) {
            // one buffer per drawing, asked for only after the last is done with
            fills(buffer.getBuffer(ApexSkyRenderType.of(FILL)), pose, state, fade);
            lines(buffer.getBuffer(ApexSkyRenderType.of(BAND)), pose, state, fade);
            numerals(buffer.getBuffer(ApexSkyRenderType.of(NUMERALS)), pose, state, fade);
            VertexConsumer hands = buffer.getBuffer(ApexSkyRenderType.of(HAND));
            boolean tolling = state.time >= times.tollFrom();
            hand(hands, pose, (float) LastHour.hourAngle(state.theta0, times, state.time), state.radius * 0.55F,
                    Math.max(2.4F, state.radius * 0.045F), tolling ? GOLD : HOUR, PrismCircleMesh.alpha(240, fade));
            hand(hands, pose, (float) LastHour.minuteAngle(state.theta0, times, state.time), state.radius * 0.92F,
                    Math.max(1.6F, state.radius * 0.03F), MINUTE, PrismCircleMesh.alpha(240, fade));
        }
        super.render(state, pose, buffer, packedLight);
    }

    /**
     * What a sector's floor shows at this moment, as {colour, alpha before the fade}. The hub reads
     * as a sector the stroke strikes ({@code safe} false) once the hour tolls, and brass before.
     */
    static int[] sectorLook(LastHour.Times times, float time, int sector) {
        return sectorLook(times, time, sector, false);
    }

    static int[] sectorLook(LastHour.Times times, float time, int sector, boolean midnight) {
        if (time >= times.tollFrom()) {
            return tollLook(times, time, !midnight && sector == LastHour.strokeSafe());
        }
        int tick = Mth.floor(time);
        int turn = LastHour.turnAt(times, tick);
        if (turn < 0) {
            return new int[] {BRASS, IDLE_ALPHA};
        }
        if (LastHour.lastStruck(times, tick) == sector) {
            float since = time - LastHour.eruptionTick(times, turn, sector);
            if (since >= 0.0F && since < STRUCK_GLOW) {
                return new int[] {PALE, Math.round(200 - 140 * since / STRUCK_GLOW)};
            }
        }
        if (LastHour.armedSector(times, tick) == sector) {
            float step = times.turnTicks()[turn] / (float) LastHour.SECTORS;
            float until = LastHour.eruptionTick(times, turn, sector) - time;
            float near = Mth.clamp(1.0F - until / Math.max(1.0F, step), 0.0F, 1.0F);
            return new int[] {HOT, Math.round(70 + 130 * near)};
        }
        return new int[] {BRASS, IDLE_ALPHA};
    }

    /** From the tolling on: red pulsing until the stroke, then pale and fading where it struck; the safe hour gold throughout. */
    static int[] tollLook(LastHour.Times times, float time, boolean safe) {
        if (safe) {
            return new int[] {GOLD, 170};
        }
        if (time >= times.stroke()) {
            float since = Mth.clamp((time - times.stroke()) / LastHour.STROKE_HOLD, 0.0F, 1.0F);
            return new int[] {PALE, Math.round(230 - 150 * since)};
        }
        float pulse = 0.5F + 0.5F * Mth.sin((time - times.tollFrom()) * 0.6F);
        return new int[] {WARNING, Math.round(110 + 80 * pulse)};
    }

    /** Every sector's floor from the hub to the rim, and the hub's own while the hour tolls. */
    private static void fills(VertexConsumer consumer, PoseStack pose, State state, float fade) {
        float half = (float) LastHour.SECTOR * 0.5F;
        for (int j = 0; j < LastHour.SECTORS; j++) {
            int[] look = sectorLook(state.times, state.time, j, state.midnight);
            float centre = state.theta0 + j * (float) LastHour.SECTOR;
            arc(consumer, pose, centre - half, centre + half, state.hub, state.radius, FILL_Y, look[0],
                    PrismCircleMesh.alpha(look[1], fade), ARCS_PER_SECTOR, 3.0F);
        }
        if (state.time >= state.times.tollFrom()) {
            int[] hub = tollLook(state.times, state.time, false);
            arc(consumer, pose, 0.0F, Mth.TWO_PI, 0.4F, state.hub, FILL_Y, hub[0], PrismCircleMesh.alpha(hub[1], fade), 32, 3.0F);
        }
    }

    /** The rim, the hub's circle and the twelve spokes, in brass, the band's dark lips along both edges. */
    private static void lines(VertexConsumer consumer, PoseStack pose, State state, float fade) {
        int alpha = PrismCircleMesh.alpha(225, fade);
        arc(consumer, pose, 0.0F, Mth.TWO_PI, state.radius - LINE_HALF, state.radius + LINE_HALF, LINE_Y, BRASS, alpha,
                RING_SEGMENTS, 64.0F);
        arc(consumer, pose, 0.0F, Mth.TWO_PI, state.hub - LINE_HALF, state.hub + LINE_HALF, LINE_Y, BRASS, alpha, 48, 16.0F);
        for (int j = 0; j < LastHour.SECTORS; j++) {
            float a = state.theta0 + (j + 0.5F) * (float) LastHour.SECTOR;
            strip(consumer, pose, a, state.hub, state.radius, SPOKE_HALF, LINE_Y, BRASS, alpha, true);
        }
    }

    /**
     * The twelve hours, standing just inside the rim over their sectors and turned about the vertical
     * to whoever looks, so none is ever read mirrored. Sector 0 is XII and the sheet runs I to XII.
     */
    private static void numerals(VertexConsumer consumer, PoseStack pose, State state, float fade) {
        float half = Math.max(2.0F, state.radius * 0.04F);
        float reach = state.radius - half * 1.6F;
        int alpha = PrismCircleMesh.alpha(240, fade);
        for (int j = 0; j < LastHour.SECTORS; j++) {
            int[] look = sectorLook(state.times, state.time, j);
            int colour = look[0] == BRASS ? PALE : look[0];
            float angle = state.theta0 + j * (float) LastHour.SECTOR;
            float cx = Mth.cos(angle) * reach;
            float cz = Mth.sin(angle) * reach;
            float fx = state.cameraX - cx;
            float fz = state.cameraZ - cz;
            float length = Mth.sqrt(fx * fx + fz * fz);
            if (length < 1.0E-3F) {
                continue;
            }
            // the viewer's right is up x (toward the camera)
            float rx = fz / length;
            float rz = -fx / length;
            int cell = (j + LastHour.SECTORS - 1) % LastHour.SECTORS;
            float u0 = (cell % NUMERAL_COLUMNS) / (float) NUMERAL_COLUMNS;
            float v0 = (cell / NUMERAL_COLUMNS) / (float) NUMERAL_ROWS;
            float u1 = u0 + 1.0F / NUMERAL_COLUMNS;
            float v1 = v0 + 1.0F / NUMERAL_ROWS;
            float bottom = 0.4F;
            float top = bottom + half * 2.0F;
            int red = colour >> 16 & 255;
            int green = colour >> 8 & 255;
            int blue = colour & 255;
            consumer.addVertex(pose.last(), cx - rx * half, bottom, cz - rz * half).setUv(u0, v1).setColor(red, green, blue, alpha);
            consumer.addVertex(pose.last(), cx + rx * half, bottom, cz + rz * half).setUv(u1, v1).setColor(red, green, blue, alpha);
            consumer.addVertex(pose.last(), cx + rx * half, top, cz + rz * half).setUv(u1, v0).setColor(red, green, blue, alpha);
            consumer.addVertex(pose.last(), cx - rx * half, top, cz - rz * half).setUv(u0, v0).setColor(red, green, blue, alpha);
        }
    }

    /** A hand: a blade lying on the ground from the centre out, and a fin standing along it. */
    private static void hand(VertexConsumer consumer, PoseStack pose, float angle, float length, float half, int colour, int alpha) {
        strip(consumer, pose, angle, 0.0F, length, half, HAND_Y, colour, alpha, false);
        float tipX = Mth.cos(angle) * length;
        float tipZ = Mth.sin(angle) * length;
        float height = half * 1.6F;
        int red = colour >> 16 & 255;
        int green = colour >> 8 & 255;
        int blue = colour & 255;
        // the hand's taper runs across u from its centre line (0.5) to its edge (0), so the fin narrows toward the tip
        consumer.addVertex(pose.last(), 0.0F, HAND_Y, 0.0F).setUv(0.5F, 0.0F).setColor(red, green, blue, alpha);
        consumer.addVertex(pose.last(), 0.0F, HAND_Y + height, 0.0F).setUv(0.0F, 0.0F).setColor(red, green, blue, alpha);
        consumer.addVertex(pose.last(), tipX, HAND_Y + height, tipZ).setUv(0.0F, 1.0F).setColor(red, green, blue, alpha);
        consumer.addVertex(pose.last(), tipX, HAND_Y, tipZ).setUv(0.5F, 1.0F).setColor(red, green, blue, alpha);
    }

    /**
     * A strip lying level along {@code angle} from {@code from} to {@code to}: with {@code vAcross}
     * the texture's v runs across it (the band, lips along both edges), otherwise along it (a hand, base to tip).
     */
    private static void strip(VertexConsumer consumer, PoseStack pose, float angle, float from, float to, float half, float y,
            int colour, int alpha, boolean vAcross) {
        float dx = Mth.cos(angle);
        float dz = Mth.sin(angle);
        float sx = -dz;
        float sz = dx;
        int red = colour >> 16 & 255;
        int green = colour >> 8 & 255;
        int blue = colour & 255;
        // corners in order: start left, start right, end right, end left; (across, along) in texture space
        float length = vAcross ? (to - from) / 4.0F : 1.0F;
        float[][] uv = vAcross
                ? new float[][] {{0.0F, 0.0F}, {0.0F, 1.0F}, {length, 1.0F}, {length, 0.0F}}
                : new float[][] {{0.0F, 0.0F}, {1.0F, 0.0F}, {1.0F, 1.0F}, {0.0F, 1.0F}};
        corner(consumer, pose, dx * from - sx * half, y, dz * from - sz * half, uv[0][0], uv[0][1], red, green, blue, alpha);
        corner(consumer, pose, dx * from + sx * half, y, dz * from + sz * half, uv[1][0], uv[1][1], red, green, blue, alpha);
        corner(consumer, pose, dx * to + sx * half, y, dz * to + sz * half, uv[2][0], uv[2][1], red, green, blue, alpha);
        corner(consumer, pose, dx * to - sx * half, y, dz * to - sz * half, uv[3][0], uv[3][1], red, green, blue, alpha);
    }

    private static void corner(VertexConsumer consumer, PoseStack pose, float x, float y, float z, float u, float v,
            int red, int green, int blue, int alpha) {
        consumer.addVertex(pose.last(), x, y, z).setUv(u, v).setColor(red, green, blue, alpha);
    }

    /** An annular arc lying level at {@code y}, v from the inner reach (0) to the outer (1), u repeating {@code uRepeat} times round it. */
    private static void arc(VertexConsumer consumer, PoseStack pose, float from, float to, float inner, float outer, float y,
            int colour, int alpha, int segments, float uRepeat) {
        int red = colour >> 16 & 255;
        int green = colour >> 8 & 255;
        int blue = colour & 255;
        for (int i = 0; i < segments; i++) {
            float a = from + (to - from) * i / segments;
            float b = from + (to - from) * (i + 1) / segments;
            float ca = Mth.cos(a);
            float sa = Mth.sin(a);
            float cb = Mth.cos(b);
            float sb = Mth.sin(b);
            float u0 = uRepeat * i / segments;
            float u1 = uRepeat * (i + 1) / segments;
            corner(consumer, pose, ca * inner, y, sa * inner, u0, 0.0F, red, green, blue, alpha);
            corner(consumer, pose, ca * outer, y, sa * outer, u0, 1.0F, red, green, blue, alpha);
            corner(consumer, pose, cb * outer, y, sb * outer, u1, 1.0F, red, green, blue, alpha);
            corner(consumer, pose, cb * inner, y, sb * inner, u1, 0.0F, red, green, blue, alpha);
        }
    }

    public static final class State extends EntityRenderState {
        private float time;
        private LastHour.Times times;
        private float radius = (float) LastHour.RADIUS_BASE;
        private float hub;
        private float theta0;
        private float cameraX;
        private float cameraZ;
        private boolean midnight;
    }
}
