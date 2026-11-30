package com.efkrdnz.magical.client.rend;

import com.efkrdnz.magical.magic.kinesis.rend.RiftRules;
import com.efkrdnz.magical.network.RiftPayload;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

/** Who is in a rift in this level, as the server last said: a body to the entity id of its rift's wielder. */
public final class ClientRift {
    private static Map<Integer, Integer> members = Map.of();

    private ClientRift() {}

    public static void receive(RiftPayload payload) {
        Map<Integer, Integer> next = new HashMap<>();
        for (RiftPayload.Member member : payload.members()) {
            next.put(member.entity(), member.plane());
        }
        members = next;
    }

    /** The rift this body is in, by its wielder's id, or null. */
    public static Integer plane(Entity entity) {
        return members.isEmpty() || entity == null ? null : members.get(entity.getId());
    }

    /** The rift the one looking is in, or null. */
    public static Integer viewer() {
        Minecraft minecraft = Minecraft.getInstance();
        return plane(minecraft.player);
    }

    /** Whether the one looking is in a rift. */
    public static boolean inside() {
        return viewer() != null;
    }

    /** Whether this body is in a rift the one looking is not in. */
    public static boolean hides(Entity entity) {
        if (members.isEmpty()) {
            return false;
        }
        return !RiftRules.seen(viewer(), plane(entity));
    }
}
