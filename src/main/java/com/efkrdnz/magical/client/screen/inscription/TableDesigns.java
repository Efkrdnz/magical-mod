package com.efkrdnz.magical.client.screen.inscription;

import com.efkrdnz.magical.client.inscription.DesignFiles;
import com.efkrdnz.magical.inscription.core.DesignFile;
import com.efkrdnz.magical.inscription.core.Examples;
import com.efkrdnz.magical.inscription.core.PlateKind;
import com.efkrdnz.magical.inscription.examples.ExampleShelf;
import com.efkrdnz.magical.inscription.files.DesignFolder;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;

/**
 * The Designs list: what fits the plate on the table, every shipped example, and the player's own
 * folder, which can be saved into and opened.
 */
final class TableDesigns {
    private static final String KEY = "screen.magical.inscription.";
    private static final long CONFIRM_MILLIS = 4000L;

    private final TableBench bench;
    private final BiConsumer<String, Integer> tell;
    private final DesignFolder folder = DesignFiles.folder();
    private final TableList list;
    private List<DesignFolder.Listed> mine;
    private String confirming;
    private long confirmUntil;

    private TableDesigns(TableBench bench, BiConsumer<String, Integer> tell) {
        this.bench = bench;
        this.tell = tell;
        this.mine = folder.list();
        this.list = new TableList(List.of(
                new TableList.Page(say(KEY + "designs.fits"), this::fits),
                new TableList.Page(say(KEY + "designs.examples"), this::examples),
                new TableList.Page(say(KEY + "designs.mine"), this::mine)), 0);
    }

    static TableList open(TableBench bench, BiConsumer<String, Integer> tell) {
        return new TableDesigns(bench, tell).list;
    }

    private List<TableList.Entry> fits() {
        PlateKind plate = bench.plate();
        List<TableList.Entry> entries = new ArrayList<>();
        for (ExampleShelf.Shelved shelved : ExampleShelf.shown()) {
            if (fitsHere(shelved.entry(), plate)) {
                design(entries, shelved.entry());
            }
        }
        for (DesignFolder.Listed listed : mine) {
            if (listed.ok() && fitsHere(listed.entry(), plate)) {
                design(entries, listed.entry());
            }
        }
        if (entries.isEmpty()) {
            entries.add(muted(say(KEY + "designs.none_fit", plateName(plate))));
        }
        return entries;
    }

    /** Its plate, and if it carries forge runes, a forged weapon on the table for them to be matched to. */
    private boolean fitsHere(DesignFile.Entry entry, PlateKind plate) {
        return entry.plate() == plate
                && (bench.forged() || !com.efkrdnz.magical.inscription.ForgeRunes.carries(entry.drawing().design()));
    }

    private List<TableList.Entry> examples() {
        List<TableList.Entry> entries = new ArrayList<>();
        String heading = null;
        for (ExampleShelf.Shelved shelved : ExampleShelf.shown()) {
            String group = group(shelved.entry());
            if (!group.equals(heading)) {
                heading = group;
                entries.add(new TableList.Entry(group, "", InscriptionArt.GOLD, null, 0, null));
            }
            design(entries, shelved.entry());
        }
        if (entries.isEmpty()) {
            entries.add(muted(say(KEY + "designs.no_examples")));
        }
        return entries;
    }

    private List<TableList.Entry> mine() {
        List<TableList.Entry> entries = new ArrayList<>();
        String name = DesignFile.fileName(bench.drawing().name()) + DesignFolder.EXTENSION;
        boolean asking = name.equals(confirming) && Util.getMillis() < confirmUntil;
        entries.add(new TableList.Entry(asking ? say(KEY + "designs.overwrite", name) : say(KEY + "designs.save"),
                name, asking ? InscriptionArt.AMBER : InscriptionArt.NEAR, null, 0, this::save));
        entries.add(new TableList.Entry(say(KEY + "designs.open"), DesignFiles.FOLDER + "/", InscriptionArt.NEAR, null, 0, () -> {
            if (!DesignFiles.open()) {
                tell.accept(say(KEY + "designs.no_folder"), InscriptionArt.RED);
            }
        }));
        if (mine.isEmpty()) {
            entries.add(muted(say(KEY + "designs.mine_empty")));
        }
        for (DesignFolder.Listed listed : mine) {
            if (listed.ok()) {
                design(entries, listed.entry());
            } else {
                entries.add(new TableList.Entry(listed.file(), say(KEY + listed.why()), InscriptionArt.MUTED, null, 0, null));
            }
        }
        return entries;
    }

    /** A first press on a name already in the folder asks; a second within a few seconds writes over it. */
    private void save() {
        DesignFile.Entry entry = DesignFiles.entryFor(bench.drawing(), mine);
        String name = DesignFile.fileName(entry.name()) + DesignFolder.EXTENSION;
        boolean confirmed = name.equals(confirming) && Util.getMillis() < confirmUntil;
        DesignFolder.Save saved = folder.save(entry, confirmed);
        switch (saved.result()) {
            case SAVED -> {
                confirming = null;
                mine = folder.list();
                tell.accept(say(KEY + "designs.saved", saved.file()), InscriptionArt.GOLD);
            }
            case EXISTS -> {
                confirming = name;
                confirmUntil = Util.getMillis() + CONFIRM_MILLIS;
                tell.accept(say(KEY + "designs.overwrite", name), InscriptionArt.AMBER);
            }
            case FAILED -> tell.accept(say(KEY + "designs.failed", saved.file()), InscriptionArt.RED);
        }
    }

    private void design(List<TableList.Entry> entries, DesignFile.Entry entry) {
        entries.add(new TableList.Entry(entry.name(), plateName(entry.plate()), InscriptionArt.NEAR, null, 0, () -> {
            com.efkrdnz.magical.inscription.core.RuneFit fit = bench.receive(entry.drawing());
            String runes = RuneFitWords.say(fit);
            tell.accept(runes.isEmpty() ? say(KEY + "designs.laid", entry.name()) : runes,
                    runes.isEmpty() ? InscriptionArt.NEAR : RuneFitWords.warns(fit) ? InscriptionArt.RED : InscriptionArt.AMBER);
            list.close();
        }));
        if (!entry.about().isEmpty()) {
            entries.add(TableList.Entry.wrapped(entry.about(), InscriptionArt.MUTED));
        }
    }

    private static String group(DesignFile.Entry entry) {
        if (entry.tags().contains(Examples.WILD)) {
            return say(KEY + "designs.wild");
        }
        if (entry.tags().contains(Examples.START_HERE)) {
            return say(KEY + "designs.start_here");
        }
        if (entry.tags().contains(Examples.LOGIC)) {
            return say(KEY + "designs.logic");
        }
        return entry.tags().contains(Examples.FORGE_RUNES) ? say(KEY + "designs.forge_runes") : plateName(entry.plate());
    }

    private static TableList.Entry muted(String text) {
        return new TableList.Entry(text, "", InscriptionArt.MUTED, null, 0, null);
    }

    private static String plateName(PlateKind plate) {
        return say("inscription.magical.plate." + plate.key());
    }

    private static String say(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }
}
