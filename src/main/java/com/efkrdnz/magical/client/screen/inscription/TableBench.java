package com.efkrdnz.magical.client.screen.inscription;

import com.efkrdnz.magical.client.ClientMagicState;
import com.efkrdnz.magical.inscription.EngraverBook;
import com.efkrdnz.magical.inscription.ChargeCodec;
import com.efkrdnz.magical.inscription.Inscription;
import com.efkrdnz.magical.inscription.InscriptionMaterials;
import com.efkrdnz.magical.inscription.Plates;
import com.efkrdnz.magical.inscription.core.Charge;
import com.efkrdnz.magical.inscription.core.Circuit;
import com.efkrdnz.magical.inscription.core.Cost;
import com.efkrdnz.magical.inscription.core.Design;
import com.efkrdnz.magical.inscription.core.Drawing;
import com.efkrdnz.magical.inscription.core.Edits;
import com.efkrdnz.magical.inscription.core.Mark;
import com.efkrdnz.magical.inscription.core.MarkKind;
import com.efkrdnz.magical.inscription.core.MaterialRow;
import com.efkrdnz.magical.inscription.core.Part;
import com.efkrdnz.magical.inscription.core.PlateKind;
import com.efkrdnz.magical.inscription.core.Reading;
import com.efkrdnz.magical.inscription.core.Review;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** What is on the table: the item, the drawing and everything it has been, the mark in hand and the test run. */
final class TableBench {
    /** An item that can be cut, and where it is carried. */
    record Target(int slot, ItemStack stack) {
        private boolean is(Target other) {
            return other != null && other.slot == slot && ItemStack.isSameItem(other.stack, stack);
        }

        private Object cut() {
            Inscription inscription = Inscription.of(stack);
            return inscription == null ? "" : inscription.id();
        }
    }

    /** Marks lifted off a plate, to be set down again. Null for a cell that was empty. */
    record Clip(int width, int height, Mark[] marks) {
    }

    private final Map<Object, Edits> kept = new HashMap<>();
    private List<Target> items = List.of();
    private Target target;
    private boolean expecting;
    private PlateKind draft = PlateKind.BLADE;
    private Edits edits = Edits.of(Drawing.blank(PlateKind.BLADE));
    private final TableRun run = new TableRun(edits.now().design());
    private Mark hand;
    private boolean pen;
    private int cell = -1;
    private Set<Integer> selection = Set.of();
    private Clip clip;
    private List<Reading.Line> reading = List.of();
    private List<Review.Problem> problems = List.of();
    private boolean costs;

    // ------------------------------------------------------------------ items

    /** Looks through what is carried. The item on the table stays there while it is still carried. */
    void refresh() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        Inventory inventory = minecraft.player.getInventory();
        List<Target> found = new ArrayList<>();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (Plates.of(stack) != null) {
                found.add(new Target(slot, stack.copy()));
            }
        }
        items = List.copyOf(found);
        if (target != null) {
            Target still = null;
            for (Target item : items) {
                boolean same = item.is(target) && (expecting || item.cut().equals(target.cut()));
                still = same ? item : still;
            }
            if (still == null) {
                takeDraft(Plates.of(target.stack()));
            } else {
                target = still;
            }
        }
        review();
    }

    /** While an answer is on its way, what is cut into the item may change under the drawing. */
    void expect(boolean change) {
        expecting = change;
    }

    List<Target> items() {
        return items;
    }

    Target target() {
        return target;
    }

    private Object key() {
        return target == null ? draft : target.slot() + " " + BuiltInRegistries.ITEM.getKey(target.stack().getItem()) + " " + target.cut();
    }

    /** Puts this item on the table, with what was being drawn on it or what is cut into it. */
    void take(Target next) {
        kept.put(key(), edits);
        target = next;
        Inscription cut = Inscription.of(next.stack());
        Drawing first = cut == null ? Drawing.blank(Plates.of(next.stack())) : cut.drawing();
        // A weapon forged before its runes were laid on plates gets them now, wired as drawn.
        com.efkrdnz.magical.inscription.core.Design runes = com.efkrdnz.magical.inscription.ForgeRunes.forTable(next.stack());
        if (runes != null && !runes.equals(first.design())) {
            first = new Drawing(runes, first.name(), first.light(), first.flourish());
        }
        lay(kept.getOrDefault(key(), Edits.of(first)));
    }

    /** Puts a practice plate of this kind on the table. Nothing can be cut into one. */
    void takeDraft(PlateKind kind) {
        kept.put(key(), edits);
        target = null;
        draft = kind;
        lay(kept.getOrDefault(key(), Edits.of(Drawing.blank(kind))));
    }

    private void lay(Edits next) {
        edits = next;
        cell = -1;
        selection = Set.of();
        changed();
    }

    PlateKind draftKind() {
        return draft;
    }

    MaterialRow material() {
        return target == null ? null : Plates.material(target.stack());
    }

    /** What is cut into the item now, or null. */
    Inscription cut() {
        return target == null ? null : Inscription.of(target.stack());
    }

    /** Whether the drawing is something other than what is cut. */
    boolean unsaved() {
        Inscription cut = cut();
        return target != null && (cut == null ? !design().isEmpty() : !cut.drawing().equals(drawing()));
    }

    /** Nothing is drawn on an item that is cut: engraving it now scrapes it clean. */
    boolean scrapes() {
        return design().isEmpty() && cut() != null;
    }

    /** The cells of the item on the table that a burst has scorched. */
    Set<Integer> scorched() {
        return target == null ? Set.of() : ChargeCodec.of(target.stack()).scorched();
    }

    /** What is drawn is what is cut, and some of it is scorched: engraving it again mends it. */
    boolean mends() {
        return !unsaved() && cut() != null && !scorched().isEmpty();
    }

    /** The battery that is looked at as it is in the item itself, or null: only what is cut can be poured into. */
    Part battery() {
        Circuit circuit = target == null || unsaved() ? null : ChargeCodec.circuit(target.stack());
        Part part = circuit == null || cell < 0 || cell >= circuit.design().plate().cells() ? null : circuit.partAt(cell);
        return part != null && part.holdsSlots() ? part : null;
    }

    Charge charge() {
        return target == null ? Charge.EMPTY : ChargeCodec.of(target.stack());
    }

    boolean mayEngrave() {
        return (unsaved() || mends()) && !Review.refuses(problems) && affords();
    }

    /** Whether the server takes dust, stones and crystals for what is cut. */
    void costs(boolean on) {
        costs = on;
    }

    boolean costs() {
        return costs && !Minecraft.getInstance().player.getAbilities().instabuild;
    }

    /** What engraving the drawing would take or give back, or nothing when it costs nothing. */
    Cost bill() {
        return target == null ? Cost.NONE : InscriptionMaterials.bill(cut(), design(), costs());
    }

    boolean affords() {
        return InscriptionMaterials.has(Minecraft.getInstance().player.getInventory(), bill());
    }

    ResourceLocation targetItem() {
        return BuiltInRegistries.ITEM.getKey(target.stack().getItem());
    }

    // ------------------------------------------------------------------ the drawing

    Drawing drawing() {
        return edits.now();
    }

    Design design() {
        return edits.now().design();
    }

    PlateKind plate() {
        return design().plate();
    }

    TableRun run() {
        return run;
    }

    void edit(Design next) {
        edit(drawing().with(next));
    }

    void edit(Drawing next) {
        Edits after = edits.then(next);
        if (after != edits) {
            boolean recut = !next.design().equals(design());
            edits = after;
            if (recut) {
                changed();
            }
        }
    }

    /** A drawing from somewhere else: onto this plate when it is one, or onto a practice plate. */
    /**
     * Lays a drawing on the table as Paste does. On a forged weapon its runes are matched to the weapon's own
     * (a shared design never gives a weapon a rune it was not forged with, nor takes one away); on an item
     * that was never forged they are left out. A practice plate takes them as they are.
     */
    com.efkrdnz.magical.inscription.core.RuneFit receive(Drawing drawing) {
        if (drawing.design().plate() != plate()) {
            takeDraft(drawing.design().plate());
        }
        com.efkrdnz.magical.inscription.core.RuneFit fit = target == null
                ? com.efkrdnz.magical.inscription.core.RuneFit.none(drawing.design())
                : com.efkrdnz.magical.inscription.ForgeRunes.fitTo(target.stack(), drawing.design());
        edit(fit.changed() ? new Drawing(fit.design(), drawing.name(), drawing.light(), drawing.flourish()) : drawing);
        return fit;
    }

    /** Whether what is on the table is a forged weapon, whose runes a shared design can be laid onto. */
    boolean forged() {
        return target != null && com.efkrdnz.magical.forge.ForgedWeapons.get(target.stack()).isPresent();
    }

    boolean canUndo() {
        return edits.canUndo();
    }

    boolean canRedo() {
        return edits.canRedo();
    }

    void undo() {
        edits = edits.undo();
        changed();
    }

    void redo() {
        edits = edits.redo();
        changed();
    }

    private void changed() {
        run.load(design());
        if (design().at(cell) == null) {
            cell = -1;
        }
        Set<Integer> still = new HashSet<>(selection);
        still.removeIf(selected -> design().at(selected) == null);
        selection = Set.copyOf(still);
        reading = Reading.of(run.circuit());
        review();
    }

    private void review() {
        Inscription cut = cut();
        Review.Book book = target == null ? Review.Book.OPEN
                : new EngraverBook(ClientMagicState.get(), cut == null ? null : cut.design());
        List<Review.Problem> found = new java.util.ArrayList<>(Review.of(run.circuit(), material(), book));
        java.util.Optional<com.efkrdnz.magical.forge.ForgedWeapon> forged = target == null ? java.util.Optional.empty()
                : com.efkrdnz.magical.forge.ForgedWeapons.get(target.stack());
        // The server asks the same: a forged weapon keeps its hilt, a form and an element, and gains no rune.
        forged.ifPresent(weapon -> found.addAll(0, Review.runes(run.circuit(),
                com.efkrdnz.magical.inscription.ForgeRunes.forged(weapon))));
        problems = List.copyOf(found);
    }

    List<Reading.Line> reading() {
        return reading;
    }

    List<Review.Problem> problems() {
        return problems;
    }

    // ------------------------------------------------------------------ the hand and what is selected

    /** The mark that will be laid, or null when the hand is empty. */
    Mark hand() {
        return hand;
    }

    void hold(Mark next) {
        hand = next;
        pen = false;
    }

    /** Whether the pen is in hand: marks are drawn rather than laid. */
    boolean pen() {
        return pen;
    }

    void takePen() {
        hand = null;
        pen = true;
    }

    boolean holds(MarkKind kind) {
        return hand != null && hand.is(kind);
    }

    int cell() {
        return cell;
    }

    void select(int next) {
        cell = design().at(next) == null ? -1 : next;
    }

    /** The mark that is looked at: the selected one, or else the one in hand. */
    Mark looked() {
        Mark selected = design().at(cell);
        return selected != null ? selected : hand;
    }

    /** Changes what is looked at, where it is. */
    void change(Mark next) {
        if (design().at(cell) != null) {
            edit(design().put(cell, next));
        } else if (hand != null) {
            hand = next;
        }
    }

    Set<Integer> selection() {
        return selection;
    }

    void selectAll(Set<Integer> cells) {
        Set<Integer> marked = new HashSet<>(cells);
        marked.removeIf(selected -> design().at(selected) == null);
        selection = Set.copyOf(marked);
    }

    void scrapeSelection() {
        Set<Integer> gone = new HashSet<>(selection);
        if (gone.isEmpty() && cell >= 0) {
            gone.add(cell);
        }
        edit(design().without(gone));
    }

    void copySelection() {
        if (selection.isEmpty()) {
            return;
        }
        PlateKind plate = plate();
        int left = selection.stream().mapToInt(plate::x).min().orElse(0);
        int top = selection.stream().mapToInt(plate::y).min().orElse(0);
        int width = selection.stream().mapToInt(plate::x).max().orElse(0) - left + 1;
        int height = selection.stream().mapToInt(plate::y).max().orElse(0) - top + 1;
        Mark[] marks = new Mark[width * height];
        for (int selected : selection) {
            marks[(plate.y(selected) - top) * width + plate.x(selected) - left] = design().at(selected);
        }
        clip = new Clip(width, height, marks);
    }

    Clip clip() {
        return clip;
    }

    /** Sets a clip down with its corner here. What would lie off the plate is left out. */
    void paste(Clip what, int x, int y) {
        edit(laid(design(), what, x, y));
        selectAll(covered(what, x, y));
    }

    /** Moves what is selected by this many cells. */
    void moveSelection(int dx, int dy) {
        if (selection.isEmpty() || dx == 0 && dy == 0) {
            return;
        }
        Clip before = clip;
        copySelection();
        Clip moved = clip;
        clip = before;
        PlateKind plate = plate();
        int left = selection.stream().mapToInt(plate::x).min().orElse(0) + dx;
        int top = selection.stream().mapToInt(plate::y).min().orElse(0) + dy;
        edit(laid(design().without(selection), moved, left, top));
        selectAll(covered(moved, left, top));
    }

    private Design laid(Design onto, Clip what, int x, int y) {
        PlateKind plate = onto.plate();
        Mark[] marks = new Mark[plate.cells()];
        for (int at = 0; at < marks.length; at++) {
            marks[at] = onto.at(at);
        }
        for (int i = 0; i < what.marks().length; i++) {
            int cx = x + i % what.width();
            int cy = y + i / what.width();
            if (what.marks()[i] != null && plate.has(cx, cy)) {
                marks[plate.cell(cx, cy)] = what.marks()[i];
            }
        }
        return Design.of(plate, marks);
    }

    private Set<Integer> covered(Clip what, int x, int y) {
        Set<Integer> cells = new HashSet<>();
        for (int i = 0; i < what.marks().length; i++) {
            int cx = x + i % what.width();
            int cy = y + i / what.width();
            if (what.marks()[i] != null && plate().has(cx, cy)) {
                cells.add(plate().cell(cx, cy));
            }
        }
        return cells;
    }
}
