package com.efkrdnz.magical.magic;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

/** The default form is always available, independently of allocated tuning points. */
public final class SkillPerks {
    public static final ResourceLocation NONE = id("none");
    private static final Map<ResourceLocation, SkillPerk> PERKS = new LinkedHashMap<>();
    static {
        add("doom", "patient", "seed", "starfall");
        add("genesis", "spire", "archipelago", "wildwood");
        add("dawn", "noon", "long_dusk", "black_sun");
        add("sunder", "ring", "cross", "severance");
        add("the_deep", "brine_wall", "still_water", "undertow");
        add("before", "silence", "first_clay", "unmade");
        add("event_horizon", "inversion", "lens");
        add("ten_thousand_years", "one_wave");
        add("last_hour", "midnight");
    }
    private SkillPerks() {}
    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("magical", path); }
    private static void add(String skill, String... names) {
        for (int i = 0; i < names.length; i++) {
            ResourceLocation key = id(skill + "_" + names[i]);
            PERKS.put(key, new SkillPerk(key, id(skill), Integer.toString(i + 1)));
        }
    }
    public static SkillPerk get(ResourceLocation id) { return PERKS.get(id); }
    public static List<SkillPerk> forSkill(ResourceLocation skill) {
        return PERKS.values().stream().filter(perk -> perk.skill().equals(skill)).toList();
    }
    public static boolean accepts(ResourceLocation skill, ResourceLocation perk) {
        return NONE.equals(perk) || get(perk) != null && get(perk).skill().equals(skill);
    }
    public static String variant(ResourceLocation perk) {
        SkillPerk entry = get(perk);
        return entry == null ? "" : entry.id().getPath().substring(entry.skill().getPath().length() + 1);
    }
}
