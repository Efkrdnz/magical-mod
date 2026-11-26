package com.efkrdnz.magical.client.kinesis;

import com.efkrdnz.magical.client.kinesis.GhostHandRenderer.Frame;
import com.efkrdnz.magical.client.kinesis.ResoundHandsRenderer.Stand;
import com.efkrdnz.magical.client.kinesis.finish.ClientFinishers;
import com.efkrdnz.magical.client.kinesis.finish.ClientFinishers.Steel;
import com.efkrdnz.magical.client.swordhand.ClientSwordhand;
import com.efkrdnz.magical.client.swordhand.ClientSwordhand.Act;
import com.efkrdnz.magical.client.swordhand.ClientSwordhand.Arms;
import com.efkrdnz.magical.client.swordhand.ClientSwordhand.Slit;
import com.efkrdnz.magical.client.swordhand.DrawnBows;
import com.efkrdnz.magical.client.swordhand.HostSlits;
import com.efkrdnz.magical.client.swordhand.WeaponDraw;
import com.efkrdnz.magical.client.swordhand.WeaponDraw.Cover;
import com.efkrdnz.magical.entity.steel.LongCutEntity;
import com.efkrdnz.magical.entity.steel.SwordHostEntity;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.ReadyPose;
import com.efkrdnz.magical.magic.kinesis.SlamPoint;
import com.efkrdnz.magical.magic.kinesis.finish.Fingers;
import com.efkrdnz.magical.magic.kinesis.finish.Finisher;
import com.efkrdnz.magical.magic.kinesis.steel.BladePose;
import com.efkrdnz.magical.magic.kinesis.steel.Cut;
import com.efkrdnz.magical.magic.kinesis.steel.EdgePose;
import com.efkrdnz.magical.magic.kinesis.steel.GuestPose;
import com.efkrdnz.magical.magic.kinesis.steel.HostPose;
import com.efkrdnz.magical.magic.kinesis.steel.LongPose;
import com.efkrdnz.magical.magic.kinesis.steel.Swordhand;
import com.efkrdnz.magical.magic.kinesis.steel.WeaponKind;
import com.efkrdnz.magical.magic.skill.kinesis.steel.SwordWeapons;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** The hands of Swordhand, the weapons in them, and the line each swing leaves in the air ({@link BladePose}). */
final class SwordhandRenderer {
    private static final int WHITE = 0xFFFFFF;
    /** Where a grip is in a hand, out of its palm and along its fingers, for a hand of size 1. */
    private static final double OFF_PALM = 0.17D;
    private static final double UP_FINGERS = 0.14D;
    /** And how far under one hand the other is. */
    private static final double UNDER = 0.62D;
    /** A swing is sampled so often, in ticks, over so much of it either side of its blow. */
    private static final double STEP = 0.2D;
    private static final double BEFORE = 1.8D;
    private static final double AFTER = 1.8D;
    private static final double BASE = 0.3D;
    /** The ring a thrust leaves: its radius, in blades, and how many pieces it is of. */
    private static final double HOLE = 0.3D;
    private static final double THROUGH = 0.7D;
    /** And the one two palms leave. */
    private static final double RING = 1.1D;
    /** The one a sword leaves that is home. */
    private static final double CLICK = 0.55D;
    private static final int ROUND = 28;
    /** The weapon is never so dark that it is not seen, at night or underground. */
    private static final int LEAST_LIGHT = 7;

    /** A hand of the Host, and how soon it is there. */
    private static final float HOST_HAND = 0.46F;
    private static final float HOST_COMES = 6.0F;

    private record Weapon(ItemStack stack, WeaponKind kind, Vec3 at, Vec3 blade, Vec3 edge, float length, int light, Cover cover) {}

    private static final List<Weapon> WEAPONS = new ArrayList<>();

    private SwordhandRenderer() {}

    /** True when this hand has a weapon, or is at something with one, and so has been drawn here. */
    static boolean draw(Frame frame, Minecraft minecraft, Entity wielder, boolean right, Vec3 post, ReadyPose stood, float rest, boolean own, float presence, float age, float partial) {
        int side = right ? HandPair.RIGHT : HandPair.LEFT;
        Arms arms = ClientSwordhand.arms(wielder.getId());
        Act act = ClientSwordhand.act(wielder.getId(), side);
        if (act != null && act.cut == Cut.FALL) {
            LongCutEntity falling = LongCutHands.of(minecraft, wielder.getId());
            if (falling == null || falling.cut() == null) {
                return false;
            }
            Stand stand = Stand.of(wielder, own, partial);
            BladePose home = BladePose.of(Cut.FALL, WeaponKind.SWORD, 0.0D, new BladePose.Frame(stand.local(post), rest, 1.0D, 1.0D, 0.0D, null, 0.0D), right);
            onBlade(frame, falling, stand, home, right, presence, age, partial);
            return true;
        }
        if (arms != null && !right && arms.kind(HandPair.RIGHT) == WeaponKind.GROUND && (act == null || act.cut == Cut.FOLLOW)) {
            under(frame, minecraft, wielder, arms, post, rest, own, presence, age, partial);
            return true;
        }
        if (arms == null || act == null && (arms.stack(side).isEmpty() || arms.isOut(side))) {
            return false;
        }
        Cut cut = act == null ? Cut.NONE : act.cut;
        // A hand on a string is at another hand's bow.
        boolean isOnString = cut == Cut.STRING || cut == Cut.LOOSE && act.drawn < 0.0F;
        int of = isOnString ? HandPair.BOTH & ~side : side;
        WeaponKind kind = arms.kind(of);
        Stand stand = Stand.of(wielder, own, partial);
        double blade = SwordWeapons.blade(arms.stack(of), arms.rung(), arms.size());
        double reach = Swordhand.reach(blade, cut, kind);
        double t = act == null ? 0.0D : act.age(partial);
        LongCutEntity growing = cut == Cut.GROW ? LongCutHands.of(minecraft, wielder.getId()) : null;
        Vec3 mark = cut == Cut.SLAM ? stand.local(SlamPoint.of(minecraft.level, wielder, stand.eye(), stand.look(), reach)) : null;
        double drawn = growing != null ? growing.charge(partial) : cut == Cut.LOOSE ? act.drawn : cut == Cut.AIM || cut == Cut.STRING ? Swordhand.drawn(kind, (int) t) : 0.0D;
        if (growing != null) {
            t = growing.grown(partial);
        }
        BladePose.Frame held = new BladePose.Frame(stand.local(post), rest, blade, reach, act == null ? 0.0D : act.total, mark, drawn);
        // The string is gone from under the hand that was on it, which goes home.
        BladePose pose = BladePose.of(isOnString && cut == Cut.LOOSE ? Cut.STRING : cut, kind, isOnString && cut == Cut.LOOSE ? Math.max(0.0D, 5.0D - 1.5D * t) : t, held, right);
        if (growing != null && growing.cut() != null) {
            onBlade(frame, growing, stand, pose, right, presence, age, partial);
            return true;
        }
        if (cut == Cut.FINISH) {
            finish(frame, minecraft, wielder, arms, act, kind, held, stand, right, presence, age, partial);
            return true;
        }
        hand(frame, stand, pose, right, presence, age);
        if (cut == Cut.CATCH) {
            // What the hands held hangs in the air while they are at it.
            if (!arms.stack(side).isEmpty() && !arms.isOut(side)) {
                weapon(minecraft, wielder, arms.stack(side), kind, Cut.NONE, 0.0D, stand, BladePose.of(Cut.NONE, kind, 0.0D, held, right), presence, 0.0D);
            }
            if (right) {
                caught(minecraft, wielder, stand, presence, partial);
                if (t >= cut.lands() && act.slit().seenTo < 0.0D) {
                    hole(act.slit(), stand.at(GuestPose.PALMS), stand.look(), RING, minecraft.level.getGameTime() + partial);
                    act.slit().seenTo = t;
                }
            }
            return true;
        }
        boolean isThrown = arms.isOut(side) && cut != Cut.RAISE;
        if (pose.held() && !isOnString && !isThrown) {
            weapon(minecraft, wielder, arms.stack(side), kind, cut, t, stand, pose, presence, drawn);
        }
        if (act != null && cut.isSwing()) {
            slit(minecraft, act, kind, held, stand, right, t, partial);
        }
        return true;
    }

    /** At a body that dies of their swords. */
    private static void finish(Frame frame, Minecraft minecraft, Entity wielder, Arms arms, Act act, WeaponKind kind, BladePose.Frame held, Stand stand, boolean right,
            float presence, float age, float partial) {
        int side = right ? HandPair.RIGHT : HandPair.LEFT;
        Steel steel = ClientFinishers.steel(wielder.getId(), partial);
        boolean isArmed = !arms.stack(side).isEmpty() && !arms.isOut(side);
        BladePose rest = BladePose.of(Cut.NONE, kind, 0.0D, held, right);
        if (steel == null) {
            hand(frame, stand, rest, right, presence, age);
            hangs(minecraft, wielder, arms.stack(side), kind, stand, rest, isArmed ? presence : 0.0F);
            return;
        }
        double t = steel.ticks();
        if (steel.finisher() == Finisher.QUARTER) {
            // The left comes down first.
            double lands = right ? steel.second() : steel.first();
            DoubleFunction<BladePose> at = when -> EdgePose.quarter(when, lands, act.before, kind, held, right);
            BladePose pose = at.apply(t);
            hand(frame, stand, pose, right, presence, age);
            hangs(minecraft, wielder, arms.stack(side), kind, stand, pose, isArmed ? presence : 0.0F);
            line(minecraft, act, lands, AFTER, t, at, stand, partial);
            return;
        }
        // The one that made the cut, of two; the right one if neither did.
        Act other = ClientSwordhand.act(wielder.getId(), HandPair.BOTH & ~side);
        boolean isBlade = act.before.isSwing() || right && (other == null || !other.before.isSwing());
        if (!isBlade) {
            hand(frame, stand, EdgePose.fist(t, held, right), right, presence, age);
            hangs(minecraft, wielder, arms.stack(side), kind, stand, rest, isArmed ? presence : 0.0F);
            return;
        }
        if (steel.finisher() == Finisher.IMPALE || steel.finisher() == Finisher.SKEWER) {
            ClientFinishers.Skewered on = ClientFinishers.skewered(wielder.getId(), partial);
            if (on != null) {
                Vec3 eye = stand.eye();
                BladePose pose = EdgePose.point(t, act.before, kind, held, right, stand.local(on.grip()), stand.local(eye.add(on.blade())), stand.local(eye.add(on.edge())));
                hand(frame, stand, pose, right, presence, age);
                if (isArmed) {
                    // As long as the row it is through: blended in with the thrust, and back to itself going home.
                    double through = Math.max(pose.length(), on.reach());
                    double share = Math.min(1.0D, t / 6.0D) * (1.0D - Math.max(0.0D, Math.min(1.0D, (t - 35.0D) / 9.0D)));
                    float length = (float) (pose.length() + (through - pose.length()) * share);
                    WEAPONS.add(new Weapon(arms.stack(side), kind, stand.at(pose.at()), stand.way(pose.blade()), stand.way(pose.edge()), length * presence,
                            light(minecraft, wielder.getEyePosition()), null));
                }
                return;
            }
        }
        EdgePose edge = EdgePose.sheathe(t, act.before, kind, held, right);
        BladePose pose = edge.pose();
        hand(frame, stand, pose, right, presence, age);
        if (isArmed) {
            Cover cover = edge.mouth() == null ? null : new Cover(stand.at(edge.mouth()).subtract(stand.at(pose.at())), stand.way(edge.into()));
            WEAPONS.add(new Weapon(arms.stack(side), kind, stand.at(pose.at()), stand.way(pose.blade()), stand.way(pose.edge()), (float) pose.length() * presence,
                    light(minecraft, wielder.getEyePosition()), cover));
        }
        if (t >= EdgePose.HOME && act.slit().seenTo < 0.0D) {
            hole(act.slit(), stand.at(EdgePose.mouth(right)), stand.look(), CLICK, minecraft.level.getGameTime() + partial);
            act.slit().seenTo = t;
        }
    }

    private static void hangs(Minecraft minecraft, Entity wielder, ItemStack stack, WeaponKind kind, Stand stand, BladePose pose, float presence) {
        if (presence > 0.0F) {
            weapon(minecraft, wielder, stack, kind, Cut.NONE, 0.0D, stand, pose, presence, 0.0D);
        }
    }

    /** The swords of a Host that are in somebody, each with its hand; and those that are nobody's. */
    private static boolean pinned(Frame frame, Minecraft minecraft, double now, float partial) {
        List<ClientFinishers.Pinned> all = ClientFinishers.pinned(partial);
        for (int i = 0; i < all.size(); i++) {
            ClientFinishers.Pinned one = all.get(i);
            HostPose stands = one.stands();
            double weight = stands == null ? 1.0D : one.pin().weight();
            Vec3 at = stands == null ? one.pin().at() : stands.at().lerp(one.pin().at(), weight);
            Vec3 blade = stands == null ? one.pin().blade() : between(stands.blade(), one.pin().blade(), weight);
            Vec3 square = blade.cross(new Vec3(0.0D, 1.0D, 0.0D));
            Vec3 edge = square.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : square.normalize();
            double length = (one.length() + (one.reach() - one.length()) * weight) * (stands == null ? one.pin().length() : 1.0D);
            if (length < 0.05D) {
                continue;
            }
            hand(frame, at, blade, edge, HOST_HAND * Math.min(1.0D, length), 0.95D, i % 2 == 0, (float) (stands == null ? one.pin().length() : 1.0D), (float) (now % 1000.0D) + i * 3.0F);
            WEAPONS.add(new Weapon(one.stack(), SwordWeapons.kind(one.stack()), at, blade, edge, (float) length, light(minecraft, at), null));
        }
        return !all.isEmpty();
    }

    private static Vec3 between(Vec3 from, Vec3 to, double u) {
        Vec3 way = from.lerp(to, u);
        return way.lengthSqr() < 1.0E-4D ? to : way.normalize();
    }

    /** The left hand of one that has ground in both: under the other, wherever that is. */
    private static void under(Frame frame, Minecraft minecraft, Entity wielder, Arms arms, Vec3 post, float rest, boolean own, float presence, float age, float partial) {
        Act act = ClientSwordhand.act(wielder.getId(), HandPair.RIGHT);
        Cut cut = act == null ? Cut.NONE : act.cut;
        Stand stand = Stand.of(wielder, own, partial);
        double blade = SwordWeapons.blade(arms.stack(HandPair.RIGHT), arms.rung(), arms.size());
        double reach = Swordhand.reach(blade, cut, WeaponKind.GROUND);
        Vec3 mark = cut == Cut.SLAM ? stand.local(SlamPoint.of(minecraft.level, wielder, stand.eye(), stand.look(), reach)) : null;
        Vec3 home = stand.local(post);
        BladePose.Frame held = new BladePose.Frame(new Vec3(-home.x, home.y, home.z), rest, blade, reach, act == null ? 0.0D : act.total, mark, 0.0D);
        BladePose pose = BladePose.of(cut, WeaponKind.GROUND, act == null ? 0.0D : act.age(partial), held, true);
        Vec3 lies = stand.way(pose.blade());
        hand(frame, stand.at(pose.at()).subtract(lies.scale(UNDER * pose.hand())), lies, stand.way(pose.edge()), pose.hand(), pose.closed(), false, presence, age);
    }

    private static void hand(Frame frame, Stand stand, BladePose pose, boolean right, float presence, float age) {
        double bob = (1.0D - pose.weight()) * 0.02D * Mth.sin(age * 0.09F + (right ? 0.0F : 1.7F));
        hand(frame, stand.at(pose.at()).add(0.0D, bob, 0.0D), stand.way(pose.blade()), stand.way(pose.edge()), pose.hand(), pose.closed(), right, presence, age);
    }

    /** One that is on a grip there, its knuckles to the edge. */
    static void hand(Frame frame, Vec3 grip, Vec3 blade, Vec3 edge, double size, double closed, boolean right, float presence, float age) {
        Vec3 palm = right ? blade.cross(edge) : edge.cross(blade);
        Vec3 at = grip.subtract(palm.scale(OFF_PALM * size)).subtract(edge.scale(UP_FINGERS * size));
        GhostHandRenderer.draw(frame, at, palm, edge, (float) size, Fingers.curl((float) closed), right, presence, age, WHITE);
    }

    /** Both on the blade that falls, until it is nothing any more. */
    private static void onBlade(Frame frame, LongCutEntity cut, Stand stand, BladePose home, boolean right, float presence, float age, float partial) {
        double size = LongPose.hand(cut.charge(partial));
        LongCutHands.Grip held = LongCutHands.grip(cut, stand, partial);
        if (!right) {
            held = new LongCutHands.Grip(held.at().subtract(held.blade().scale(UNDER * size)), held.blade(), held.edge());
        }
        double let = LongCutHands.let(cut, partial);
        LongCutHands.Grip now = held.toward(new LongCutHands.Grip(stand.at(home.at()), stand.way(home.blade()), stand.way(home.edge())), let);
        hand(frame, now.at(), now.blade(), now.edge(), size + (home.hand() - size) * let, home.closed(), right, presence, age);
    }

    static void add(ItemStack stack, Vec3 at, Vec3 blade, Vec3 edge, float length, int light) {
        WEAPONS.add(new Weapon(stack, SwordWeapons.kind(stack), at, blade, edge, length, light, null));
    }

    private static void weapon(Minecraft minecraft, Entity wielder, ItemStack stack, WeaponKind kind, Cut cut, double t, Stand stand, BladePose pose,
            float presence, double drawn) {
        ItemStack shown = cut == Cut.AIM ? DrawnBows.of(stack, kind, drawn) : stack;
        WEAPONS.add(new Weapon(shown, kind, stand.at(pose.at()), stand.way(pose.blade()), stand.way(pose.edge()), (float) pose.length() * presence,
                light(minecraft, wielder.getEyePosition()), null));
    }

    static int light(Minecraft minecraft, Vec3 at) {
        int light = LevelRenderer.getLightColor(minecraft.level, BlockPos.containing(at));
        return (light >> 20 & 15) << 20 | Math.max(LEAST_LIGHT, light >> 4 & 15) << 4;
    }

    // ---- what is not their own ----

    private static void caught(Minecraft minecraft, Entity wielder, Stand stand, float presence, float partial) {
        ClientSwordhand.Caught caught = ClientSwordhand.caught(wielder.getId());
        if (caught == null) {
            return;
        }
        GuestPose pose = GuestPose.caught(caught.age(partial));
        WEAPONS.add(new Weapon(caught.blade.stack(), caught.blade.kind(), stand.at(pose.at()), stand.way(pose.blade()), stand.way(pose.edge()),
                (float) pose.length() * presence, light(minecraft, wielder.getEyePosition()), null));
    }

    /** The fan behind a back. */
    static void guests(Minecraft minecraft, float partial) {
        double now = minecraft.level.getGameTime() + partial;
        ClientSwordhand.guests().forEach((id, guests) -> {
            Entity wielder = minecraft.level.getEntity(id);
            if (wielder == null || wielder.isSpectator()) {
                return;
            }
            float yaw = wielder instanceof LivingEntity living ? Mth.rotLerp(partial, living.yBodyRotO, living.yBodyRot) : wielder.getViewYRot(partial);
            Vec3 side = ReadyPose.right(yaw);
            Vec3 ahead = ReadyPose.ahead(yaw);
            for (int i = 0; i < guests.standing.size(); i++) {
                GuestPose pose = GuestPose.fan(i, guests.standing.size(), wielder.getBbHeight(), now);
                Vec3 at = wielder.getPosition(partial).add(way(pose.at(), side, ahead));
                WEAPONS.add(new Weapon(guests.standing.get(i).stack(), guests.standing.get(i).kind(), at, way(pose.blade(), side, ahead), way(pose.edge(), side, ahead),
                        (float) pose.length(), light(minecraft, at), null));
            }
        });
    }

    private static Vec3 way(Vec3 local, Vec3 side, Vec3 ahead) {
        return side.scale(local.x).add(ahead.scale(local.z)).add(0.0D, local.y, 0.0D);
    }

    /** Every Host there is, hand by hand. */
    static boolean hosts(Frame frame, Minecraft minecraft, float partial) {
        double now = minecraft.level.getGameTime() + partial;
        boolean drawn = pinned(frame, minecraft, now, partial);
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof SwordHostEntity host && !ClientFinishers.isHosting(host.ownerId())) {
                float presence = Mth.clamp((host.tickCount + partial) / HOST_COMES, 0.0F, 1.0F);
                for (int i = 0; i < host.arms().size(); i++) {
                    drawn |= one(frame, minecraft, host, i, presence, now, partial);
                }
            }
        }
        return drawn;
    }

    private static boolean one(Frame frame, Minecraft minecraft, SwordHostEntity host, int index, float presence, double now, float partial) {
        HostPose pose = host.isSpent(index) ? host.met(index, partial) : host.pose(index, partial);
        if (pose == null) {
            return false;
        }
        boolean right = index % 2 == 0;
        Vec3 palm = right ? pose.blade().cross(pose.edge()) : pose.edge().cross(pose.blade());
        Vec3 at = pose.at().subtract(palm.scale(OFF_PALM * HOST_HAND)).subtract(pose.edge().scale(UP_FINGERS * HOST_HAND));
        GhostHandRenderer.draw(frame, at, palm, pose.edge(), HOST_HAND, Fingers.curl(0.95F), right, presence, (float) (now % 1000.0D) + index * 3.0F, WHITE);
        SwordHostEntity.Arm arm = host.arms().get(index);
        WEAPONS.add(new Weapon(arm.stack(), arm.kind(), pose.at(), pose.blade(), pose.edge(), (float) host.blade() * presence, light(minecraft, pose.at()), null));
        if (!host.isSpent(index)) {
            HostSlits.sample(host, index, now, host.cutting(index, now), partial);
        }
        return true;
    }

    /** Where the point has been since it was last seen, however few frames there are. */
    private static void slit(Minecraft minecraft, Act act, WeaponKind kind, BladePose.Frame held, Stand stand, boolean right, double t, float partial) {
        Cut cut = act.cut;
        double from = cut.lands() - BEFORE;
        double to = cut.lands() + AFTER + (cut == Cut.FLURRY ? Cut.AGAIN : 0);
        if (t < from) {
            return;
        }
        double now = minecraft.level.getGameTime() + partial;
        if (cut.isStraight() && t < cut.lands()) {
            return;
        }
        Slit slit = act.slit();
        if (cut.isStraight()) {
            // What thrusts makes no line: it leaves the hole its point has gone through.
            if (slit.seenTo < 0.0D) {
                BladePose pose = BladePose.of(cut, kind, cut.lands(), held, right);
                hole(slit, stand.at(pose.at()).add(stand.way(pose.blade()).scale(pose.length() * THROUGH)), stand.way(pose.blade()), pose.length() * HOLE, now);
                slit.seenTo = t;
            }
            return;
        }
        line(minecraft, act, cut.lands(), to - cut.lands(), t, at -> BladePose.of(cut, kind, at, held, right), stand, partial);
    }

    /** What a blow that lands then leaves in the air, up to now. */
    private static void line(Minecraft minecraft, Act act, double lands, double after, double t, DoubleFunction<BladePose> swing, Stand stand, float partial) {
        double now = minecraft.level.getGameTime() + partial;
        double from = lands - BEFORE;
        if (t < from) {
            return;
        }
        // Not before there is something in it: an empty one is thrown away.
        Slit slit = act.slit();
        for (double at = slit.seenTo < 0.0D ? from : slit.seenTo + STEP; at <= Math.min(t, lands + after); at += STEP) {
            BladePose pose = swing.apply(at);
            Vec3 grip = stand.at(pose.at());
            Vec3 blade = stand.way(pose.blade());
            slit.add(now - (t - at), grip.add(blade.scale(pose.length() * BASE)), grip.add(blade.scale(pose.length())));
            slit.seenTo = at;
        }
    }

    private static void hole(Slit slit, Vec3 at, Vec3 way, double radius, double now) {
        Vec3 side = way.cross(new Vec3(0.0D, 1.0D, 0.0D));
        side = side.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : side.normalize();
        Vec3 up = side.cross(way);
        for (int i = 0; i <= ROUND; i++) {
            double angle = Math.PI * (2.0D * i / ROUND - 0.5D);
            Vec3 out = side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
            slit.add(now, at, at.add(out.scale(radius)));
        }
    }

    /** After the hands are drawn: an item cannot be written while another batch is open. */
    static void weapons(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera) {
        for (Weapon weapon : WEAPONS) {
            pose.pushPose();
            pose.translate(weapon.at().x - camera.x, weapon.at().y - camera.y, weapon.at().z - camera.z);
            WeaponDraw.draw(pose, buffers, weapon.stack(), weapon.kind(), weapon.blade(), weapon.edge(), weapon.length(), weapon.light(), weapon.cover());
            pose.popPose();
        }
        LongCutHands.draw(pose, buffers, camera);
        if (!WEAPONS.isEmpty() || !LongCutHands.isEmpty()) {
            buffers.endBatch();
            WEAPONS.clear();
            LongCutHands.clear();
        }
    }
}
