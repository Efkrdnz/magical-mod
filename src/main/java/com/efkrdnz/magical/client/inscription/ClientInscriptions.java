package com.efkrdnz.magical.client.inscription;

import com.efkrdnz.magical.inscription.InscribedSlabBlockEntity;
import com.efkrdnz.magical.inscription.core.Engine;
import com.efkrdnz.magical.inscription.core.StepEvent;
import com.efkrdnz.magical.inscription.core.Way;
import com.efkrdnz.magical.network.InscriptionLivePayload;
import com.efkrdnz.magical.network.InscriptionLivePayload.Where;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

/** What is alight in the inscribed items this client can see, by the inscription's id. */
public final class ClientInscriptions {
    /** How long a thing that has happened is still to be seen on the item, in ticks. */
    static final int SEEN = 8;

    /** A slot on its way. */
    public static final class Bead {
        private final Way way;
        private int age;

        private Bead(List<Integer> cells, List<Integer> leaves) {
            this.way = new Way(0, cells, leaves, 0, 0L);
        }

        public List<Integer> cells() {
            return way.cells();
        }

        /** How far along its cells it is. */
        public float along(float partial) {
            return way.along((age + partial) / Engine.TICKS_A_STEP) - 0.5F;
        }
    }

    /** A thing that has happened in a cell. */
    public record Flash(StepEvent.Type type, int cell, int tick) {
    }

    public static final class Live {
        private final Where where;
        private long lit;
        private List<Bead> beads = new ArrayList<>();
        private List<Flash> flashes = new ArrayList<>();

        private Live(Where where) {
            this.where = where;
        }

        public Where where() {
            return where;
        }

        public boolean lit(int net) {
            return net >= 0 && (lit >>> net & 1L) != 0L;
        }

        public long lit() {
            return lit;
        }

        public List<Bead> beads() {
            return beads;
        }

        /** How bright the last cast anywhere in it still is, 1 to 0. */
        public float castFlash() {
            float bright = 0.0F;
            for (Flash flash : flashes) {
                if (flash.type() == StepEvent.Type.CAST) {
                    bright = Math.max(bright, 1.0F - (ticks - flash.tick()) / (float) SEEN);
                }
            }
            return bright;
        }

        /** How bright what happened in this cell still is, 1 to 0. */
        public float flash(int cell) {
            float bright = 0.0F;
            for (Flash flash : flashes) {
                if (flash.cell() == cell && flash.type() != StepEvent.Type.LEFT) {
                    bright = Math.max(bright, 1.0F - (ticks - flash.tick()) / (float) SEEN);
                }
            }
            return bright;
        }
    }

    private static final Map<UUID, Live> LIVE = new HashMap<>();
    private static ClientLevel level;
    private static int ticks;

    private ClientInscriptions() {
    }

    public static Live of(UUID id) {
        return LIVE.get(id);
    }

    public static Map<UUID, Live> all() {
        return LIVE;
    }

    public static void accept(InscriptionLivePayload payload) {
        if (payload.over()) {
            LIVE.remove(payload.id());
            return;
        }
        Live live = LIVE.get(payload.id());
        if (live == null || !live.where.equals(payload.where())) {
            live = new Live(payload.where());
            LIVE.put(payload.id(), live);
        }
        live.lit = payload.lit();
        for (InscriptionLivePayload.Happened event : payload.events()) {
            live.flashes.add(new Flash(event.type(), event.cell(), ticks));
            if (event.type() == StepEvent.Type.LEFT && !event.cells().isEmpty()) {
                live.beads.add(new Bead(event.cells(), event.leaves()));
            } else if (event.type() == StepEvent.Type.BURST) {
                live.beads.clear();
            }
        }
    }

    private static boolean isThere(Where where) {
        return where.isPlaced() ? level.getBlockEntity(where.block()) instanceof InscribedSlabBlockEntity
                || level.getBlockEntity(where.block()) instanceof com.efkrdnz.magical.inscription.MachineBlockEntity
                : level.getEntity(where.entity()) != null;
    }

    public static void tick(Minecraft minecraft) {
        if (minecraft.level != level) {
            level = minecraft.level;
            LIVE.clear();
        }
        if (level == null || minecraft.isPaused()) {
            return;
        }
        ticks++;
        InscriptionMotes.tick(minecraft, ticks);
        for (Iterator<Live> each = LIVE.values().iterator(); each.hasNext(); ) {
            Live live = each.next();
            if (!isThere(live.where)) {
                each.remove();
                continue;
            }
            live.flashes.removeIf(flash -> ticks - flash.tick() >= SEEN);
            live.beads.removeIf(bead -> ++bead.age >= bead.way.steps() * Engine.TICKS_A_STEP);
        }
    }
}
