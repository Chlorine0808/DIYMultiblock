package chlorine.diymultiblock.util;

import net.minecraft.util.StatCollector;

/** Translation shorthand. */
public final class LangHelpers {

    private LangHelpers() {}

    public static String localize(String key, Object... params) {
        return StatCollector.translateToLocalFormatted(key, params);
    }
}
