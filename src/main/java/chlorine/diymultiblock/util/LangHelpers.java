package chlorine.diymultiblock.util;

import net.minecraft.util.StatCollector;

/** Translation shorthand. */
public final class LangHelpers {

    private LangHelpers() {}

    public static String localize(String key, Object... params) {
        return StatCollector.translateToLocalFormatted(key, params);
    }

    /** {@code key} translated when a lang file has it, else {@code english} (a format string) filled in. */
    public static String localizeOr(String key, String english, Object... params) {
        return StatCollector.canTranslate(key) ? StatCollector.translateToLocalFormatted(key, params)
            : String.format(english, params);
    }
}
