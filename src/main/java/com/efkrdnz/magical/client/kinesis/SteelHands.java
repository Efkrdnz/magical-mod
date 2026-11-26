package com.efkrdnz.magical.client.kinesis;

import com.efkrdnz.magical.client.kinesis.ClientKinesisHands.Place;
import com.efkrdnz.magical.client.kinesis.ClientKinesisHands.Shown;
import com.efkrdnz.magical.client.kinesis.GhostHandRenderer.Frame;
import com.efkrdnz.magical.client.kinesis.ResoundHandsRenderer.Stand;
import com.efkrdnz.magical.entity.steel.PincushionEntity;
import com.efkrdnz.magical.magic.kinesis.KinesisHold;
import com.efkrdnz.magical.magic.kinesis.finish.Fingers;
import com.efkrdnz.magical.magic.kinesis.steel.PinPose;
import com.efkrdnz.magical.magic.kinesis.steel.PullPoint;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand.Phase;
import com.efkrdnz.magical.magic.skill.kinesis.steel.DrawnSword;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** The hands of the Swordhand Hold: a sword pulled out of a creature, ground pressed into one, and the pins ({@link PullPoint}, {@link PinPose}). */
final class SteelHands {
    private static final int WHITE = 0xFFFFFF;
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);
    /** Ticks the ground is being pressed, and from where on the hands take what they have made. */
    private static final float PRESSED = 24.0F;
    private static final double PIN = 2.6D;

    private SteelHands() {}

    /** True when this phase is one of theirs, and the hands have been drawn. */
    static boolean held(Frame frame, Minecraft minecraft, Entity caster, Shown shown, float presence, float partial) {
        if (shown.fading >= 0 || shown.places.isEmpty() || shown.phase() != Phase.DRAW || shown.hold() != KinesisHold.SWORDHAND) {
            return false;
        }
        Stand stand = Stand.of(caster, caster == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson(), partial);
        float t = shown.phaseAge + partial;
        float age = shown.age + partial;
        Place place = GhostHandRenderer.live(minecraft, shown, shown.places.getFirst(), partial);
        if (place.entityId() >= 0) {
            pull(frame, minecraft, stand, place, t, presence, age);
        } else {
            press(frame, stand, place, t, presence, age);
        }
        return true;
    }

    /** The one has it by the scruff, the other goes in and has the grip of what was in there. */
    private static void pull(Frame frame, Minecraft minecraft, Stand stand, Place place, float t, float presence, float age) {
        Vec3 forward = level(place.centre().subtract(stand.eye()));
        Vec3 right = forward.cross(UP);
        double tall = place.height();
        double wide = place.width();
        float size = (float) Mth.clamp(Math.max(wide, tall) * 0.72D, 0.8D, 2.6D);
        double strain = PullPoint.strain(t);
        Vec3 shake = right.scale(0.03D * size * strain * Mth.sin(age * 5.1F)).add(0.0D, 0.02D * size * strain * Mth.sin(age * 7.3F), 0.0D);
        // Held down while the other pulls up, and let go of when it is out.
        Vec3 scruff = place.centre().subtract(right.scale(wide * 0.5D + 0.12D * size)).add(0.0D, -0.02D * tall - 0.06D * size * strain, 0.0D).add(shake);
        GhostHandRenderer.draw(frame, scruff, right.add(forward.scale(0.35D)).normalize(), UP.add(forward.scale(0.4D)), size,
                Fingers.curl((float) (0.35D + 0.5D * Math.min(1.0D, t / 4.0F) * (1.0D - PullPoint.over(t)))), false, presence, age, WHITE);

        PullPoint at = PullPoint.of(t);
        Vec3 axis = UP.scale(0.92D).add(right.scale(0.3D)).subtract(forward.scale(0.22D)).normalize();
        double length = Mth.clamp(tall * 0.85D, 1.1D, 3.0D);
        Vec3 top = place.centre().add(0.0D, tall * 0.36D, 0.0D);
        Vec3 grip = top.add(axis.scale(at.out() * length)).add(shake.scale(1.4D));
        Vec3 blade = axis.scale(-1.0D);
        // Its flat to whoever pulls.
        Vec3 edge = right.scale(-1.0D);
        double over = PullPoint.over(t);
        if (over > 0.0D) {
            Vec3 home = stand.at(new Vec3(0.85D, 0.35D, 0.35D));
            Vec3 mid = grip.lerp(home, 0.5D).add(0.0D, 0.9D, 0.0D);
            grip = grip.lerp(mid, over).lerp(mid.lerp(home, over), over);
            Vec3 back = stand.way(new Vec3(0.25D, -0.45D, -0.85D)).normalize();
            blade = round(blade, right, Math.PI * 1.15D * over).lerp(back, over * over).normalize();
            edge = edge.lerp(UP, over);
        }
        edge = edge.subtract(blade.scale(edge.dot(blade))).normalize();
        double hand = size * 0.72D * (1.0D - 0.35D * over);
        if (at.closed() < 1.0D) {
            // It comes down with the fingers first.
            Vec3 palm = forward.add(right.scale(-0.2D)).normalize();
            Vec3 fingers = axis.scale(-1.0D);
            Vec3 down = grip.subtract(fingers.scale(0.55D * hand));
            GhostHandRenderer.draw(frame, down, palm, fingers, (float) hand, Fingers.curl((float) (0.05D + 0.75D * at.closed())), true, presence, age, WHITE);
        } else {
            SwordhandRenderer.hand(frame, grip, blade, edge, hand, 0.95D, true, presence, age);
        }
        Entity body = minecraft.level.getEntity(place.entityId());
        ItemStack sword = at.closed() >= 1.0D && body instanceof LivingEntity living ? DrawnSword.out(living) : ItemStack.EMPTY;
        if (!sword.isEmpty()) {
            SwordhandRenderer.add(sword, grip, blade, edge, (float) (length * (1.0D - 0.3D * over)), SwordhandRenderer.light(minecraft, place.centre().add(0.0D, tall * 0.5D, 0.0D)));
        }
    }

    private static Vec3 round(Vec3 way, Vec3 about, double angle) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        return way.scale(cos).add(about.cross(way).scale(sin)).add(about.scale(about.dot(way) * (1.0D - cos)));
    }

    /** Between two palms that rub it long, and then have it by the grip. */
    private static void press(Frame frame, Stand stand, Place place, float t, float presence, float age) {
        Vec3 forward = level(place.centre().subtract(stand.eye()));
        Vec3 right = forward.cross(UP);
        double u = Mth.clamp(t / PRESSED, 0.0F, 1.0F);
        float size = (float) Mth.clamp(Math.max(place.width(), 1.5D) * (0.62D - 0.22D * u), 0.8D, 3.2D);
        double off = place.width() * (0.5D - 0.25D * u) + 0.2D * size;
        double rub = Math.sin(t * 0.75D) * (0.18D + 0.25D * u) * size;
        double take = Mth.clamp((t - PRESSED) / 4.0F, 0.0F, 1.0F);
        for (boolean isRight : new boolean[] {false, true}) {
            double side = isRight ? 1.0D : -1.0D;
            Vec3 out = right.scale(side);
            Vec3 at = place.centre().add(out.scale(off * (1.0D - 0.6D * take))).add(0.0D, rub * side * (1.0D - take) - take * place.height() * 0.4D, 0.0D)
                    .add(right.scale(0.02D * size * Mth.sin(age * 6.1F)));
            GhostHandRenderer.draw(frame, at, out.scale(-1.0D).add(forward.scale(0.2D)).normalize(), UP.add(forward.scale(0.3D)), size,
                    Fingers.curl((float) (0.12D + 0.25D * u + 0.5D * take)), isRight, presence, age, WHITE);
        }
    }

    private static Vec3 level(Vec3 way) {
        Vec3 flat = new Vec3(way.x, 0.0D, way.z);
        return flat.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : flat.normalize();
    }

    /** Every sword that is on its way into something, in it, or on its way out. */
    static void pins(Minecraft minecraft, float partial) {
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof PincushionEntity pins) {
                Entity owner = minecraft.level.getEntity(pins.ownerId());
                Vec3 middle = pins.middle(partial);
                Vec3 from = owner == null ? middle.add(0.0D, 3.0D, 0.0D) : owner.getPosition(partial).add(0.0D, owner.getBbHeight() * 0.8D, 0.0D);
                Vec3 right = level(middle.subtract(from)).cross(UP);
                double t = pins.age(partial);
                double gone = Mth.clamp((t - pins.out() - PinPose.COMES_OUT) / PinPose.GONE, 0.0D, 1.0D);
                int count = pins.arms().size();
                int light = SwordhandRenderer.light(minecraft, middle.add(0.0D, 1.0D, 0.0D));
                for (int i = 0; i < count; i++) {
                    double spread = (i + 0.5D) / count * 2.0D - 1.0D;
                    Vec3 start = from.add(right.scale(1.6D * spread)).add(0.0D, 0.5D * (1.0D - spread * spread), 0.0D);
                    PinPose pose = PinPose.of(i, count, start, middle, pins.half(), PIN, t, pins.out());
                    double grown = Mth.clamp(t / PinPose.COMES, 0.35D, 1.0D);
                    SwordhandRenderer.add(pins.arms().get(i), pose.at(), pose.blade(), pose.edge(), (float) (PIN * grown * (1.0D - gone)), light);
                }
            }
        }
    }
}
