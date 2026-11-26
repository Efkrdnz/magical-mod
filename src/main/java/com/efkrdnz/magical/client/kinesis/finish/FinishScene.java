package com.efkrdnz.magical.client.kinesis.finish;

import com.efkrdnz.magical.client.kinesis.finish.CorpseMesh.Face;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.finish.Anatomy;
import com.efkrdnz.magical.magic.kinesis.finish.FinishHands;
import com.efkrdnz.magical.magic.kinesis.finish.FinishShow;
import com.efkrdnz.magical.magic.kinesis.finish.Finisher;
import com.efkrdnz.magical.magic.kinesis.finish.Finisher.End;
import com.efkrdnz.magical.magic.kinesis.finish.Grip;
import com.efkrdnz.magical.magic.kinesis.finish.Hedgehog;
import com.efkrdnz.magical.magic.kinesis.finish.Severed;
import com.efkrdnz.magical.magic.kinesis.finish.Skewer;
import com.efkrdnz.magical.magic.kinesis.finish.Slice;
import com.efkrdnz.magical.magic.kinesis.finish.Staging;
import com.efkrdnz.magical.magic.kinesis.steel.EdgePose;
import com.efkrdnz.magical.network.FinisherPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * One finisher being played on one body: a {@link FinishShow} stood in the world, waiting on the server for
 * the death if there is one to wait for, and handing the pieces over to {@link Debris} as they are let go.
 */
final class FinishScene {
    private static final double TURN_TICKS = 6.0D;
    /** A server that has said nothing for this long after it should have: go on without it. */
    private static final int PATIENCE = 200;
    /** What is cut on its way goes on with it, but no faster than this a tick. */
    private static final double MOST_MOTION = 0.7D;
    /** What a web gives each piece it shoves, a tick. */
    private static final double WEB_PUSH = 0.12D;
    private static final int STRAIN_EVERY = 4;
    /** Faces on a piece are drawn at its place before it is let go, so its place is this much before. */
    private static final double BEFORE = 0.01D;
    private static final int FLASH = 46;
    private static final int SPARKS = 9;

    private final FinishGroup group;
    private final FinisherPayload.Body payload;
    /** Which of its group it is. */
    private final int at;
    private final int owned;
    private final FinishShow show;
    private final FinishCores inside;
    private final CorpseMesh mesh;
    private final CorpseMesh[] pieces;
    private final Matter matter;
    private final Grip grip;
    private final Staging staging;
    /** Null for one that is flattened where it stands. */
    private final FinishFollow follow;
    private final Vec3 from;
    private final double swing;
    /** How far it was turned when it was struck down, in radians. */
    private final double stood;
    private final double size;
    private final boolean[] isLoose;
    private final boolean[] hasPopped;
    private final double[] beats;
    private int struck;
    private int age;
    private int waited;
    private boolean hasEnded;
    private boolean hasStruck;
    private boolean isLetGo;
    private boolean isSliding;
    /** Of one on a blade: it is on, and the blade is turning. */
    private boolean isOnBlade;
    private boolean isTwisting;
    /** Where the fingers of a hand that snaps them were last drawn. */
    private Vec3 snapping;

    FinishScene(FinishGroup group, int at, FinisherPayload.Body payload, LivingEntity victim, CorpseMesh corpse, ClientLevel level) {
        this.group = group;
        this.payload = payload;
        this.owned = group.handsOf(at);
        this.grip = group.grip;
        this.staging = group.staging(at, corpse);
        this.mesh = corpse.staged(group.finisher, staging, group.size());
        this.show = new FinishShow(group.finisher, mesh.anatomy, grip, group.among(at), severed(victim, corpse.yaw + staging.yaw()));
        show.armed(group.swordsOf(at), group.swords(), group.swordLength());
        this.beats = show.beats();
        this.at = at;
        this.matter = Matter.of(victim);
        this.pieces = new CorpseMesh[show.pieces()];
        for (int piece = 0; piece < pieces.length; piece++) {
            pieces[piece] = piece(piece);
        }
        this.isLoose = new boolean[pieces.length];
        this.hasPopped = new boolean[pieces.length];
        this.inside = new FinishCores(show, matter);
        this.from = victim.getPosition(1.0F);
        this.follow = grip.isShown() ? null : new FinishFollow(level, group.wielder, group.spot(at), victim);
        this.stood = corpse.yaw + staging.yaw();
        this.swing = follow == null ? 0.0D : Mth.wrapDegrees((float) Math.toDegrees(Math.toRadians(follow.stageYaw(1.0F)) - stood)) * Mth.DEG_TO_RAD;
        AABB core = mesh.anatomy.core();
        this.size = Math.max(core.getXsize(), Math.max(core.getYsize(), core.getZsize()));
        this.hasEnded = payload.dead();
        group.add(this);
        if (hands() != 0) {
            FinishSounds.grab(level, world(core.getCenter(), 1.0F), size);
        }
    }

    /** What a wire did to it, if one did. */
    private Severed severed(LivingEntity victim, double turned) {
        Vec3 went = victim.position().subtract(victim.xo, victim.yo, victim.zo);
        Vec3 motion = went.length() > MOST_MOTION ? went.normalize().scale(MOST_MOTION) : went;
        if (group.finisher == Finisher.DICE) {
            // A web's plane is the way it went, and that is the way it shoves the pieces.
            return payload.plane().map(plane -> new Severed(Slice.through(Anatomy.turned(plane.point(), turned), Anatomy.turned(plane.normal(), turned)),
                    Anatomy.turned(plane.normal().normalize().scale(WEB_PUSH), turned))).orElse(null);
        }
        return payload.plane().map(plane -> new Severed(Slice.through(Anatomy.turned(plane.point(), turned), Anatomy.turned(plane.normal(), turned)),
                Anatomy.turned(motion, turned))).orElse(null);
    }

    private CorpseMesh piece(int which) {
        if (show.isSliced()) {
            return CorpseSlicer.piece(mesh, show.sides(which), matter, show.seat(which));
        }
        return mesh.only(face -> show.piece(isHoled() ? face.middle() : isSplit() ? face.sided() : face.judged(), face.isHead(), face.limb()) == which);
    }

    private boolean isSplit() {
        return show.finisher() == Finisher.SPLIT;
    }

    private boolean isHoled() {
        return show.finisher().end() == End.HOLE;
    }

    int wielder() {
        return group.wielder;
    }

    int victim() {
        return payload.victim();
    }

    int hands() {
        return isLetGo || grip.isShown() ? 0 : owned;
    }

    /** It is to be shown no more. */
    void leave(List<Debris> born) {
        group.leave(this, born);
    }

    boolean isDead() {
        return payload.dead();
    }

    /** The server says it has died. */
    void end() {
        hasEnded = true;
        age = Math.max(age, grip.climax());
    }

    /** The hands are wanted for another: whatever is still in them falls. */
    void letGo() {
        isLetGo = true;
        if (hasStruck) {
            age = Math.max(age, grip.climax() + 20);
        }
    }

    boolean isOver() {
        return hasStruck && isAllLoose() && (age >= grip.total() || isLetGo);
    }

    boolean isAllLoose() {
        for (boolean loose : isLoose) {
            if (!loose) {
                return false;
            }
        }
        return true;
    }

    /** Ticks into it, held short of the climax until the death is known. */
    private double time(float partial) {
        double t = age + partial;
        return hasEnded ? t : Math.min(t, grip.climax() - BEFORE);
    }

    // ---- where it is ----

    /** How far it has been brought from where it was struck down. */
    private double come(float partial) {
        return FinishShow.smooth((age + partial) / TURN_TICKS);
    }

    private Vec3 feet(float partial) {
        return follow == null ? from : from.lerp(follow.feet(partial), come(partial));
    }

    /** Radians the stage is turned, from its z being the world's. */
    private double facing(float partial) {
        return follow == null ? stood : Math.toRadians(follow.stageYaw(partial));
    }

    /** What a point of the stage is turned by to stand in the world. */
    private double yaw(float partial) {
        return swing * (1.0D - come(partial)) - facing(partial);
    }

    private Vec3 world(Vec3 stage, float partial) {
        return feet(partial).add(Anatomy.turned(stage, yaw(partial)));
    }

    private Vec3 stage(Vec3 world, float partial) {
        return Anatomy.turned(world.subtract(feet(partial)), -yaw(partial));
    }

    /** Where its middle would be with nothing done to it. */
    Vec3 stood(float partial) {
        return world(mesh.anatomy.core().getCenter(), partial);
    }

    /** Say where the rest of them are, before anything is asked of the show. */
    private void stand(float partial) {
        Vec3 viewer = group.viewer(partial);
        Vec3 meet = stage(group.meet(partial), partial);
        show.stand(meet, viewer == null ? meet.subtract(0.0D, 0.0D, 3.0D) : stage(viewer, partial));
        Skewer skewer = show.skewer();
        if (skewer != null && follow != null) {
            // The blade is along the line they are all held on, from the grip in the wielder's hand.
            int side = (group.hands & HandPair.RIGHT) != 0 ? 1 : -1;
            Vec3 grip = follow.at(Skewer.spot(0.0D, side), partial);
            Vec3 far = follow.at(Skewer.spot(1.0D, side), partial);
            skewer.at(stage(grip, partial), Anatomy.turned(far.subtract(grip), -yaw(partial)), side);
        }
    }

    /** The sword a thrust left in it, in the world: its grip and the way its blade goes; null for one with none. */
    Vec3[] blade(float partial) {
        Skewer skewer = show.skewer();
        if (skewer == null || follow == null) {
            return null;
        }
        stand(partial);
        return new Vec3[] {world(skewer.grip(), partial), Anatomy.turned(skewer.blade(time(partial)), yaw(partial))};
    }

    // ---- the clock ----

    /** Every scene follows before any of them is done anything to: they ask where the others are. */
    void follow() {
        if (follow != null) {
            follow.tick();
        }
    }

    void tick(ClientLevel level, List<Debris> born) {
        stand(0.0F);
        if (!hasEnded && age + 1 >= grip.climax() && ++waited > PATIENCE) {
            hasEnded = true;
        }
        if (hasEnded || age + 1 < grip.climax()) {
            age++;
        }
        double t = time(0.0F);
        if (!hasStruck && hasEnded && age >= grip.climax()) {
            hasStruck = true;
            strike(level, born);
        } else if (!hasStruck) {
            work(level, t);
            beat(level, t);
            if (show.skewer() != null) {
                skewered(level, t);
            }
            if (show.finisher() == Finisher.SHEATHE && at == 0 && !isSliding && t >= EdgePose.SLIDES) {
                isSliding = true;
                Vec3 viewer = group.viewer(1.0F);
                FinishSounds.slide(level, viewer == null ? from : viewer);
            }
        }
        for (int piece = 0; piece < pieces.length && hasStruck; piece++) {
            if (!hasPopped[piece] && t >= show.popped(piece) && show.comesOff(piece)) {
                hasPopped[piece] = true;
                pop(level, piece, t);
            }
            if (!isLoose[piece] && t >= show.released(piece)) {
                isLoose[piece] = true;
                loosen(level, piece, born);
            }
        }
        group.settle(born, level.random);
        if (hasStruck && matter.isWet() && !isLoose[0] && isWounded()) {
            matter.drip(level, world(show.isTorn() ? show.stump(oneOf(), t) : show.wound(0, t), 0.0F), size * 0.1D);
        }
    }

    /** On the blade, and the blade turned in it: what is heard of it, and what runs down it. */
    private void skewered(ClientLevel level, double t) {
        if (!isOnBlade && t >= Skewer.ON) {
            isOnBlade = true;
            FinishSounds.skewered(level, world(show.wound(0, t), 0.0F), matter, size);
        }
        if (!isTwisting && at == 0 && t >= Skewer.HUNG) {
            isTwisting = true;
            FinishSounds.twist(level, world(show.wound(0, t), 0.0F), size);
        }
        if (isOnBlade && matter.isWet() && age % 3 == at % 3) {
            matter.drip(level, world(show.skewer().through(t), 0.0F), size * 0.1D);
        }
    }

    private boolean isWounded() {
        return switch (show.finisher().end()) {
            case PULP, LIMP, WHOLE -> false;
            default -> true;
        };
    }

    /** What it is struck against before it dies of it. */
    private void beat(ClientLevel level, double t) {
        if (struck >= beats.length || t < beats[struck]) {
            return;
        }
        struck++;
        if (show.isSliced()) {
            slash(level, t);
            return;
        }
        if (show.hedgehog() != null) {
            pierce(level, t);
            return;
        }
        Vec3 at = world(show.finisher() == Finisher.KNOCK ? show.headMiddle(t) : show.heart(t), 0.0F);
        FinishSounds.blow(level, at, size, 0.8F);
        matter.burst(level, at, new Vec3(0.0D, 0.06D, 0.0D), Math.min(1.0D, size * 0.3D), 12);
        if (owned != 0) {
            ClientFinishers.kick(group.wielder);
        }
    }

    private Vec3 outward(Vec3 stage) {
        return Anatomy.turned(stage, yaw(0.0F));
    }

    /** One of two cuts that cross. */
    private void slash(ClientLevel level, double t) {
        spray(level, struck - 1, 1);
        FinishSounds.cut(level, world(show.wound(0, t), 0.0F), size, false);
        ClientFinishers.kick(group.wielder);
    }

    /** All along a cut. */
    private void spray(ClientLevel level, int cut, int each) {
        Vec3 side = outward(show.way(0, 0.0D).scale(0.05D));
        for (Vec3 point : show.seam(cut, 7)) {
            matter.burst(level, world(point, 0.0F), side, Math.min(0.35D, size * 0.15D), each);
        }
    }

    private void pierce(ClientLevel level, double t) {
        Hedgehog.Pin pin = show.hedgehog().pin(struck - 1, t);
        Vec3 skin = world(show.hedgehog().mouth(struck - 1, t), 0.0F);
        FinishSounds.cut(level, skin, size, true);
        matter.burst(level, skin, outward(pin.blade().scale(-0.12D)), Math.min(0.4D, size * 0.2D), 10);
    }

    /** One of the pieces that come off, another every tick. */
    private int oneOf() {
        return 1 + age % Math.max(1, pieces.length - 1);
    }

    private void pop(ClientLevel level, int piece, double t) {
        Vec3 at = world(show.stump(piece, t), 0.0F);
        double wide = piece == 1 ? mesh.anatomy.head().getYsize() : mesh.anatomy.limbs().get(piece - 2).thick();
        matter.burst(level, at, Anatomy.turned(show.way(piece, t).scale(0.18D), yaw(0.0F)), Math.min(0.8D, wide), piece == 1 ? 26 : 16);
        if (show.finisher() != Finisher.CLICK) {
            FinishSounds.pop(level, at, matter, size);
            ClientFinishers.kick(group.wielder);
        }
    }

    /** What has it off the ground. */
    private void motes(ClientLevel level) {
        AABB whole = mesh.anatomy.whole();
        Vec3 off = new Vec3(level.random.triangle(0.0D, whole.getXsize() * 0.6D), whole.getYsize() * (level.random.nextDouble() - 0.5D),
                level.random.triangle(0.0D, whole.getZsize() * 0.6D));
        Vec3 at = world(show.middle(time(0.0F)).add(off), 0.0F);
        level.addParticle(ParticleTypes.REVERSE_PORTAL, at.x, at.y, at.z, 0.0D, 0.06D, 0.0D);
    }

    private void work(ClientLevel level, double t) {
        double work = show.work(t);
        if (work <= 0.0D) {
            return;
        }
        if (show.isTorn() || show.isRemote()) {
            motes(level);
        }
        if (age % STRAIN_EVERY == 0 && (hands() != 0 || grip == Grip.FLAT)) {
            FinishSounds.strain(level, world(show.wound(0, t), 0.0F), show.finisher(), work, size);
        }
        boolean isWhole = switch (show.finisher().end()) {
            case WHOLE, POP, LIMP, HOLE -> true;
            default -> show.finisher() == Finisher.SHEATHE || show.finisher() == Finisher.FLICK || show.finisher() == Finisher.CLICK || show.finisher() == Finisher.WHIRL || beats.length > 0 && struck == 0;
        };
        int from = show.isTorn() ? oneOf() : 1;
        if (work > 0.35D && !isWhole && (!show.isTorn() || show.comesOff(from))) {
            matter.drip(level, world(show.wound(from, t), 0.0F), size * 0.14D);
        }
    }

    private void strike(ClientLevel level, List<Debris> born) {
        double t = grip.climax();
        Vec3 wound = world(show.wound(0, t), 0.0F);
        FinishSounds.climax(level, wound, show.finisher(), matter, size);
        if (!grip.isShown()) {
            ClientFinishers.kick(group.wielder);
        }
        if (show.finisher() == Finisher.CLICK && hands() != 0) {
            click(level);
        }
        Vec3 way = Anatomy.turned(switch (show.finisher()) {
            case RIP, DRAW -> show.pullWay().scale(0.16D);
            case FLICK -> show.flickWay().scale(0.22D);
            case POP, KNOCK -> new Vec3(0.0D, 0.2D, 0.0D);
            case PIERCE -> show.way(0, t).scale(0.42D).add(0.0D, 0.08D, 0.0D);
            case WRING, PULL -> new Vec3(0.0D, 0.05D, -0.06D);
            default -> new Vec3(0.0D, 0.1D, 0.0D);
        }, yaw(0.0F));
        double spread = Math.min(1.6D, size * 0.3D);
        switch (show.finisher().end()) {
            case HEAD, HALVES -> matter.burst(level, wound, way, spread * (isSplit() ? 2.0D : 1.0D), isSplit() ? 55 : 30);
            case POP -> matter.burst(level, world(show.headMiddle(t), 0.0F), way, spread, 60);
            case BURST -> matter.burst(level, wound, way, spread * 1.4D, 70);
            case LUMP -> matter.burst(level, world(show.heart(t), 0.0F), way, show.ball(t) * 2.0D, 60);
            case FLAT -> {
                Vec3 at = world(show.heart(t), 0.0F);
                for (int i = 0; i < 4; i++) {
                    double angle = Math.PI * 0.5D * i + age;
                    matter.burst(level, at, new Vec3(Math.cos(angle) * 0.35D, 0.02D, Math.sin(angle) * 0.35D), size * 0.5D, 14);
                }
            }
            case HOLE -> {
                Vec3 half = Anatomy.turned(show.way(0, t).scale(show.holeDepth() * 0.6D), yaw(0.0F));
                matter.burst(level, wound.add(half), way, show.holeRadius() * 2.0D, 80);
                matter.burst(level, wound.subtract(half), way.scale(-0.35D), show.holeRadius() * 1.5D, 24);
            }
            case PULP -> matter.burst(level, wound.add(0.0D, 0.1D, 0.0D), way, size * 0.7D, 50);
            case LIMBS -> {
                if (mesh.anatomy.isBare()) {
                    matter.burst(level, wound, way, spread * 1.4D, 70);
                    FinishSounds.burst(level, wound, matter);
                }
            }
            case WHOLE, LIMP -> { }
            case SLICES -> {
                int cuts = show.finisher() == Finisher.DICE ? 4 : show.finisher() == Finisher.QUARTER ? 2 : 1;
                for (int cut = 0; cut < cuts; cut++) {
                    spray(level, cut, cuts > 1 ? 3 : 4);
                }
                if (show.finisher() == Finisher.SHEATHE && at == 0) {
                    home(level);
                }
            }
        }
        if (show.hedgehog() != null) {
            for (int i = 0; i < beats.length; i++) {
                matter.burst(level, world(show.hedgehog().mouth(i, t), 0.0F), outward(show.hedgehog().way(i).scale(-0.35D)), 0.2D, 12);
            }
        }
    }

    /** The guard, against a hand that is for once quite still. */
    private void home(ClientLevel level) {
        Vec3 viewer = group.viewer(1.0F);
        FinishSounds.home(level, viewer == null ? from : viewer);
    }

    /** At the fingers, if they were seen. */
    private void click(ClientLevel level) {
        Vec3 viewer = group.viewer(1.0F);
        Vec3 at = snapping != null ? snapping : viewer == null ? from : viewer;
        FinishSounds.click(level, at);
        for (int i = 0; i < SPARKS; i++) {
            level.addParticle(ParticleTypes.ENCHANTED_HIT, at.x, at.y, at.z, level.random.triangle(0.0D, 0.5D), level.random.triangle(0.25D, 0.4D),
                    level.random.triangle(0.0D, 0.5D));
        }
    }

    private void loosen(ClientLevel level, int piece, List<Debris> born) {
        CorpseMesh part = pieces[piece];
        if (part.faces.isEmpty()) {
            return;
        }
        if (show.finisher() == Finisher.CLUB && !show.among().isLast()) {
            FinishSounds.blow(level, world(show.middle(0.0D), 0.0F), size, 1.0F);
            matter.burst(level, world(show.middle(0.0D), 0.0F), Anatomy.turned(show.sent().scale(0.3D), yaw(0.0F)), Math.min(1.0D, size * 0.3D), 20);
            ClientFinishers.kick(group.wielder);
        }
        // Ahead of schedule when the hands were wanted elsewhere, but never past where it would have been let go.
        double t = Math.max(0.0D, Math.min(time(0.0F), show.released(piece)) - (show.released(piece) > grip.climax() ? BEFORE : 0.0D));
        List<Face> faces = part.faces.stream().map(face -> inWorld(face, t)).toList();
        Vec3 middle = world(show.middle(t), 0.0F);
        if (show.finisher().end() == End.POP && piece == 1) {
            born.addAll(Debris.shatter(faces.stream().map(Face::loose).toList(), matter, world(show.headMiddle(t), 0.0F), Vec3.ZERO, 0.2D, level.random));
            return;
        }
        if (isHoled() && piece == 1) {
            Vec3 out = Anatomy.turned(show.way(0, t).scale(0.45D).add(0.0D, 0.05D, 0.0D), yaw(0.0F));
            born.addAll(Debris.shatter(faces.stream().map(Face::loose).toList(), matter, world(show.hole(), 0.0F), out, 0.1D, level.random));
            return;
        }
        switch (show.finisher().end()) {
            case BURST -> {
                double force = 0.14D + 0.05D * Math.min(2.0D, size);
                Skewer skewer = show.skewer();
                if (skewer != null && skewer.isPlaced()) {
                    // Out from the blade, and round with the turn of it.
                    Vec3 axis = Anatomy.turned(skewer.blade(t), yaw(0.0F));
                    born.addAll(Debris.shatter(faces, matter, world(skewer.through(t), 0.0F), axis.scale(0.04D), force * 1.2D, axis, force * 0.9D, level.random));
                } else {
                    born.addAll(Debris.shatter(faces, matter, middle, Vec3.ZERO, force, level.random));
                }
            }
            case PULP -> matter.burst(level, middle, new Vec3(0.0D, 0.04D, 0.0D), size * 0.6D, 10);
            case LIMBS -> limb(piece, faces, t, born, level);
            case WHOLE -> {
                boolean isSent = show.finisher() == Finisher.CLUB;
                born.add(Debris.piece(faces, List.of(), matter, isSent ? Anatomy.turned(show.sent(), yaw(0.0F)) : thrown(1.1D), 0.5F, 200, 14, level.random));
            }
            case LUMP -> group.gather(faces, cores(piece, t), matter);
            case SLICES -> {
                Vec3 thrown = outward(show.thrown(piece, t));
                born.add(Debris.piece(faces, List.of(), matter, thrown, piece == 0 ? 0.03F : show.finisher() == Finisher.QUARTER || show.finisher() == Finisher.DICE ? 0.14F : 0.07F, FLASH + 24, 0, level.random));
            }
            case HEAD, HALVES, POP, LIMP, FLAT, HOLE -> {
                List<Core> cores = cores(piece, t);
                boolean isFlicked = show.finisher() == Finisher.FLICK && piece == 1;
                Vec3 velocity = isFlicked ? thrown(0.95D) : Anatomy.turned(dropped(piece), yaw(0.0F));
                born.add(Debris.piece(faces, cores, matter, velocity, isFlicked ? 0.7F : piece == 1 ? 0.16F : 0.05F, FLASH + 14, 0, level.random));
            }
        }
    }

    private void limb(int piece, List<Face> faces, double t, List<Debris> born, ClientLevel level) {
        if (mesh.anatomy.isBare()) {
            born.addAll(Debris.shatter(faces, matter, world(show.middle(t), 0.0F), Anatomy.turned(show.thrown(0, t).scale(0.5D), yaw(0.0F)),
                    0.14D + 0.05D * Math.min(2.0D, size), level.random));
            return;
        }
        List<Core> cores = cores(piece, t);
        Vec3 velocity = show.thrown(piece, t).add(0.0D, piece == 0 ? 0.02D : 0.1D, 0.0D);
        born.add(Debris.piece(faces, cores, matter, Anatomy.turned(velocity, yaw(0.0F)), piece == 0 ? 0.04F : 0.4F, FLASH + 14, 0, level.random));
    }

    /** What shows of the inside of a piece, in the world. */
    private List<Core> cores(int piece, double t) {
        return inside.of(piece, t, hasPopped).stream().map(core -> core.turned(yaw(0.0F)).moved(feet(0.0F))).toList();
    }

    private Vec3 thrown(double speed) {
        return Anatomy.turned(show.flickWay().scale(speed * (0.75D + 0.25D * Math.min(2.0D, size))), yaw(0.0F));
    }

    private Vec3 dropped(int piece) {
        double side = piece == 1 ? -0.06D : 0.06D;
        return new Vec3(show.finisher().end() == End.HALVES || piece == 1 ? side : 0.0D, 0.02D, 0.03D);
    }

    private Face inWorld(Face face, double t) {
        Face bent = face.moved(corner -> bent(face, corner, t));
        return bent.turned(yaw(0.0F)).moved(corner -> corner.add(feet(0.0F)));
    }

    /** A corner of the body at a moment, kicking while it still can. */
    private Vec3 bent(Face face, Vec3 corner, double t) {
        Vec3 from = corner;
        if (face.pivot() != null) {
            from = show.kicked(corner, face.pivot(), face.part(), t);
        }
        return show.bend(from, isSplit() ? face.sided() : face.anchor() == null ? from : face.anchor(), face.isHead(), face.limb(), t);
    }

    private boolean isOpen() {
        return hasStruck || isSplit() || show.finisher() == Finisher.MASH || show.finisher().isRip() && show.work(time(0.0F)) > 0.3D;
    }

    // ---- drawn ----

    void draw(ClientLevel level, PoseStack pose, MultiBufferSource buffers, Vec3 camera, float partial) {
        if (isAllLoose()) {
            return;
        }
        stand(partial);
        double t = time(partial);
        Vec3 feet = feet(partial);
        Vec3 middle = world(show.middle(t), partial);
        int light = LevelRenderer.getLightColor(level, BlockPos.containing(middle));
        pose.pushPose();
        pose.translate(feet.x - camera.x, feet.y - camera.y, feet.z - camera.z);
        pose.mulPose(Axis.YP.rotation((float) yaw(partial)));
        if (staging.isLaid()) {
            pose.translate(0.0D, staging.middle(), 0.0D);
            pose.mulPose(Axis.ZP.rotation((float) staging.roll(1.0D - come(partial))));
            pose.translate(0.0D, -staging.middle(), 0.0D);
        }
        for (int piece = 0; piece < pieces.length; piece++) {
            if (!isLoose[piece]) {
                double at = Math.min(t, Math.max(grip.climax(), show.released(piece)));
                pieces[piece].draw(pose, buffers, light, (face, corner) -> bent(face, corner, at));
                if (isOpen()) {
                    inside.of(piece, at, hasPopped).forEach(core -> core.draw(pose, buffers, light));
                }
            }
        }
        pose.popPose();
    }

    /** A hand of it in the world; null when that hand has no part. */
    FinishHands.Hand hand(int side, float partial, Vec3 home, double homeSize) {
        if ((hands() & side) == 0) {
            return null;
        }
        stand(partial);
        // One that is not on the body keeps to its wielder, whichever way the body is from them.
        double turn = show.isRemote() && follow != null ? Math.toRadians(follow.lookYaw(partial)) : facing(partial);
        Vec3 feet = feet(partial);
        FinishHands.Hand hand = show.hand(side == HandPair.RIGHT, group.isOnly(), time(partial), Anatomy.turned(home.subtract(feet), turn), homeSize);
        if (hand == null) {
            return null;
        }
        Vec3 at = feet.add(Anatomy.turned(hand.at(), -turn));
        Vec3 fingers = Anatomy.turned(hand.fingers(), -turn);
        if (show.finisher() == Finisher.CLICK) {
            snapping = at.add(fingers.scale(hand.size() * 0.45D));
        }
        return new FinishHands.Hand(at, Anatomy.turned(hand.palm(), -turn), fingers, hand.size(), hand.joints());
    }

    // ---- swords ----

    FinishGroup group() {
        return group;
    }

    /** Ticks into it, for the hands with swords in them. */
    double ticks(float partial) {
        return Math.max(hasStruck ? grip.climax() : 0.0D, time(partial));
    }

    double beat(int which) {
        return which < beats.length ? beats[which] : grip.climax();
    }

    /** How many swords are in it. */
    int pins() {
        return show.hedgehog() == null ? 0 : group.swordsOf(at);
    }

    /** One of them, in the world. */
    Hedgehog.Pin pin(int index, float partial) {
        Hedgehog.Pin pin = show.hedgehog().pin(index, ticks(partial));
        return new Hedgehog.Pin(world(pin.at(), partial), Anatomy.turned(pin.blade(), yaw(partial)), pin.length(), pin.weight());
    }

    double reach() {
        return show.hedgehog().reach();
    }

    int at() {
        return at;
    }

    boolean isLetGo() {
        return isLetGo;
    }

    /** How far a hand is from where it stands when it is at rest: 0 there, 1 at work. */
    double presence(float partial) {
        return show.presence(time(partial));
    }
}
