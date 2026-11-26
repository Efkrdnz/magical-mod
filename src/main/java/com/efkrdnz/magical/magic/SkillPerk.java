package com.efkrdnz.magical.magic;

import net.minecraft.resources.ResourceLocation;

/** A behavioral variant; its id is saved, while its order is only presentation. */
public record SkillPerk(ResourceLocation id, ResourceLocation skill, String glyph) {
    public String nameKey() { return "perk.magical." + id.getPath(); }
    public String descriptionKey() { return nameKey() + ".desc"; }
}
