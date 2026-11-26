package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.inscription.core.Circuit;
import com.efkrdnz.magical.inscription.core.Design;
import com.efkrdnz.magical.inscription.core.DesignText;
import com.efkrdnz.magical.inscription.core.Drawing;
import com.efkrdnz.magical.inscription.core.PlateKind;
import com.efkrdnz.magical.inscription.core.Reading;
import com.efkrdnz.magical.inscription.core.Review;
import com.efkrdnz.magical.registry.MagicalDataComponents;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * What is cut into an item. It changes only at the table. Saved as the share text, so a saved one is
 * read by the same reader a pasted one is and is repaired the same way.
 */
public final class Inscription {
    public static final int MAX_ENGRAVER = 64;

    public static final Codec<Inscription> CODEC = RecordCodecBuilder.<Inscription>create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(Inscription::id),
            Codec.STRING.optionalFieldOf("engraver", "").forGetter(Inscription::engraver),
            Codec.STRING.fieldOf("design").forGetter(Inscription::text),
            Codec.BOOL.optionalFieldOf("paid", false).forGetter(Inscription::paid))
            .apply(instance, Inscription::parsed));

    public static final StreamCodec<RegistryFriendlyByteBuf, Inscription> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, Inscription::id,
            ByteBufCodecs.BOOL, Inscription::readable,
            ByteBufCodecs.stringUtf8(MAX_ENGRAVER), Inscription::engraver,
            DrawingCodec.STREAM, Inscription::drawing,
            ByteBufCodecs.BOOL, Inscription::paid,
            (id, readable, engraver, drawing, paid) -> new Inscription(id, engraver, drawing, paid, readable ? null : ""));

    private final UUID id;
    private final String engraver;
    private final Drawing drawing;
    /** Whether its stones and crystals were paid for, and so come back out of it. */
    private final boolean paid;
    /** What is written where nobody can read it: kept as it was, and as good as not there. Null when it can be read. */
    private final String unread;
    private volatile Circuit circuit;
    private volatile Burnt burnt;
    private volatile List<Reading.Line> reading;

    public Inscription(UUID id, String engraver, Drawing drawing) {
        this(id, engraver, drawing, false, null);
    }

    public Inscription(UUID id, String engraver, Drawing drawing, boolean paid) {
        this(id, engraver, drawing, paid, null);
    }

    private Inscription(UUID id, String engraver, Drawing drawing, boolean paid, String unread) {
        this.id = id;
        this.engraver = engraver.length() > MAX_ENGRAVER ? engraver.substring(0, MAX_ENGRAVER) : engraver;
        this.drawing = drawing;
        this.paid = paid;
        this.unread = unread;
    }

    /** The circuit without the cells that were scorched last. */
    private record Burnt(Set<Integer> cells, Circuit circuit) {
    }

    private static Inscription parsed(UUID id, String engraver, String text, boolean paid) {
        DesignText.Read read = DesignText.read(text);
        if (read.ok() && read.dropped() > 0) {
            MagicalMod.LOGGER.warn("Inscription {} lost {} marks that are no longer anything", id, read.dropped());
        }
        Inscription inscription = read.ok() ? new Inscription(id, engraver, read.drawing(), paid) : null;
        if (inscription != null && Review.withinCaps(inscription.circuit())) {
            return inscription;
        }
        // A component that will not load takes its item with it, and an item is not worth a drawing.
        MagicalMod.LOGGER.warn("Inscription {} cannot be read: {}", id, read.ok() ? "past its caps" : read.problem());
        return new Inscription(id, engraver, Drawing.blank(PlateKind.BLADE), paid, text);
    }

    private String text() {
        return unread == null ? DesignText.write(drawing) : unread;
    }

    private boolean readable() {
        return unread == null;
    }

    /** What is cut into this stack, or null. */
    public static Inscription of(ItemStack stack) {
        Inscription inscription = stack.get(MagicalDataComponents.INSCRIPTION.get());
        return inscription != null && inscription.readable() ? inscription : null;
    }

    public static boolean has(ItemStack stack) {
        return of(stack) != null;
    }

    public UUID id() {
        return id;
    }

    public String engraver() {
        return engraver;
    }

    public boolean paid() {
        return paid;
    }

    public Drawing drawing() {
        return drawing;
    }

    public Design design() {
        return drawing.design();
    }

    /** What it does, in words; worked out once. */
    public List<Reading.Line> reading() {
        List<Reading.Line> read = reading;
        if (read == null) {
            read = List.copyOf(Reading.of(circuit()));
            reading = read;
        }
        return read;
    }

    /** Compiled once: the same numbers for its nets on the server and on every client. */
    public Circuit circuit() {
        Circuit compiled = circuit;
        if (compiled == null) {
            compiled = Circuit.compile(drawing.design());
            circuit = compiled;
        }
        return compiled;
    }

    /** The circuit without these cells; the one last asked for is kept. */
    public Circuit circuit(Set<Integer> scorched) {
        if (scorched.isEmpty()) {
            return circuit();
        }
        Burnt last = burnt;
        if (last == null || !last.cells().equals(scorched)) {
            last = new Burnt(scorched, Circuit.compile(design().without(scorched)));
            burnt = last;
        }
        return last.circuit();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Inscription inscription && inscription.id.equals(id) && inscription.engraver.equals(engraver)
                && inscription.drawing.equals(drawing) && inscription.paid == paid && Objects.equals(inscription.unread, unread);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
