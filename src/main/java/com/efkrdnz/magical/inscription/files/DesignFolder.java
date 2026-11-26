package com.efkrdnz.magical.inscription.files;

import com.efkrdnz.magical.inscription.core.DesignFile;
import com.efkrdnz.magical.inscription.core.DesignText;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The player's own designs: {@code *.json} straight inside one folder, nothing under it and nothing a
 * link leads out to, and a written file never longer than the share text may be read back. Plain files, so a person can copy one to a friend, and nothing here knows a game.
 */
public final class DesignFolder {
    public static final String EXTENSION = ".json";
    public static final long MAX_BYTES = 64 * 1024;
    public static final int MAX_FILES = 256;

    /** One file as it was found: a design, or the lang word for why it is not one. */
    public record Listed(String file, DesignFile.Entry entry, String why) {
        public boolean ok() {
            return entry != null;
        }
    }

    public enum Saved { SAVED, EXISTS, FAILED }

    public record Save(Saved result, String file) {
    }

    private final Path dir;

    public DesignFolder(Path dir) {
        this.dir = dir.toAbsolutePath().normalize();
    }

    public Path dir() {
        return dir;
    }

    /** Makes the folder if it is not there yet; false when it cannot be. */
    public boolean ensure() {
        try {
            Files.createDirectories(dir);
            return Files.isDirectory(dir);
        } catch (IOException | SecurityException e) {
            return false;
        }
    }

    /** Every design file, by name, at most {@link #MAX_FILES} of them; nothing when there is no folder. */
    public List<Listed> list() {
        List<Listed> out = new ArrayList<>();
        for (String name : names()) {
            out.add(read(name));
        }
        return out;
    }

    /** The names alone, which is all a suggestion needs: nothing is opened. */
    public List<String> names() {
        List<String> names = new ArrayList<>();
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "*" + EXTENSION)) {
            for (Path path : stream) {
                String name = path.getFileName().toString();
                if (name.endsWith(EXTENSION) && Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
                    names.add(name);
                }
            }
        } catch (IOException | SecurityException e) {
            return List.of();
        }
        names.sort(String.CASE_INSENSITIVE_ORDER);
        return List.copyOf(names.subList(0, Math.min(names.size(), MAX_FILES)));
    }

    /** One file of the folder by its name, never a path: anything with a separator in it is not one. */
    public Listed read(String file) {
        Path path = inside(file);
        if (path == null || !Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
            return new Listed(file, null, "folder.missing");
        }
        try {
            if (Files.size(path) > MAX_BYTES) {
                return new Listed(file, null, "folder.too_big");
            }
            String text = Files.readString(path, StandardCharsets.UTF_8);
            DesignFile.Read read = DesignFile.read(stem(file), text);
            return read.ok() ? new Listed(file, read.entry(), null)
                    : new Listed(file, null, "paste." + read.problem().name().toLowerCase(Locale.ROOT));
        } catch (IOException | RuntimeException e) {
            return new Listed(file, null, "folder.unreadable");
        }
    }

    /** Whether a design of this name would write over a file that is there. */
    public boolean exists(String name) {
        Path path = inside(DesignFile.fileName(name) + EXTENSION);
        return path != null && Files.exists(path, LinkOption.NOFOLLOW_LINKS);
    }

    /**
     * Writes the design under its name, through a file beside it and a move, so a crash never leaves
     * half of one. A file already there is left alone unless {@code overwrite}.
     */
    public Save save(DesignFile.Entry entry, boolean overwrite) {
        String file = DesignFile.fileName(entry.name()) + EXTENSION;
        Path path = inside(file);
        if (path == null || !ensure()) {
            return new Save(Saved.FAILED, file);
        }
        if (Files.exists(path, LinkOption.NOFOLLOW_LINKS) && (!overwrite || !Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS))) {
            return new Save(Saved.EXISTS, file);
        }
        String text = DesignFile.write(entry);
        if (text.length() > DesignText.MAX_CHARS) {
            return new Save(Saved.FAILED, file);
        }
        Path temp = null;
        try {
            temp = Files.createTempFile(dir, ".saving-", ".tmp");
            Files.writeString(temp, text, StandardCharsets.UTF_8);
            try {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            }
            return new Save(Saved.SAVED, file);
        } catch (IOException | RuntimeException e) {
            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException ignored) {
                    // the temporary file is left; it is not a design and is never listed
                }
            }
            return new Save(Saved.FAILED, file);
        }
    }

    private Path inside(String file) {
        if (file == null || file.isEmpty() || !file.endsWith(EXTENSION) || file.contains("/") || file.contains("\\")
                || file.contains("..") || file.indexOf(':') >= 0 || file.indexOf('\0') >= 0) {
            return null;
        }
        try {
            Path path = dir.resolve(file).normalize();
            return path.getParent() != null && path.getParent().equals(dir) ? path : null;
        } catch (InvalidPathException e) {
            return null;
        }
    }

    private static String stem(String file) {
        return file.endsWith(EXTENSION) ? file.substring(0, file.length() - EXTENSION.length()) : file;
    }
}
