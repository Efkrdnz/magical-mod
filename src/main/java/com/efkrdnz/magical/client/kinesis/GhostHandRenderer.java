package com.efkrdnz.magical.client.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.kinesis.ClientKinesisHands.Place;
import com.efkrdnz.magical.client.kinesis.ClientKinesisHands.Shown;
import com.efkrdnz.magical.client.kinesis.finish.FinishRenderer;
import com.efkrdnz.magical.entity.apex.AscensionEntity;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.HandStance;
import com.efkrdnz.magical.magic.kinesis.KinesisHold;
import com.efkrdnz.magical.magic.kinesis.finish.Fingers;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand.Phase;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The hands of Telekinesis, in the world: one round each thing held (two from World Lifter), two
 * great ones closing on a Clap, two before a wielder whose hands are empty, the two that lift an
 * Ascension, and those that stand ready ({@link ReadyHandsRenderer}). Drawn as a translucent model with vanilla's own render type and no shader.
 */
public final class GhostHandRenderer {
    /** What the hands are made of: their wielder's own, dark glass while they stand in Rend or hold by it, what is left of hands for Reap, bell metal for Resound, steel for Swordhand, or wood for a Puppeteer. */
    enum Look {
        GHOST("hand"), GLASS("hand_rend"), SPIRIT("hand_reap"), BELL("hand_resound"), STEEL("hand_steel"), WOOD("hand_puppet");

        private final ResourceLocation texture;

        Look(String name) {
            texture = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "textures/entity/kinesis/" + name + ".png");
        }

        static Look of(int wielder) {
            ClientReadyHands.Shown ready = ClientReadyHands.of(wielder);
            HandStance stance = ready != null && ready.payload.out() ? ready.stance() : null;
            Shown held = ClientKinesisHands.of(wielder);
            KinesisHold hold = held != null && held.phase() != Phase.AIR ? held.hold() : null;
            if (stance == HandStance.REND || hold == KinesisHold.REND) {
                return GLASS;
            }
            if (stance == HandStance.RESOUND || hold == KinesisHold.RESOUND) {
                return BELL;
            }
            if (stance == HandStance.SWORDHAND || hold == KinesisHold.SWORDHAND) {
                return STEEL;
            }
            if (stance == HandStance.PUPPETEER) {
                return WOOD;
            }
            return stance == HandStance.REAP || hold == KinesisHold.REAP ? SPIRIT : GHOST;
        }
    }

    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

    private static final int WHITE = 0xFFFFFF;
    private static final float LENS_ALPHA = 0.15F;
    private static final double CLAP_OPEN = 1.7D;
    private static final double CLAP_SPREAD_TICKS = 12.0D;
    private static final double CLAP_CLOSE_TICKS = 3.0D;
    private static final float ASCENSION_SCALE = 34.0F;
    private static final double ASCENSION_SIDE = 44.0D;

    private static GhostHandModel right;
    private static GhostHandModel left;

    private GhostHandRenderer() {}

    public static void render(RenderLevelStageEvent event, Minecraft minecraft) {
        for (Look look : Look.values()) {
            render(event, minecraft, look);
        }
        SwordhandRenderer.guests(minecraft, event.getPartialTick().getGameTimeDeltaPartialTick(false));
        SteelHands.pins(minecraft, event.getPartialTick().getGameTimeDeltaPartialTick(false));
        LongCutHands.blades(minecraft, event.getPartialTick().getGameTimeDeltaPartialTick(false));
        SwordhandRenderer.weapons(event.getPoseStack(), minecraft.renderBuffers().bufferSource(), event.getCamera().getPosition());
    }

    private static void render(RenderLevelStageEvent event, Minecraft minecraft, Look look) {
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        RenderType type = RenderType.entityTranslucent(look.texture);
        Frame frame = new Frame(event.getPoseStack(), buffers.getBuffer(type), event.getCamera().getPosition(), new ArrayList<>());
        boolean drawn = false;
        for (Shown shown : ClientKinesisHands.all()) {
            Entity caster = minecraft.level.getEntity(shown.payload.caster());
            if (caster != null && Look.of(caster.getId()) == look && !com.efkrdnz.magical.client.rend.ClientRift.hides(caster)) {
                hand(frame, minecraft, caster, shown, partial);
                drawn = true;
            }
        }
        for (ClientReadyHands.Shown ready : ClientReadyHands.all()) {
            if (Look.of(ready.payload.wielder()) == look) {
                drawn |= ReadyHandsRenderer.draw(frame, minecraft, ready, partial);
            }
        }
        drawn |= switch (look) {
            case GLASS -> RipRenderer.fists(frame, partial);
            case SPIRIT -> ReapHandsRenderer.others(frame, minecraft, partial);
            case BELL -> false;
            case STEEL -> SwordhandRenderer.hosts(frame, minecraft, partial);
            case WOOD -> PuppetHandsRenderer.weights(frame, partial) | PuppetHandsRenderer.giants(frame, minecraft, partial);
            case GHOST -> FinishRenderer.hands(frame, minecraft, partial) | ascensions(frame, minecraft, partial);
        };
        if (drawn) {
            buffers.endBatch(type);
        }
        if (!frame.later().isEmpty()) {
            Frame over = new Frame(frame.pose(), buffers.getBuffer(type), frame.camera(), List.of());
            frame.later().forEach(drawing -> drawing.accept(over));
            buffers.endBatch(type);
        }
    }

    private static boolean ascensions(Frame frame, Minecraft minecraft, float partial) {
        boolean drawn = false;
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof AscensionEntity ascension) {
                ascension(frame, ascension, partial);
                drawn = true;
            }
        }
        return drawn;
    }

    /** {@code later} is drawn over the rest of it: a fainter hand drawn with the others would hide what is behind it. */
    public record Frame(PoseStack pose, VertexConsumer consumer, Vec3 camera, List<Consumer<Frame>> later) {}

    private static void hand(Frame frame, Minecraft minecraft, Entity caster, Shown shown, float partial) {
        float presence = shown.presence(partial);
        if (presence <= 0.01F) {
            return;
        }
        Vec3 eye = caster.getEyePosition(partial);
        float age = shown.age + partial;
        Phase phase = shown.phase();
        if (phase == Phase.AIR) {
            empty(frame, eye, caster.getViewVector(partial), shown.payload.hands(), presence, age, caster == minecraft.getCameraEntity()
                    && minecraft.options.getCameraType().isFirstPerson());
            return;
        }
        if (phase == Phase.CLAP) {
            clap(frame, minecraft, eye, shown, presence, partial);
            return;
        }
        if (shown.push != null) {
            PushRenderer.draw(frame, caster, shown, caster == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson(), presence, partial);
            return;
        }
        if (ResoundHandsRenderer.held(frame, minecraft, caster, shown, presence, partial)
                || SteelHands.held(frame, minecraft, caster, shown, presence, partial)) {
            return;
        }
        boolean both = shown.payload.hands() == HandPair.BOTH;
        boolean rightFirst = shown.payload.hands() != HandPair.LEFT;
        int index = 0;
        for (Place place : shown.places) {
            Place now = live(minecraft, shown, place, partial);
            // Alternate sides so a ring of held things does not bristle one way.
            boolean onRight = index++ % 2 == 0 == rightFirst;
            grip(frame, eye, now, onRight, shown, presence, age, partial);
            if (both) {
                grip(frame, eye, now, !onRight, shown, presence, age + 7.0F, partial);
            }
        }
    }

    /** Where a held thing is this frame; a hand that is fading stays where it was. */
    static Place live(Minecraft minecraft, Shown shown, Place place, float partial) {
        if (shown.fading >= 0) {
            return place;
        }
        if (place.entityId() < 0) {
            return place.at(shown.lastMass.lerp(shown.mass, partial));
        }
        Entity entity = minecraft.level.getEntity(place.entityId());
        return entity == null ? place : place.at(entity.getPosition(partial).add(0.0D, entity.getBbHeight() * 0.5D, 0.0D));
    }

    private static void grip(Frame frame, Vec3 eye, Place place, boolean onRight, Shown shown, float presence, float age, float partial) {
        Vec3 ahead = place.centre().subtract(eye);
        Vec3 forward = ahead.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : ahead.normalize();
        Vec3 across = across(forward);
        float size = (float) Math.max(0.9D, Math.max(place.width(), place.height()) * 0.8D);
        HandPose pose = shown.fading >= 0 ? HandPose.of(shown.hold()) : HandPose.of(shown.hold(), shown.phase(), shown.phaseAge + partial);
        float curl = pose.curl() * presence;
        double gap = pose.gap();
        float tremble = pose.tremble() * size;
        ahead = ahead.add(Mth.sin(age * 2.9F) * tremble, Mth.cos(age * 3.7F) * tremble, 0.0D);
        if (shown.fading >= 0) {
            curl *= 0.4F;
            gap += 0.06D * shown.fading;
        }
        Vec3 palm = across.scale(onRight ? -0.8D : 0.8D).add(forward.scale(0.6D)).normalize();
        Vec3 at = eye.add(ahead).subtract(palm.scale(place.width() * gap + 0.14D * size));
        float twist = onRight ? pose.twist() : -pose.twist();
        Vec3 fingers = UP.scale(Mth.cos(twist)).add(palm.cross(UP).scale(Mth.sin(twist)));
        draw(frame, at, palm, fingers, size, curl, onRight, presence, age);
    }

    private static void clap(Frame frame, Minecraft minecraft, Vec3 eye, Shown shown, float presence, float partial) {
        Vec3 sum = Vec3.ZERO;
        double reach = 1.0D;
        for (Place place : shown.places) {
            Place now = live(minecraft, shown, place, partial);
            sum = sum.add(now.centre());
            reach = Math.max(reach, Math.max(now.width(), now.height()));
        }
        if (shown.places.isEmpty()) {
            return;
        }
        Vec3 middle = sum.scale(1.0D / shown.places.size());
        for (Place place : shown.places) {
            reach = Math.max(reach, place.centre().distanceTo(middle) * 2.0D);
        }
        Vec3 across = across(middle.subtract(eye).normalize());
        double t = shown.phaseAge + partial;
        double open = t < CLAP_SPREAD_TICKS ? CLAP_OPEN * Math.sqrt(t / CLAP_SPREAD_TICKS)
                : CLAP_OPEN * Math.max(0.0D, 1.0D - (t - CLAP_SPREAD_TICKS) / CLAP_CLOSE_TICKS);
        if (shown.fading >= 0) {
            open = 0.0D;
        }
        float size = (float) Mth.clamp(reach * 0.9D, 1.6D, 9.0D);
        double apart = 0.12D * size + open * (0.6D * size + 0.8D);
        draw(frame, middle.add(across.scale(apart)), across.scale(-1.0D), UP, size, 0.06F, true, presence, shown.age);
        draw(frame, middle.subtract(across.scale(apart)), across, UP, size, 0.06F, false, presence, shown.age);
    }

    /** Nothing held: two hands raised in front of the wielder, palms out. */
    private static void empty(Frame frame, Vec3 eye, Vec3 look, int hands, float presence, float age, boolean own) {
        Vec3 across = across(look);
        Vec3 up = across.cross(look);
        double out = own ? 0.95D : 0.75D;
        Vec3 middle = eye.add(look.scale(own ? 1.5D : 0.9D)).add(up.scale(-0.42D + Mth.sin(age * 0.09F) * 0.02D));
        float size = own ? 0.42F : 0.6F;
        if ((hands & HandPair.RIGHT) != 0) {
            draw(frame, middle.add(across.scale(out)), look, up, size, 0.14F, true, presence, age);
        }
        if ((hands & HandPair.LEFT) != 0) {
            draw(frame, middle.subtract(across.scale(out)), look, up, size, 0.14F, false, presence, age + 9.0F);
        }
    }

    /** Two hands the size of houses under the ground that is rising, palms to the sky. */
    private static void ascension(Frame frame, AscensionEntity entity, float partial) {
        float age = entity.tickCount + partial;
        float presence = Mth.clamp(age / 40.0F, 0.0F, 1.0F) * 0.8F;
        double lift = Mth.clamp((age - 20.0F) / 90.0F, 0.0F, 1.0F);
        Vec3 base = entity.getPosition(partial).add(0.0D, -6.0D + 15.0D * lift * lift * (3.0D - 2.0D * lift), 0.0D);
        Vec3 across = new Vec3(1.0D, 0.0D, 0.0D);
        draw(frame, base.add(across.scale(ASCENSION_SIDE)), UP, across.scale(-1.0D), ASCENSION_SCALE, 0.12F, true, presence, age * 0.4F);
        draw(frame, base.subtract(across.scale(ASCENSION_SIDE)), UP, across, ASCENSION_SCALE, 0.12F, false, presence, age * 0.4F);
    }

    /** A hand at the lens is a wall over the whole view, so one that close thins out. */
    static float nearFade(double distance, float size) {
        return Mth.clamp((float) (distance / size - 0.5D), LENS_ALPHA, 1.0F);
    }

    private static Vec3 across(Vec3 forward) {
        Vec3 across = forward.cross(UP);
        return across.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : across.normalize();
    }

    /** One hand at a place, its palm toward {@code palm} and its fingers as near {@code fingers} as that allows. */
    static void draw(Frame frame, Vec3 at, Vec3 palm, Vec3 fingers, float size, float curl, boolean rightHand, float alpha, float age) {
        draw(frame, at, palm, fingers, size, Fingers.curl(curl), curl, rightHand, alpha, age, WHITE);
    }

    /** The same, finger by finger and in a colour. */
    public static void draw(Frame frame, Vec3 at, Vec3 palm, Vec3 fingers, float size, Fingers joints, boolean rightHand, float alpha, float age, int rgb) {
        draw(frame, at, palm, fingers, size, joints, joints.closed(), rightHand, alpha, age, rgb);
    }

    private static void draw(Frame frame, Vec3 at, Vec3 palm, Vec3 fingers, float size, Fingers joints, float closed, boolean rightHand, float alpha,
            float age, int rgb) {
        if (right == null) {
            right = new GhostHandModel(false);
            left = new GhostHandModel(true);
        }
        Vector3f z = palm.scale(-1.0D).toVector3f().normalize();
        Vector3f y = fingers.toVector3f();
        y.sub(new Vector3f(z).mul(y.dot(z)));
        if (y.lengthSquared() < 1.0E-5F) {
            y.set(0.0F, 0.0F, 1.0F);
        }
        y.normalize();
        Vector3f x = new Vector3f(y).cross(z);
        PoseStack pose = frame.pose();
        pose.pushPose();
        pose.translate(at.x - frame.camera().x, at.y - frame.camera().y, at.z - frame.camera().z);
        pose.mulPose(new Quaternionf().setFromNormalized(new Matrix3f(x, y, z)));
        // ModelPart already draws in sixteenths; size 1 is a hand a little over a block tall.
        pose.scale(size, size, size);
        float shown = alpha * nearFade(at.distanceTo(frame.camera()), size);
        int color = Mth.clamp((int) (shown * 255.0F), 4, 255) << 24 | rgb;
        (rightHand ? right : left).pose(joints, age, closed).render(pose, frame.consumer(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color);
        pose.popPose();
    }
}
