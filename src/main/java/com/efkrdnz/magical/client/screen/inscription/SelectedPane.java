package com.efkrdnz.magical.client.screen.inscription;

import static com.efkrdnz.magical.client.screen.inscription.InscriptionArt.ink;

import com.efkrdnz.magical.client.screen.CodexLayout.Rect;
import com.efkrdnz.magical.client.text.SkillNameText;
import com.efkrdnz.magical.inscription.core.Charge;
import com.efkrdnz.magical.inscription.core.Expr;
import com.efkrdnz.magical.inscription.core.Facing;
import com.efkrdnz.magical.inscription.core.Mark;
import com.efkrdnz.magical.inscription.core.MarkKind;
import com.efkrdnz.magical.inscription.core.Part;
import com.efkrdnz.magical.inscription.core.Reading;
import com.efkrdnz.magical.inscription.core.SlotLevels;
import com.efkrdnz.magical.inscription.core.Spell;
import com.efkrdnz.magical.inscription.core.Trigger;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.network.PourPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

/** The mark that is looked at, a row a thing about it. Left is the next, right the one before, and so is the wheel. */
final class SelectedPane {
    private static final String KEY = "screen.magical.inscription.";
    private static final int LABEL = 46;

    /** One row: what it is, what it says, and what a press does to it (1 the next, -1 the one before). */
    private record Row(String label, String value, int colour, IntConsumer turn, boolean wheels) {
        private Row(String label, String value, int colour, IntConsumer turn) {
            this(label, value, colour, turn, turn != null);
        }
    }

    private final TableBench bench;
    private final Runnable pick;

    SelectedPane(TableBench bench, Runnable pick) {
        this.bench = bench;
        this.pick = pick;
    }

    private static String say(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }

    void paint(GuiGraphics g, Font font, Rect pane, double mx, double my, float alpha) {
        Mark mark = bench.looked();
        if (mark == null) {
            hints(g, font, pane, alpha);
            return;
        }
        List<Row> rows = rows(mark);
        int most = InscriptionTableLayout.rows(pane);
        for (int i = 0; i < Math.min(rows.size(), most); i++) {
            Rect at = InscriptionTableLayout.row(pane, i);
            Row row = rows.get(i);
            boolean hover = row.turn() != null && InscriptionArt.in(at, mx, my);
            if (hover) {
                g.fill(at.x() - 2, at.y() - 1, at.x() + at.w(), at.y() + at.h() - 1, ink(0xFFFFFF, 0.08F * alpha));
            }
            int x = at.x();
            if (!row.label().isEmpty()) {
                g.drawString(font, InscriptionArt.cut(font, row.label(), LABEL - 2), x, at.y(), ink(InscriptionArt.MUTED, alpha), true);
                x += LABEL;
            }
            g.drawString(font, InscriptionArt.cut(font, row.value(), at.x() + at.w() - x), x, at.y(),
                    ink(hover ? InscriptionArt.BRIGHT : row.colour(), alpha), true);
        }
        if (!mark.is(MarkKind.CASTER)) {
            description(g, font, pane, mark, rows.size(), alpha);
        }
    }

    /** What the mark does, down whatever rows are left. */
    private static void description(GuiGraphics g, Font font, Rect pane, Mark mark, int from, float alpha) {
        int row = from;
        int width = InscriptionTableLayout.row(pane, 0).w();
        for (var line : font.split(Component.translatable("inscription.magical.mark." + mark.kind().key() + ".desc"), width)) {
            if (row < InscriptionTableLayout.rows(pane)) {
                Rect at = InscriptionTableLayout.row(pane, row++);
                g.drawString(font, line, at.x(), at.y(), ink(InscriptionArt.MUTED, alpha), true);
            }
        }
    }

    private void hints(GuiGraphics g, Font font, Rect pane, float alpha) {
        int y = pane.y();
        for (int i = 1; i <= 9 && y + 9 <= pane.y() + pane.h(); i++) {
            for (var line : font.split(Component.translatable(KEY + "hint." + i), pane.w())) {
                if (y + 9 <= pane.y() + pane.h()) {
                    g.drawString(font, line, pane.x(), y, ink(InscriptionArt.MUTED, alpha), true);
                    y += 10;
                }
            }
        }
    }

    /** The wheel turns what has a next and a one before, and nothing else. */
    boolean wheel(Rect pane, double mx, double my, int by) {
        Mark mark = bench.looked();
        List<Row> rows = mark == null ? List.of() : rows(mark);
        for (int i = 0; i < Math.min(rows.size(), InscriptionTableLayout.rows(pane)); i++) {
            if (InscriptionArt.in(InscriptionTableLayout.row(pane, i), mx, my) && rows.get(i).wheels()) {
                rows.get(i).turn().accept(by);
                return true;
            }
        }
        return false;
    }

    boolean press(Rect pane, double mx, double my, int by) {
        Mark mark = bench.looked();
        if (mark == null) {
            return false;
        }
        List<Row> rows = rows(mark);
        for (int i = 0; i < Math.min(rows.size(), InscriptionTableLayout.rows(pane)); i++) {
            if (InscriptionArt.in(InscriptionTableLayout.row(pane, i), mx, my) && rows.get(i).turn() != null) {
                rows.get(i).turn().accept(by);
                return true;
            }
        }
        return false;
    }

    private List<Row> rows(Mark mark) {
        List<Row> rows = new ArrayList<>();
        rows.add(new Row("", say("inscription.magical.mark." + mark.kind().key()), InscriptionArt.GOLD, null));
        if (!mark.kind().metal()) {
            rows.add(new Row(say(KEY + "facing"), say(KEY + "facing." + mark.facing().name().toLowerCase(java.util.Locale.ROOT)),
                    InscriptionArt.NEAR, by -> bench.change(mark.facing(Facing.of(mark.facing().ordinal() + by)))));
        }
        String meaning = meaning(mark);
        if (!meaning.isEmpty() && mark.kind() != MarkKind.CASTER) {
            rows.add(new Row(say(KEY + "value." + mark.kind().key()), meaning,
                    worksHere(mark) ? InscriptionArt.NEAR : InscriptionArt.AMBER, by -> bench.change(mark.wheel(by))));
        }
        if (mark.is(MarkKind.CONTACT)) {
            rows.add(new Row(say(KEY + "sense"), say(KEY + (mark.flag() ? "sense.closed" : "sense.open")), InscriptionArt.NEAR,
                    by -> bench.change(mark.flipped())));
        }
        Part battery = mark.is(MarkKind.CAPACITOR) ? bench.battery() : null;
        if (battery != null) {
            slots(rows, battery);
        }
        if (mark.is(MarkKind.CASTER)) {
            caster(rows, mark);
        }
        return rows;
    }

    /** What is in the battery of the item itself, and the pour. */
    private void slots(List<Row> rows, Part battery) {
        Charge charge = bench.charge();
        rows.add(new Row(say(KEY + "full"), charge.full(battery) + " / " + battery.slots(), InscriptionArt.NEAR, null));
        int wants = charge.wants(battery);
        if (wants > 0) {
            rows.add(new Row("", say(KEY + "pour", wants), InscriptionArt.GOLD,
                    by -> PacketDistributor.sendToServer(new PourPayload(bench.target().slot(), battery.first())), false));
        }
    }

    private boolean worksHere(Mark mark) {
        return !mark.is(MarkKind.CONTACT) || mark.trigger().worksOn(bench.plate().carry());
    }

    private void caster(List<Row> rows, Mark mark) {
        Spell spell = mark.spell();
        rows.add(new Row(say(KEY + "level"), level(mark.value()), InscriptionArt.NEAR, by -> bench.change(mark.wheel(by))));
        if (spell.kind() == Spell.Kind.VERSES) {
            rows.add(new Row(say(KEY + "from"), say("inscription.magical.from." + Spell.key(spell.from())), InscriptionArt.NEAR,
                    by -> bench.change(mark.spell(spell.with(turn(Spell.From.values(), spell.from(), by))))));
        }
        rows.add(new Row(say(KEY + "at"), say("inscription.magical.at." + Spell.key(spell.at())), InscriptionArt.NEAR,
                by -> bench.change(mark.spell(spell.with(turn(Spell.At.values(), spell.at(), by))))));
        rows.add(new Row(say(KEY + "casts"), say(KEY + "pick"), InscriptionArt.GOLD, by -> pick.run(), false));
        for (int i = 0; i < spell.ids().size(); i++) {
            int index = i;
            rows.add(new Row("", "- " + name(spell.kind(), spell.ids().get(i)), InscriptionArt.NEAR, by -> {
                List<String> left = new ArrayList<>(spell.ids());
                left.remove(index);
                bench.change(mark.spell(spell.withIds(spell.kind(), left)));
            }, false));
        }
    }

    private static <E> E turn(E[] all, E now, int by) {
        for (int i = 0; i < all.length; i++) {
            if (all[i] == now) {
                return all[Math.floorMod(i + by, all.length)];
            }
        }
        return now;
    }

    private static String level(int level) {
        return say(KEY + (level == 0 ? "cantrip" : "slot"), SlotLevels.numeral(level), SlotLevels.mana(level));
    }

    /** What a mark's value is worth, in words. */
    static String meaning(Mark mark) {
        return switch (mark.kind()) {
            case CAPACITOR, CASTER -> level(mark.value());
            case RESISTOR -> say(KEY + "waits", mark.value(), Expr.seconds(mark.value()));
            case INDUCTOR -> say(KEY + "holds", mark.value(), Expr.seconds(mark.value() * mark.value()), Reading.holds(mark.value()));
            case JUNCTION -> say(KEY + "junction." + mark.value());
            case GAP -> say(KEY + "gap." + mark.value());
            case LINK -> Integer.toString(mark.value());
            case CONTACT -> say("inscription.magical.trigger." + Trigger.of(mark.value()).key());
            case LETTER -> Character.toString((char) mark.value());
            case RUNE -> {
                String rune = com.efkrdnz.magical.inscription.core.RuneIndex.id(mark.value());
                yield rune == null ? "" : say("forge.magical.glyph." + rune);
            }
            default -> "";
        };
    }

    static String name(Spell.Kind kind, String raw) {
        ResourceLocation id = ResourceLocation.tryParse(raw);
        MagicSkillDefinition skill = kind == Spell.Kind.SKILL && id != null ? MagicContent.get(id) : null;
        if (skill != null) {
            return SkillNameText.plain(skill).getString();
        }
        return Component.translatable(Reading.nameKey(kind, raw)).getString();
    }
}
