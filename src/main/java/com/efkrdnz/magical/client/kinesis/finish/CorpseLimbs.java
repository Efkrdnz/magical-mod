package com.efkrdnz.magical.client.kinesis.finish;

import com.efkrdnz.magical.client.kinesis.finish.CorpseProbe.Box;
import com.efkrdnz.magical.magic.kinesis.finish.Anatomy;
import com.efkrdnz.magical.magic.kinesis.finish.Anatomy.Limb;
import com.efkrdnz.magical.magic.kinesis.finish.PartNames;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * The limbs of a model, by the names of its boxes: the boxes of one limb together, the highest limb first.
 * Only those something was drawn of are kept; a model may have arms it hides.
 */
final class CorpseLimbs {
    private static final double ROW = 0.25D;

    private record Found(List<Integer> boxes, Limb limb) {}

    private final int[] of;
    private final List<Found> all = new ArrayList<>();
    private final TreeSet<Integer> drawn = new TreeSet<>();

    /** {@code heads} are the boxes that are of a head, whatever they are called. */
    CorpseLimbs(List<Box> boxes, boolean[] heads, Vector3f centre, double yaw) {
        Map<String, List<Integer>> named = new LinkedHashMap<>();
        for (int i = 0; i < boxes.size(); i++) {
            String limb = heads[i] ? null : PartNames.limbOf(boxes.get(i).path());
            if (limb != null) {
                named.computeIfAbsent(limb, any -> new ArrayList<>()).add(i);
            }
        }
        named.values().forEach(group -> all.add(new Found(group, limb(group.stream().map(boxes::get).toList(), centre, yaw))));
        all.sort(Comparator.comparingDouble((Found found) -> -Math.round(found.limb.joint().y / ROW))
                .thenComparingDouble(found -> -found.limb.joint().z).thenComparingDouble(found -> found.limb.joint().x));
        of = new int[boxes.size()];
        Arrays.fill(of, -1);
        for (int i = 0; i < all.size(); i++) {
            for (int box : all.get(i).boxes) {
                of[box] = i;
            }
        }
    }

    private static Limb limb(List<Box> boxes, Vector3f centre, double yaw) {
        Vector3f joint = new Vector3f();
        Vector3f middle = new Vector3f();
        float nearest = Float.MAX_VALUE;
        float weight = 0.0F;
        Box biggest = boxes.getFirst();
        for (Box box : boxes) {
            Vector3f at = box.joint(centre);
            if (at.distanceSquared(centre) < nearest) {
                nearest = at.distanceSquared(centre);
                joint = at;
            }
            float volume = box.volume() + 1.0E-5F;
            middle.add(box.middle().mul(volume));
            weight += volume;
            biggest = box.volume() > biggest.volume() ? box : biggest;
        }
        return new Limb(canonical(joint, yaw), canonical(middle.div(weight), yaw), Math.max(0.05D, biggest.thick()));
    }

    static Vec3 canonical(Vector3f p, double yaw) {
        return Anatomy.turned(new Vec3(p.x, p.y, p.z), yaw);
    }

    /** Which limb a box is of, -1 for none. */
    int of(int box) {
        return box < 0 ? -1 : of[box];
    }

    void drawn(int limb) {
        if (limb >= 0) {
            drawn.add(limb);
        }
    }

    /** Which of {@link #kept()} a limb is. */
    int kept(int limb) {
        return limb >= 0 && drawn.contains(limb) ? drawn.headSet(limb).size() : -1;
    }

    List<Limb> kept() {
        return drawn.stream().map(limb -> all.get(limb).limb).toList();
    }
}
