package com.efkrdnz.magical.client.screen.inscription;

import static com.efkrdnz.magical.client.screen.inscription.InscriptionArt.ink;

import com.efkrdnz.magical.client.screen.CodexLayout.Rect;
import com.efkrdnz.magical.inscription.InscriptionMaterials;
import com.efkrdnz.magical.inscription.core.Circuit;
import com.efkrdnz.magical.inscription.core.Cost;
import com.efkrdnz.magical.registry.MagicalItems;
import com.efkrdnz.magical.inscription.core.Design;
import com.efkrdnz.magical.inscription.core.Drawing;
import com.efkrdnz.magical.inscription.core.Elvish;
import com.efkrdnz.magical.inscription.core.Flourish;
import com.efkrdnz.magical.inscription.core.MarkKind;
import com.efkrdnz.magical.inscription.core.MaterialRow;
import com.efkrdnz.magical.inscription.core.SlotLevels;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;

/** The item: what it is called, the colour it lights in, and how much of what it can carry is used. */
final class AboutPane {
    private static final String KEY = "screen.magical.inscription.";
    private static final int NAME_ROW = 0;
    private static final int LIGHT_ROW = 1;
    private static final int WRITTEN_ROW = 2;
    private static final int SWATCHES = DyeColor.values().length + 1;

    /** What is being typed into, if anything. */
    private enum Typing { NONE, NAME, FLOURISH }

    private final TableBench bench;
    private Typing typing = Typing.NONE;
    private String typed = "";

    AboutPane(TableBench bench) {
        this.bench = bench;
    }

    boolean naming() {
        return typing != Typing.NONE;
    }

    void type(char c) {
        if (typing == Typing.FLOURISH) {
            if (typed.length() < Flourish.MAX_TEXT && Elvish.has(c)) {
                typed += Character.toUpperCase(c);
            }
            return;
        }
        String next = Drawing.cleanName(typed + c);
        if (typed.length() < Drawing.MAX_NAME && (c == ' ' || !next.equals(typed))) {
            typed = c == ' ' ? typed + c : typed.endsWith(" ") ? typed + next.charAt(next.length() - 1) : next;
        }
    }

    void backspace() {
        typed = typed.isEmpty() ? typed : typed.substring(0, typed.length() - 1);
    }

    /** Stops naming. What was typed is kept unless it is thrown away. */
    void named(boolean keep) {
        if (typing == Typing.NAME && keep) {
            bench.edit(bench.drawing().named(typed));
        } else if (typing == Typing.FLOURISH && keep) {
            bench.edit(bench.drawing().written(bench.drawing().flourish().text(typed)));
        }
        typing = Typing.NONE;
    }

    /** The word that turns the lettering from one edge to the other. */
    private static Rect edgeButton(Rect row, Font font, String word) {
        int w = font.width(word) + 2;
        return new Rect("edge", row.right() - w, row.y(), w, row.h());
    }

    private static int colour(int swatch) {
        return swatch == 0 ? Drawing.LIGHT : DyeColor.byId(swatch - 1).getFireworkColor();
    }

    private static Rect swatch(Rect row, int index) {
        int w = Math.min(InscriptionTableLayout.SWATCH, row.w() / SWATCHES);
        return new Rect("swatch", row.x() + index * w, row.y(), w, InscriptionTableLayout.SWATCH);
    }

    void paint(GuiGraphics g, Font font, Rect pane, double mx, double my, float alpha, long blink) {
        Rect name = InscriptionTableLayout.row(pane, NAME_ROW);
        boolean namingNow = typing == Typing.NAME;
        String shown = namingNow ? typed + (blink / 6 % 2 == 0 ? "_" : "") : bench.drawing().name();
        boolean none = !namingNow && shown.isEmpty();
        g.drawString(font, InscriptionArt.cut(font, none ? Component.translatable(KEY + "unnamed").getString() : shown, name.w()), name.x(), name.y(),
                ink(namingNow || InscriptionArt.in(name, mx, my) ? InscriptionArt.BRIGHT : none ? InscriptionArt.MUTED : InscriptionArt.GOLD, alpha), true);
        written(g, font, pane, mx, my, alpha, blink);
        Rect light = InscriptionTableLayout.row(pane, LIGHT_ROW);
        for (int i = 0; i < SWATCHES; i++) {
            Rect swatch = swatch(light, i);
            boolean on = bench.drawing().light() == colour(i);
            g.fill(swatch.x(), swatch.y() + (on ? 0 : 2), swatch.x() + swatch.w() - 1, swatch.y() + (on ? 8 : 7), ink(colour(i), alpha));
        }
        int row = WRITTEN_ROW + 1;
        if (bench.costs() && bench.target() != null) {
            bill(g, font, InscriptionTableLayout.row(pane, row++), alpha);
        }
        for (Count count : counts()) {
            if (row < InscriptionTableLayout.rows(pane)) {
                Rect at = InscriptionTableLayout.row(pane, row++);
                g.drawString(font, InscriptionArt.cut(font, count.text(), at.w()), at.x(), at.y(),
                        ink(count.over() ? InscriptionArt.RED : InscriptionArt.MUTED, alpha), true);
            }
        }
    }

    private record Count(String text, boolean over) {
    }

    /** The Elv-ish line: what it says, or a prompt; which edge it is on; whether all of it found room. */
    private void written(GuiGraphics g, Font font, Rect pane, double mx, double my, float alpha, long blink) {
        Rect row = InscriptionTableLayout.row(pane, WRITTEN_ROW);
        Flourish flourish = bench.drawing().flourish();
        String edge = Component.translatable(KEY + "flourish." + flourish.edge().key()).getString();
        Rect button = edgeButton(row, font, edge);
        boolean writing = typing == Typing.FLOURISH;
        int left = writing ? 0 : flourish.lay(bench.design()).left();
        String text = writing ? typed + (blink / 6 % 2 == 0 ? "_" : "")
                : flourish.isEmpty() ? Component.translatable(KEY + "flourish").getString()
                : left > 0 ? Component.translatable(KEY + "flourish.no_room", flourish.text(), left).getString() : flourish.text();
        int colour = writing || InscriptionArt.in(row, mx, my) && !InscriptionArt.in(button, mx, my) ? InscriptionArt.BRIGHT
                : flourish.isEmpty() ? InscriptionArt.MUTED : left > 0 ? InscriptionArt.AMBER : InscriptionArt.GILT;
        g.drawString(font, InscriptionArt.cut(font, text, row.w() - button.w() - 4), row.x(), row.y(), ink(colour, alpha), true);
        g.drawString(font, edge, button.x() + 1, button.y(), ink(InscriptionArt.in(button, mx, my) ? InscriptionArt.BRIGHT : InscriptionArt.FAINT, alpha),
                true);
    }

    /** What cutting it takes, item by item, short ones in red; what comes back in a paler colour with a plus. */
    private void bill(GuiGraphics g, Font font, Rect row, float alpha) {
        Cost bill = bench.bill();
        net.minecraft.world.entity.player.Inventory pack = net.minecraft.client.Minecraft.getInstance().player.getInventory();
        java.util.List<net.minecraft.world.item.Item> items = new java.util.ArrayList<>();
        java.util.List<Integer> counts = new java.util.ArrayList<>();
        items.add(MagicalItems.ETCHING_DUST.get());
        counts.add(bill.dust());
        items.add(MagicalItems.CASTER_STONE.get());
        counts.add(bill.stones());
        for (int level = 1; level <= SlotLevels.MAX; level++) {
            items.add(MagicalItems.slotCrystal(level).get());
            counts.add(bill.crystals(level));
        }
        String takes = Component.translatable(KEY + (bill.isFree() ? "costs_nothing" : "costs")).getString();
        g.drawString(font, takes, row.x(), row.y(), ink(InscriptionArt.MUTED, alpha), true);
        int x = row.x() + font.width(takes) + 3;
        for (int i = 0; i < items.size(); i++) {
            int count = counts.get(i);
            if (count == 0 || x > row.right() - 12) {
                continue;
            }
            g.pose().pushPose();
            g.pose().translate(x, row.y() - 1, 0.0F);
            g.pose().scale(0.625F, 0.625F, 1.0F);
            g.renderItem(new net.minecraft.world.item.ItemStack(items.get(i)), 0, 0);
            g.pose().popPose();
            String text = count > 0 ? Integer.toString(count) : "+" + -count;
            boolean shortOf = count > 0 && InscriptionMaterials.count(pack, items.get(i)) < count;
            g.drawString(font, text, x + 10, row.y(), ink(shortOf ? InscriptionArt.RED : count > 0 ? InscriptionArt.NEAR : InscriptionArt.GILT, alpha), true);
            x += 13 + font.width(text);
        }
    }

    private java.util.List<Count> counts() {
        Circuit circuit = bench.run().circuit();
        Design design = circuit.design();
        MaterialRow material = bench.material();
        int slots = circuit.slots(0);
        int casters = design.cellsOf(MarkKind.CASTER).size();
        java.util.List<Count> counts = new java.util.ArrayList<>();
        if (material == null) {
            counts.add(new Count(Component.translatable(KEY + "practice").getString(), false));
            counts.add(new Count(Component.translatable(KEY + "slots", slots).getString(), false));
            counts.add(new Count(Component.translatable(KEY + "casters", casters).getString(), false));
        } else {
            counts.add(new Count(Component.translatable(KEY + "up_to", SlotLevels.numeral(material.level())).getString(), false));
            counts.add(new Count(Component.translatable(KEY + "slots_of", slots, material.slots()).getString(), slots > material.slots()));
            counts.add(new Count(Component.translatable(KEY + "casters_of", casters, material.casters()).getString(), casters > material.casters()));
        }
        counts.add(new Count(Component.translatable(KEY + "cells_parts", design.cut(), Design.MAX_CELLS, design.parts(), Design.MAX_PARTS).getString(),
                design.cut() > Design.MAX_CELLS || design.parts() > Design.MAX_PARTS));
        return counts;
    }

    boolean press(Rect pane, Font font, double mx, double my) {
        if (InscriptionArt.in(InscriptionTableLayout.row(pane, NAME_ROW), mx, my)) {
            typing = Typing.NAME;
            typed = bench.drawing().name();
            return true;
        }
        Rect written = InscriptionTableLayout.row(pane, WRITTEN_ROW);
        Flourish flourish = bench.drawing().flourish();
        Rect button = edgeButton(written, font, Component.translatable(KEY + "flourish." + flourish.edge().key()).getString());
        if (InscriptionArt.in(button, mx, my)) {
            Flourish.Edge other = flourish.edge() == Flourish.Edge.TOP ? Flourish.Edge.BOTTOM : Flourish.Edge.TOP;
            bench.edit(bench.drawing().written(flourish.edge(other)));
            return true;
        }
        if (InscriptionArt.in(written, mx, my)) {
            typing = Typing.FLOURISH;
            typed = flourish.text();
            return true;
        }
        Rect light = InscriptionTableLayout.row(pane, LIGHT_ROW);
        for (int i = 0; i < SWATCHES; i++) {
            if (InscriptionArt.in(swatch(light, i), mx, my)) {
                bench.edit(bench.drawing().lit(colour(i)));
                return true;
            }
        }
        return false;
    }
}
