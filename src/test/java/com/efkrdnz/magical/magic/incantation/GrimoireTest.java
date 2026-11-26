package com.efkrdnz.magical.magic.incantation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/**
 * The Grimoire is the one field the Authority of Mana puts on the player: four incantations, the
 * Library of verses the wielder owns, and the Every Other toggle all four share. It round-trips NBT,
 * copies wholesale (the attachment is copyOnDeath) and clears to nothing when the Authority leaves.
 * A written copy is one the Library cannot give again until it is struck.
 */
class GrimoireTest {

    private static final ResourceLocation NEEDLE = VerseIds.of("needle");

    private static VerseCatalogue catalogue() {
        VerseCatalogue catalogue = new VerseCatalogue();
        catalogue.register(Verse.of("needle", VerseType.PROJECTILE, 4, Verse.UNLIMITED, VersePrototypes.NEEDLE, 1,
                Verse.Declared.of(0, 1, 0), (r, rec, it) -> VerseAction.NONE));
        return catalogue;
    }

    @Test
    void roundTripsNbt() {
        Grimoire grimoire = new Grimoire();
        grimoire.library().add(NEEDLE, 3);
        grimoire.incantation(2).write(List.of(NEEDLE, NEEDLE), 3, catalogue());
        assertFalse(grimoire.everyOtherSkipAndFlip());
        CompoundTag tag = grimoire.save();
        Grimoire loaded = new Grimoire();
        loaded.load(tag);
        assertTrue(loaded.knows(NEEDLE));
        assertEquals(3, loaded.library().owned(NEEDLE));
        assertEquals(2, loaded.incantation(2).size());
        assertEquals(3, loaded.incantation(2).breath());
        assertTrue(loaded.incantation(0).isEmpty());
        assertTrue(loaded.everyOtherSkipAndFlip(), "the toggle had been flipped once before saving");
    }

    @Test
    void anOldKnownListBecomesOneCopyEach() {
        CompoundTag old = new CompoundTag();
        ListTag known = new ListTag();
        known.add(StringTag.valueOf(NEEDLE.toString()));
        known.add(StringTag.valueOf("not a valid id!"));
        old.put("known", known);
        Grimoire loaded = new Grimoire();
        loaded.load(old);
        assertEquals(1, loaded.library().owned(NEEDLE));
        assertTrue(loaded.knows(NEEDLE));
        assertEquals(1, loaded.library().found().size(), "an id that does not parse is dropped");
    }

    @Test
    void writtenCopiesAreCountedAcrossSlots() {
        Grimoire grimoire = new Grimoire();
        grimoire.library().add(NEEDLE, 5);
        grimoire.incantation(0).write(List.of(NEEDLE, NEEDLE), 1, catalogue());
        grimoire.incantation(3).write(List.of(NEEDLE), 1, catalogue());
        assertEquals(3, grimoire.written(NEEDLE));
        assertEquals(1, grimoire.written(NEEDLE, 0), "slot 0 is left out");
        assertEquals(2, grimoire.free(NEEDLE));
        assertEquals(4, grimoire.available(NEEDLE, 0), "a write to slot 0 replaces its own two");
        assertEquals(2, grimoire.available(NEEDLE, 1));
    }

    @Test
    void copyFromReplacesEverything() {
        Grimoire source = new Grimoire();
        source.library().add(NEEDLE, 1);
        source.incantation(0).write(List.of(NEEDLE), 1, catalogue());
        Grimoire target = new Grimoire();
        target.incantation(3).write(List.of(NEEDLE), 1, catalogue());
        target.copyFrom(source);
        assertEquals(1, target.incantation(0).size());
        assertTrue(target.incantation(3).isEmpty());
        assertTrue(target.knows(NEEDLE));
        assertEquals(1, target.library().owned(NEEDLE));
    }

    @Test
    void clearForgetsTheBook() {
        Grimoire grimoire = new Grimoire();
        grimoire.library().add(NEEDLE, 1);
        grimoire.incantation(1).write(List.of(NEEDLE), 1, catalogue());
        grimoire.clear();
        assertTrue(grimoire.library().found().isEmpty());
        for (int slot = 0; slot < Grimoire.SLOTS; slot++) {
            assertTrue(grimoire.incantation(slot).isEmpty());
        }
    }

    @Test
    void aSlotOutOfRangeIsClamped() {
        Grimoire grimoire = new Grimoire();
        assertEquals(grimoire.incantation(0), grimoire.incantation(-5));
        assertEquals(grimoire.incantation(Grimoire.SLOTS - 1), grimoire.incantation(99));
    }
}
