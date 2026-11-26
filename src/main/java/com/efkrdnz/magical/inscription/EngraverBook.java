package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.inscription.core.Mark;
import com.efkrdnz.magical.inscription.core.MarkKind;
import com.efkrdnz.magical.inscription.core.Design;
import com.efkrdnz.magical.inscription.core.PlateKind;
import com.efkrdnz.magical.inscription.core.Review;
import com.efkrdnz.magical.inscription.core.SlotLevels;
import com.efkrdnz.magical.inscription.core.Spell;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.cast.SkillCastHandler;
import com.efkrdnz.magical.magic.cast.SkillCastRegistry;
import com.efkrdnz.magical.magic.incantation.Verse;
import com.efkrdnz.magical.magic.incantation.VerseContent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

/**
 * What one engraver can put in a caster: the skills they have, and the copies of verses that are free,
 * with those already cut into the item. The table asks it on a client and the server asks it again. It
 * counts the copies it has been asked for, so a new one is made for every review.
 */
public final class EngraverBook implements Review.Book {
    private static final String KEY = "inscription.magical.review.";

    private final PlayerMagicState state;
    private final Map<ResourceLocation, Integer> cut;
    private final Map<ResourceLocation, Integer> asked = new HashMap<>();

    /** @param before the design the item has now, or null */
    public EngraverBook(PlayerMagicState state, Design before) {
        this.state = state;
        this.cut = copies(before);
    }

    @Override
    public String refusal(Spell spell, int level, PlateKind plate) {
        return spell.kind() == Spell.Kind.SKILL ? skill(spell, level) : verses(spell, level);
    }

    private String skill(Spell spell, int level) {
        ResourceLocation id = ResourceLocation.tryParse(spell.ids().get(0));
        MagicSkillDefinition skill = id == null ? null : MagicContent.get(id);
        if (skill == null || !castable(skill)) {
            return KEY + "not_castable";
        }
        if (!state.hasUnlocked(id)) {
            return KEY + "no_skill";
        }
        return skill.tier() + 1 == level ? null : KEY + "wrong_level";
    }

    /** A skill that can be set off by something nobody is pressing. */
    public static boolean castable(MagicSkillDefinition skill) {
        if (skill.tier() < 0 || MagicContent.isSubSkill(skill.id()) || MagicContent.isAuthoritySkill(skill.id())
                || MagicContent.isCommandOnly(skill.id()) || MagicContent.isKinesis(skill.id())) {
            return false;
        }
        SkillCastHandler handler = SkillCastRegistry.get(skill.id());
        return SkillCastRegistry.has(skill.id()) && !handler.selfManaged() && !handler.holdGated() && !handler.holdable();
    }

    private String verses(Spell spell, int level) {
        int mana = 0;
        Map<ResourceLocation, Integer> wanted = new HashMap<>(asked);
        for (String raw : spell.ids()) {
            ResourceLocation id = ResourceLocation.tryParse(raw);
            Verse verse = id == null ? null : VerseContent.CATALOGUE.get(id);
            if (verse == null) {
                return KEY + "no_verse";
            }
            if (level == 0 && !verse.unlimited()) {
                return KEY + "limited_verse";
            }
            mana += Math.max(0, verse.mana());
            if (wanted.merge(id, 1, Integer::sum) > free(id)) {
                return KEY + "no_copy";
            }
        }
        if (mana > SlotLevels.mana(level)) {
            return KEY + "too_dear";
        }
        asked.putAll(wanted);
        return null;
    }

    /** Copies that could be cut into this item, with those that already are. */
    public int free(ResourceLocation id) {
        return state.grimoire().free(id) + cut.getOrDefault(id, 0);
    }

    /** Every verse in a design and how many of it. */
    public static Map<ResourceLocation, Integer> copies(Design design) {
        Map<ResourceLocation, Integer> copies = new HashMap<>();
        for (ResourceLocation id : verseList(design)) {
            copies.merge(id, 1, Integer::sum);
        }
        return copies;
    }

    /** Every verse in a design, one entry a copy. */
    public static List<ResourceLocation> verseList(Design design) {
        List<ResourceLocation> verses = new ArrayList<>();
        if (design == null) {
            return verses;
        }
        for (int cell : design.cellsOf(MarkKind.CASTER)) {
            Mark caster = design.at(cell);
            if (caster.spell().kind() == Spell.Kind.VERSES) {
                for (String raw : caster.spell().ids()) {
                    ResourceLocation id = ResourceLocation.tryParse(raw);
                    if (id != null && VerseContent.CATALOGUE.contains(id)) {
                        verses.add(id);
                    }
                }
            }
        }
        return verses;
    }
}
