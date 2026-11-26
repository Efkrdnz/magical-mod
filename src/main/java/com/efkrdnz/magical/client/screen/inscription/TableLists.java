package com.efkrdnz.magical.client.screen.inscription;

import com.efkrdnz.magical.client.ClientMagicState;
import com.efkrdnz.magical.client.screen.grimoire.VerseSymbols;
import com.efkrdnz.magical.client.text.SkillNameText;
import com.efkrdnz.magical.inscription.EngraverBook;
import com.efkrdnz.magical.inscription.Inscription;
import com.efkrdnz.magical.inscription.core.Mark;
import com.efkrdnz.magical.inscription.core.MarkKind;
import com.efkrdnz.magical.inscription.core.SlotLevels;
import com.efkrdnz.magical.inscription.core.Spell;
import com.efkrdnz.magical.item.VerseItem;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.incantation.Verse;
import com.efkrdnz.magical.magic.incantation.VerseContent;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** What the engraver has that this caster can hold. The designs are {@link TableDesigns}. */
final class TableLists {
    private static final String KEY = "screen.magical.inscription.";

    private TableLists() {
    }

    static TableList spells(TableBench bench) {
        TableList[] self = new TableList[1];
        Mark looked = bench.looked();
        boolean skill = looked != null && looked.is(MarkKind.CASTER) && looked.spell().kind() == Spell.Kind.SKILL && !looked.spell().isEmpty();
        self[0] = new TableList(List.of(
                new TableList.Page(Component.translatable(KEY + "verses").getString(), () -> verses(bench, self[0])),
                new TableList.Page(Component.translatable(KEY + "skills").getString(), () -> skills(bench, self[0]))), skill ? 1 : 0);
        return self[0];
    }

    private static List<TableList.Entry> verses(TableBench bench, TableList list) {
        Mark caster = bench.looked();
        List<TableList.Entry> entries = new ArrayList<>();
        if (caster == null || !caster.is(MarkKind.CASTER)) {
            list.close();
            return entries;
        }
        PlayerMagicState state = ClientMagicState.get();
        Inscription cut = bench.cut();
        EngraverBook book = new EngraverBook(state, cut == null ? null : cut.design());
        Map<ResourceLocation, Integer> used = EngraverBook.copies(bench.design());
        Spell spell = caster.spell();
        boolean verses = spell.kind() == Spell.Kind.VERSES;
        int spent = verses ? mana(spell) : 0;
        int purse = SlotLevels.mana(caster.value());
        for (Verse verse : VerseContent.CATALOGUE.all()) {
            if (!state.grimoire().knows(verse.id()) || caster.value() == 0 && !verse.unlimited()) {
                continue;
            }
            int left = book.free(verse.id()) - used.getOrDefault(verse.id(), 0);
            boolean fits = spent + Math.max(0, verse.mana()) <= purse && left > 0 && (!verses || spell.ids().size() < Spell.MAX_VERSES);
            entries.add(new TableList.Entry(VerseItem.nameOf(verse.id()).getString(),
                    Component.translatable(KEY + "verse_note", verse.mana(), Math.max(0, left)).getString(),
                    InscriptionArt.NEAR, VerseSymbols.of(verse), verse.type().color(), fits ? () -> add(bench, verse.id(), list) : null));
        }
        if (entries.isEmpty()) {
            entries.add(new TableList.Entry(Component.translatable(KEY + "no_verses").getString(), "", InscriptionArt.MUTED, null, 0, null));
        }
        return entries;
    }

    private static int mana(Spell spell) {
        int mana = 0;
        for (String raw : spell.ids()) {
            ResourceLocation id = ResourceLocation.tryParse(raw);
            Verse verse = id == null ? null : VerseContent.CATALOGUE.get(id);
            mana += verse == null ? 0 : Math.max(0, verse.mana());
        }
        return mana;
    }

    private static void add(TableBench bench, ResourceLocation id, TableList list) {
        Mark caster = bench.looked();
        if (caster == null || !caster.is(MarkKind.CASTER)) {
            return;
        }
        List<String> ids = new ArrayList<>(caster.spell().kind() == Spell.Kind.VERSES ? caster.spell().ids() : List.of());
        ids.add(id.toString());
        bench.change(caster.spell(caster.spell().withIds(Spell.Kind.VERSES, ids)));
        if (ids.size() >= Spell.MAX_VERSES) {
            list.close();
        }
    }

    private static List<TableList.Entry> skills(TableBench bench, TableList list) {
        Mark caster = bench.looked();
        List<TableList.Entry> entries = new ArrayList<>();
        if (caster == null || !caster.is(MarkKind.CASTER)) {
            list.close();
            return entries;
        }
        PlayerMagicState state = ClientMagicState.get();
        for (MagicSkillDefinition skill : MagicContent.allSkills()) {
            if (skill.tier() + 1 == caster.value() && state.hasUnlocked(skill.id()) && EngraverBook.castable(skill)) {
                entries.add(new TableList.Entry(SkillNameText.plain(skill).getString(),
                        Component.translatable(KEY + "tier", skill.tier() + 1).getString(), InscriptionArt.NEAR, null, 0, () -> {
                            Mark held = bench.looked();
                            if (held != null && held.is(MarkKind.CASTER)) {
                                bench.change(held.spell(held.spell().withIds(Spell.Kind.SKILL, List.of(skill.id().toString()))));
                            }
                            list.close();
                        }));
            }
        }
        if (entries.isEmpty()) {
            entries.add(new TableList.Entry(Component.translatable(KEY + (caster.value() == 0 ? "no_cantrip_skills" : "no_skills"),
                    SlotLevels.numeral(caster.value())).getString(), "", InscriptionArt.MUTED, null, 0, null));
        }
        return entries;
    }
}
