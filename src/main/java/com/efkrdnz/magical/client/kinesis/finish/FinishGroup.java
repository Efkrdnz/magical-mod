package com.efkrdnz.magical.client.kinesis.finish;

import com.efkrdnz.magical.client.kinesis.finish.CorpseMesh.Face;
import com.efkrdnz.magical.entity.steel.SwordHostEntity;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.finish.Skewer;
import com.efkrdnz.magical.magic.kinesis.finish.Among;
import com.efkrdnz.magical.magic.kinesis.finish.Anatomy;
import com.efkrdnz.magical.magic.kinesis.finish.FinishPlace.Spot;
import com.efkrdnz.magical.magic.kinesis.finish.Finisher;
import com.efkrdnz.magical.magic.kinesis.finish.Grip;
import com.efkrdnz.magical.magic.kinesis.finish.Staging;
import com.efkrdnz.magical.magic.kinesis.steel.HostPose;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** The scenes of one finisher, one a body, told from the left: where they meet, and whose hands are whose. */
final class FinishGroup {
    private static final int LIES = 170;
    private static final int NOBODYS = 8;

    final int wielder;
    final int hands;
    final Grip grip;
    final Finisher finisher;
    private final ClientLevel level;
    private final List<Anatomy> bodies;
    private final List<Spot> spots;
    private final List<FinishScene> scenes = new ArrayList<>();
    private final List<Face> lump = new ArrayList<>();
    private final List<Core> cores = new ArrayList<>();
    private Matter matter;
    /** The swords of a Host, and which of it each is; those of one there is none of are nobody's. */
    private List<ItemStack> swords = List.of();
    private List<Integer> members = List.of();
    private SwordHostEntity host;

    FinishGroup(ClientLevel level, int wielder, int hands, Grip grip, Finisher finisher, List<Anatomy> bodies, List<Spot> spots) {
        this.level = level;
        this.wielder = wielder;
        this.hands = hands;
        this.grip = grip;
        this.finisher = finisher;
        this.bodies = bodies.stream().map(body -> Staging.of(finisher, body).placed(body)).toList();
        this.spots = List.copyOf(spots);
        if (finisher == Finisher.HEDGEHOG) {
            arm();
        }
    }

    /** What swords kill stands as it stood. */
    Staging staging(int at, CorpseMesh corpse) {
        if (grip == Grip.POINT) {
            return Staging.standing(Skewer.facing(spots.get(at), (hands & HandPair.RIGHT) != 0 ? 1 : -1), corpse.anatomy);
        }
        return grip.isSteel() ? Staging.standing(Math.toRadians(spots.get(at).angle()) - corpse.yaw, corpse.anatomy) : Staging.of(finisher, corpse.anatomy);
    }

    private void arm() {
        List<ItemStack> stacks = new ArrayList<>();
        List<Integer> which = new ArrayList<>();
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof SwordHostEntity found && found.ownerId() == wielder) {
                host = found;
                for (int i = 0; i < found.arms().size(); i++) {
                    if (!found.isSpent(i)) {
                        stacks.add(found.arms().get(i).stack());
                        which.add(i);
                    }
                }
            }
        }
        if (stacks.isEmpty()) {
            host = null;
            for (int i = 0; i < NOBODYS; i++) {
                stacks.add(new ItemStack(Items.IRON_SWORD));
            }
        }
        swords = List.copyOf(stacks);
        members = List.copyOf(which);
    }

    /** How many swords are for one of them: they take turns, and each has one at least. */
    int swordsOf(int at) {
        return Math.max(1, (swords.size() - at + size() - 1) / size());
    }

    int swords() {
        return swords.size();
    }

    ItemStack sword(int at, int index) {
        return swords.get((at + index * size()) % swords.size());
    }

    /** Where that one stands when it is at nothing; null for one that is of no Host, or of one that is gone. */
    HostPose stands(int at, int index, float partial) {
        int which = at + index * size();
        return host == null || host.isRemoved() || which >= members.size() ? null : host.pose(members.get(which), partial);
    }

    double swordLength() {
        return host == null ? 2.0D : host.blade();
    }

    List<FinishScene> scenes() {
        return scenes;
    }

    void add(FinishScene scene) {
        scenes.add(scene);
    }

    int size() {
        return bodies.size();
    }

    Among among(int at) {
        return bodies.size() == 1 ? Among.ALONE : Among.of(at, bodies, spots);
    }

    Spot spot(int at) {
        return spots.get(at);
    }

    /** The hands that are drawn with one of them: each has its own, or the last or the first has both. */
    int handsOf(int at) {
        if (grip.isSteel() || grip == Grip.POINT) {
            // There is a sword in each, and that is drawn with the swords.
            return 0;
        }
        boolean isLast = at == bodies.size() - 1;
        return switch (finisher) {
            case CLASH, KNOCK -> hands & (at == 0 ? HandPair.LEFT : HandPair.RIGHT);
            case CLUB -> isLast ? hands : 0;
            default -> at == 0 ? hands : 0;
        };
    }

    boolean isOnly() {
        return hands != HandPair.BOTH;
    }

    /** The middle of all of them that are still here. */
    Vec3 meet(float partial) {
        Vec3 all = Vec3.ZERO;
        for (FinishScene scene : scenes) {
            all = all.add(scene.stood(partial));
        }
        return scenes.isEmpty() ? all : all.scale(1.0D / scenes.size());
    }

    /** The wielder's eyes; null for one this client cannot see. */
    Vec3 viewer(float partial) {
        Entity who = level.getEntity(wielder);
        return who == null ? null : who.getEyePosition(partial);
    }

    /** One of them is to be shown no more; the others do not wait for it. */
    void leave(FinishScene scene, List<Debris> born) {
        scenes.remove(scene);
        settle(born, level.random);
    }

    // ---- a lump ----

    /** One of them is let go, as part of a lump. */
    void gather(List<Face> faces, List<Core> inside, Matter of) {
        lump.addAll(faces);
        cores.addAll(inside);
        if (matter == null || matter.core() == null) {
            matter = of;
        }
    }

    /** The lump, once all of them are in it. */
    void settle(List<Debris> born, RandomSource random) {
        if (lump.isEmpty() || !scenes.stream().allMatch(FinishScene::isAllLoose)) {
            return;
        }
        born.add(Debris.piece(lump, cores, matter, new Vec3(0.0D, -0.06D, 0.0D), 0.06F, LIES, 0, random));
        lump.clear();
        cores.clear();
    }
}
