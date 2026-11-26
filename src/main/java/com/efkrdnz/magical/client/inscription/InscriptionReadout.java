package com.efkrdnz.magical.client.inscription;

import com.efkrdnz.magical.inscription.ChargeCodec;
import com.efkrdnz.magical.inscription.Inscription;
import com.efkrdnz.magical.inscription.Place;
import com.efkrdnz.magical.inscription.core.Carry;
import com.efkrdnz.magical.inscription.core.Charge;
import com.efkrdnz.magical.inscription.core.Circuit;
import com.efkrdnz.magical.inscription.core.Part;
import com.efkrdnz.magical.inscription.core.Reading;
import com.efkrdnz.magical.inscription.core.SlotLevels;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

/** What the HUD says of the inscribed thing in hand: its slots a level at a time, and the word that is alight. */
public final class InscriptionReadout {
    /** Two levels are as many as a line has room for; the highest are the ones worth counting. */
    private static final int LEVELS = 2;

    /** The slots of one level: how many are full, and of how many. */
    public record Slots(int level, int full, int of) {
        public String numeral() {
            return SlotLevels.numeral(level);
        }
    }

    public record Held(int light, List<Slots> slots, String word) {
    }

    private InscriptionReadout() {
    }

    /** Of the main hand's item, else of the other's; null with neither inscribed. */
    public static Held of(LocalPlayer player) {
        for (Place place : new Place[] {Place.MAIN, Place.OFF}) {
            ItemStack stack = place.stack(player);
            Inscription inscription = Inscription.of(stack);
            if (inscription != null && !inscription.design().isEmpty() && runs(place, player, inscription)) {
                Charge charge = ChargeCodec.of(stack);
                Circuit circuit = inscription.circuit(charge.scorched());
                return new Held(inscription.drawing().light(), slots(circuit, charge), word(inscription, circuit));
            }
        }
        return null;
    }

    /** A charm in the main hand runs from the hotbar it is in. */
    private static boolean runs(Place place, LocalPlayer player, Inscription inscription) {
        return place.running(player) != null || inscription.design().plate().carry() == Carry.CHARM;
    }

    static List<Slots> slots(Circuit circuit, Charge charge) {
        int[] full = new int[SlotLevels.MAX + 1];
        int[] of = new int[SlotLevels.MAX + 1];
        for (Part part : circuit.parts()) {
            if (part.holdsSlots()) {
                full[part.value()] += charge.full(part);
                of[part.value()] += part.slots();
            }
        }
        List<Slots> slots = new ArrayList<>();
        for (int level = SlotLevels.MAX; level > 0 && slots.size() < LEVELS; level--) {
            if (of[level] > 0) {
                slots.add(new Slots(level, full[level], of[level]));
            }
        }
        return List.copyOf(slots);
    }

    private static String word(Inscription inscription, Circuit circuit) {
        ClientInscriptions.Live live = ClientInscriptions.of(inscription.id());
        if (live != null) {
            for (Reading.Word word : Reading.Word.of(circuit.design())) {
                if (live.lit(circuit.netAt(word.cell()))) {
                    return word.text();
                }
            }
        }
        return "";
    }
}
