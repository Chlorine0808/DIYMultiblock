package chlorine.diymultiblock.util;

import java.io.File;
import java.nio.file.Path;

import cpw.mods.fml.common.Loader;

/** How chat names a file: from the game folder, so a server never shows its absolute path. */
public final class ShownPath {

    private ShownPath() {}

    /** {@code file} relative to the game folder Forge runs in. */
    public static String of(File file) {
        return relative(
            Loader.instance()
                .getConfigDir()
                .getParentFile(),
            file);
    }

    /**
     * {@link #of} for a log line, which a server's operator reads next to other people's: the game folder is not
     * shown. Before Forge has set its folders up (a unit test) the file's name alone is shown.
     */
    public static String forLog(File file) {
        try {
            return of(file);
        } catch (RuntimeException | LinkageError e) {
            return file.getName();
        }
    }

    /** The path from {@code gameDir} with / between names; a file outside it by its name alone. */
    public static String relative(File gameDir, File file) {
        Path game = gameDir.getAbsoluteFile()
            .toPath()
            .normalize();
        Path target = file.getAbsoluteFile()
            .toPath()
            .normalize();
        if (!target.startsWith(game)) return target.getFileName()
            .toString();
        return game.relativize(target)
            .toString()
            .replace(File.separatorChar, '/');
    }
}
