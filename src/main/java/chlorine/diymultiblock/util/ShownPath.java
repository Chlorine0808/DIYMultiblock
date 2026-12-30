package chlorine.diymultiblock.util;

import java.io.File;
import java.nio.file.Path;

import chlorine.diymultiblock.MachineryModule;
import chlorine.diymultiblock.Reference;
import cpw.mods.fml.common.Loader;

/** How chat names a file: from the game folder, so a server never shows its absolute path. */
public final class ShownPath {

    private ShownPath() {}

    /** {@code file} relative to the game folder Forge runs in; see {@link #relative(File, File, File)}. */
    public static String of(File file) {
        return relative(
            Loader.instance()
                .getConfigDir()
                .getParentFile(),
            MachineryModule.getConfigDir(),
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

    /**
     * As {@link #relative(File, File)}, but a file outside the game folder that sits in the mod's config folder
     * ({@code modConfigDir}, null if unknown) is shown as {@code config/diymultiblock/...}, as if the config
     * folder were inside the game folder.
     */
    public static String relative(File gameDir, File modConfigDir, File file) {
        Path target = file.getAbsoluteFile()
            .toPath()
            .normalize();
        if (modConfigDir != null && !target.startsWith(
            gameDir.getAbsoluteFile()
                .toPath()
                .normalize())) {
            Path config = modConfigDir.getAbsoluteFile()
                .toPath()
                .normalize();
            if (target.startsWith(config)) {
                String inside = config.relativize(target)
                    .toString()
                    .replace(File.separatorChar, '/');
                return "config/" + Reference.CONFIG_DIR + (inside.isEmpty() ? "" : "/" + inside);
            }
        }
        return relative(gameDir, file);
    }

    /**
     * Chat text for a failure that is, or was caused by, an {@link java.io.IOException}: its class name and
     * {@code shown}, never its message, which can hold the absolute path. Null for any other failure.
     */
    public static String ioNote(Throwable failure, String shown) {
        for (Throwable t = failure; t != null; t = t.getCause()) {
            // Gson wraps a syntax error around IOExceptions of its own; its text says line and column only.
            if (t instanceof com.google.gson.JsonSyntaxException) return null;
            if (t instanceof java.io.IOException) return t.getClass()
                .getSimpleName() + " ("
                + shown
                + ")";
            if (t.getCause() == t) break;
        }
        return null;
    }
}
