package chlorine.diymultiblock.common.command;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** The load errors of every config folder, counted and cut down to what chat shows. */
public final class LoadErrorSummary {

    /** Errors shown in chat; the rest are only in errors.txt. */
    public static final int SHOWN = 5;
    /** Longest chat line for one error, "..." included. */
    public static final int MAX_LINE = 160;

    private final File gameDir;
    private final List<String> errors = new ArrayList<>();
    private final List<String> files = new ArrayList<>();
    private final List<File> errorFiles = new ArrayList<>();

    public LoadErrorSummary(File gameDir) {
        this.gameDir = gameDir;
    }

    /** Adds one folder's errors.txt and what it holds; a folder without errors is left out. */
    public LoadErrorSummary add(File errorsFile, List<String> folderErrors) {
        if (folderErrors.isEmpty()) return this;
        errors.addAll(folderErrors);
        files.add(relativePath(gameDir, errorsFile) + " (" + folderErrors.size() + ")");
        errorFiles.add(errorsFile);
        return this;
    }

    public int total() {
        return errors.size();
    }

    /** The first {@link #SHOWN} errors, one short line each. */
    public List<String> shown() {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < Math.min(SHOWN, errors.size()); i++) out.add(chatLine(errors.get(i)));
        return out;
    }

    public int hidden() {
        return Math.max(0, errors.size() - SHOWN);
    }

    /** Each errors.txt that has errors, relative to the game folder, with its count. */
    public List<String> files() {
        return new ArrayList<>(files);
    }

    /** The errors.txt files behind {@link #files()}, in the same order. */
    public List<File> errorFiles() {
        return new ArrayList<>(errorFiles);
    }

    /**
     * The path from the game folder with / between names. A file outside it keeps only its last three
     * names, so chat never shows where a server keeps its files.
     */
    public static String relativePath(File gameDir, File file) {
        Path game = gameDir.getAbsoluteFile()
            .toPath()
            .normalize();
        Path target = file.getAbsoluteFile()
            .toPath()
            .normalize();
        Path shown = target.startsWith(game) ? game.relativize(target)
            : target.subpath(Math.max(0, target.getNameCount() - 3), target.getNameCount());
        return shown.toString()
            .replace(File.separatorChar, '/');
    }

    private static String chatLine(String error) {
        int newline = error.indexOf('\n');
        String line = (newline < 0 ? error : error.substring(0, newline)).trim();
        return line.length() <= MAX_LINE ? line : line.substring(0, MAX_LINE - 3) + "...";
    }
}
