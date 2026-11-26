package com.efkrdnz.magical.client.inscription;

import com.efkrdnz.magical.inscription.core.DesignFile;
import com.efkrdnz.magical.inscription.core.Drawing;
import com.efkrdnz.magical.inscription.examples.ExampleShelf;
import com.efkrdnz.magical.inscription.files.DesignFolder;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;

/**
 * The player's own designs on this machine: {@code inscriptions/} in the game folder, and a design
 * imported by command waiting for the next table to be opened.
 */
public final class DesignFiles {
    public static final String FOLDER = "inscriptions";

    private static Drawing waiting;

    private DesignFiles() {
    }

    public static DesignFolder folder() {
        return new DesignFolder(Minecraft.getInstance().gameDirectory.toPath().resolve(FOLDER));
    }

    /** Opens the folder in the system's file browser, making it first; false when it cannot be made. */
    public static boolean open() {
        DesignFolder folder = folder();
        if (!folder.ensure()) {
            return false;
        }
        Util.getPlatform().openPath(folder.dir());
        return true;
    }

    /** What is said of a drawing when it is saved: what was said of the example or file it is, if it is one. */
    public static DesignFile.Entry entryFor(Drawing drawing, List<DesignFolder.Listed> mine) {
        for (ExampleShelf.Shelved shelved : ExampleShelf.shown()) {
            if (shelved.entry().drawing().equals(drawing)) {
                return new DesignFile.Entry(shelved.key(), drawing, shelved.entry().about(), shelved.entry().tags());
            }
        }
        for (DesignFolder.Listed listed : mine) {
            if (listed.ok() && listed.entry().drawing().equals(drawing)) {
                return new DesignFile.Entry(listed.entry().key(), drawing, listed.entry().about(), listed.entry().tags());
            }
        }
        return new DesignFile.Entry(DesignFile.fileName(drawing.name()), drawing, "", List.of(drawing.design().plate().key()));
    }

    /** A design to lay on the next table opened. */
    public static void await(Drawing drawing) {
        waiting = drawing;
    }

    /** The design waiting for a table, once: taking it clears it. */
    public static Drawing takeWaiting() {
        Drawing out = waiting;
        waiting = null;
        return out;
    }
}
