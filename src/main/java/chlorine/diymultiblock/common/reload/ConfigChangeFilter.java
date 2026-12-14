package chlorine.diymultiblock.common.reload;

import java.util.List;
import java.util.Locale;

import chlorine.diymultiblock.common.dump.RegistryDump;

/** Decides which changes under the config folder are worth a reload, and how to name them in chat. */
public final class ConfigChangeFilter {

    private static final int NAMES_SHOWN = 3;

    private ConfigChangeFilter() {}

    /** True for a JSON file outside dump/, given its path below the config root with forward slashes. */
    public static boolean isReloadable(String relativePath) {
        return relativePath.toLowerCase(Locale.ROOT)
            .endsWith(".json") && !isIgnoredFolder(relativePath);
    }

    /** True for dump/ and everything in it; the game writes there itself, so reacting would loop. */
    public static boolean isIgnoredFolder(String relativePath) {
        return relativePath.equals(RegistryDump.DIR_NAME) || relativePath.startsWith(RegistryDump.DIR_NAME + "/");
    }

    /** The first few names, then how many more there were. */
    public static String summary(List<String> names) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < names.size() && i < NAMES_SHOWN; i++) {
            if (i > 0) out.append(", ");
            out.append(names.get(i));
        }
        if (names.size() > NAMES_SHOWN) out.append(" +")
            .append(names.size() - NAMES_SHOWN)
            .append(" more");
        return out.toString();
    }
}
