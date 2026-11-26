package com.efkrdnz.magical.magic.incantation;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

/**
 * The wielder's book: four incantations, the Library of verses they own, and the toggle Clause: Every
 * Other shares across all four. This is the whole of the Authority of Mana's authored state and the
 * data model the Grimoire screen edits. A copy written into a slot is owned but not free: a write may
 * use only what the Library holds beyond what the other slots have written.
 */
public final class Grimoire {

    public static final int SLOTS = 4;

    private final Incantation[] incantations = new Incantation[SLOTS];
    private final Library library = new Library();
    private boolean everyOtherSkip;

    public Grimoire() {
        for (int slot = 0; slot < SLOTS; slot++) {
            incantations[slot] = new Incantation();
        }
    }

    public Incantation incantation(int slot) {
        return incantations[Math.max(0, Math.min(SLOTS - 1, slot))];
    }

    public Library library() {
        return library;
    }

    /** Whether the verse was ever found; what the random verses draw from. */
    public boolean knows(ResourceLocation id) {
        return library.found(id);
    }

    /** Copies of {@code id} written across all four slots. */
    public int written(ResourceLocation id) {
        return written(id, -1);
    }

    /** Copies of {@code id} written across the slots other than {@code exceptSlot}. */
    public int written(ResourceLocation id, int exceptSlot) {
        int count = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (slot == exceptSlot) {
                continue;
            }
            for (Incantation.Entry entry : incantations[slot].entries()) {
                if (entry.id().equals(id)) {
                    count++;
                }
            }
        }
        return count;
    }

    /** Copies owned and written nowhere: what can be extracted. */
    public int free(ResourceLocation id) {
        return library.owned(id) - written(id);
    }

    /** Copies a write to {@code slot} may use: it replaces that slot's own. */
    public int available(ResourceLocation id, int slot) {
        return library.owned(id) - written(id, slot);
    }

    /** Clause: Every Other's {@code GUN_ACTION_IF_HALF_STATUS}: returns whether to skip, then flips. */
    public boolean everyOtherSkipAndFlip() {
        boolean skip = everyOtherSkip;
        everyOtherSkip = !everyOtherSkip;
        return skip;
    }

    public void clear() {
        for (Incantation incantation : incantations) {
            incantation.clear();
        }
        library.clear();
        everyOtherSkip = false;
    }

    public void copyFrom(Grimoire other) {
        for (int slot = 0; slot < SLOTS; slot++) {
            incantations[slot].copyFrom(other.incantations[slot]);
        }
        library.copyFrom(other.library);
        everyOtherSkip = other.everyOtherSkip;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (Incantation incantation : incantations) {
            list.add(incantation.save());
        }
        tag.put("incantations", list);
        tag.put("library", library.save());
        tag.putBoolean("everyOther", everyOtherSkip);
        return tag;
    }

    public void load(CompoundTag tag) {
        clear();
        if (tag == null) {
            return;
        }
        ListTag list = tag.getList("incantations", Tag.TAG_COMPOUND);
        for (int slot = 0; slot < Math.min(SLOTS, list.size()); slot++) {
            incantations[slot].load(list.getCompound(slot));
        }
        if (tag.contains("library", Tag.TAG_COMPOUND)) {
            library.load(tag.getCompound("library"));
        } else {
            // Before the Library a verse was only known: each becomes one owned copy.
            ListTag knownList = tag.getList("known", Tag.TAG_STRING);
            for (int i = 0; i < knownList.size(); i++) {
                library.add(ResourceLocation.tryParse(knownList.getString(i)), 1);
            }
        }
        everyOtherSkip = tag.getBoolean("everyOther");
    }
}
