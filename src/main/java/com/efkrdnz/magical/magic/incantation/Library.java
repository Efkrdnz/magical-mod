package com.efkrdnz.magical.magic.incantation;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

/**
 * The verses the wielder owns: a count of copies per verse, and every verse ever owned at least once.
 * An absorbed verse item adds copies, an extracted one takes them, and a copy written into a slot is
 * still owned but not free (the Grimoire counts what is written). Found never shrinks: it is what the
 * random verses draw from and what the Grimoire screen shows, dimmed when none are left.
 */
public final class Library {

    private final Map<ResourceLocation, Integer> owned = new LinkedHashMap<>();
    private final Set<ResourceLocation> found = new LinkedHashSet<>();

    public int owned(ResourceLocation id) {
        return owned.getOrDefault(id, 0);
    }

    public Map<ResourceLocation, Integer> owned() {
        return Collections.unmodifiableMap(owned);
    }

    public boolean found(ResourceLocation id) {
        return found.contains(id);
    }

    public Set<ResourceLocation> found() {
        return Collections.unmodifiableSet(found);
    }

    /** Adds {@code count} copies; nothing for a count below one. */
    public void add(ResourceLocation id, int count) {
        if (id == null || count <= 0) {
            return;
        }
        owned.merge(id, count, Integer::sum);
        found.add(id);
    }

    /** Adds {@code count} copies of each. */
    public void addAll(Collection<ResourceLocation> ids, int count) {
        for (ResourceLocation id : ids) {
            add(id, count);
        }
    }

    /** Takes {@code count} copies, or nothing at all when fewer are owned. */
    public boolean take(ResourceLocation id, int count) {
        int have = owned(id);
        if (count <= 0 || have < count) {
            return false;
        }
        if (have == count) {
            owned.remove(id);
        } else {
            owned.put(id, have - count);
        }
        return true;
    }

    public void clear() {
        owned.clear();
        found.clear();
    }

    public void copyFrom(Library other) {
        clear();
        owned.putAll(other.owned);
        found.addAll(other.found);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag ownedList = new ListTag();
        for (Map.Entry<ResourceLocation, Integer> entry : owned.entrySet()) {
            CompoundTag copies = new CompoundTag();
            copies.putString("id", entry.getKey().toString());
            copies.putInt("count", entry.getValue());
            ownedList.add(copies);
        }
        tag.put("owned", ownedList);
        ListTag foundList = new ListTag();
        for (ResourceLocation id : found) {
            foundList.add(StringTag.valueOf(id.toString()));
        }
        tag.put("found", foundList);
        return tag;
    }

    public void load(CompoundTag tag) {
        clear();
        if (tag == null) {
            return;
        }
        ListTag foundList = tag.getList("found", Tag.TAG_STRING);
        for (int i = 0; i < foundList.size(); i++) {
            ResourceLocation id = ResourceLocation.tryParse(foundList.getString(i));
            if (id != null) {
                found.add(id);
            }
        }
        ListTag ownedList = tag.getList("owned", Tag.TAG_COMPOUND);
        for (int i = 0; i < ownedList.size(); i++) {
            CompoundTag copies = ownedList.getCompound(i);
            add(ResourceLocation.tryParse(copies.getString("id")), copies.getInt("count"));
        }
    }
}
