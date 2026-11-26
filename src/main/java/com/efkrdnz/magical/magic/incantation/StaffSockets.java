package com.efkrdnz.magical.magic.incantation;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

/** The pure half of socketing a staff: what may go in, and which copies move between the staff and the Library. */
public final class StaffSockets {

    public enum Problem {
        TOO_MANY,
        NOT_A_MODIFIER
    }

    private StaffSockets() {
    }

    /** Null when a staff of this tier may hold exactly these sockets. */
    public static Problem problem(StaffTier tier, List<ResourceLocation> sockets) {
        if (sockets.size() > tier.sockets()) {
            return Problem.TOO_MANY;
        }
        for (ResourceLocation socket : sockets) {
            if (!ModifierVerses.socketable(socket)) {
                return Problem.NOT_A_MODIFIER;
            }
        }
        return null;
    }

    /**
     * Per verse, copies going into the staff (positive: taken from the Library) or coming out of it
     * (negative: given back). A verse in both lists the same number of times does not move.
     */
    public static Map<ResourceLocation, Integer> change(List<ResourceLocation> before, List<ResourceLocation> after) {
        Map<ResourceLocation, Integer> change = new LinkedHashMap<>();
        for (ResourceLocation id : before) {
            change.merge(id, -1, Integer::sum);
        }
        for (ResourceLocation id : after) {
            change.merge(id, 1, Integer::sum);
        }
        change.values().removeIf(delta -> delta == 0);
        return change;
    }
}
