package chlorine.diymultiblock.common.dump;

import java.io.File;
import java.net.URI;
import java.net.URL;
import java.security.CodeSource;
import java.util.ArrayList;
import java.util.List;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.ModContainer;

/** Finds the mod a class came from, for registries that do not record who added an entry. */
public final class ModOwner {

    /** One loaded mod: its id, the file it loaded from and its main class's package. */
    public static final class Candidate {

        final String modId;
        final String source;
        final String packagePrefix;

        public Candidate(String modId, String source, String packagePrefix) {
            this.modId = modId;
            this.source = source;
            this.packagePrefix = packagePrefix;
        }
    }

    private static List<Candidate> candidates;

    private ModOwner() {}

    /** The mod id, or null when no loaded mod owns the class. */
    public static String ofClass(Class<?> type) {
        return pick(type.getName(), sourceOf(type), candidates());
    }

    /** Vanilla first, then the mod whose file holds the class, then the mod whose package holds it. */
    static String pick(String className, String classSource, List<Candidate> mods) {
        if (className.startsWith("net.minecraft.")) return "minecraft";
        Candidate first = null;
        List<Candidate> sameFile = new ArrayList<>();
        for (Candidate mod : mods) {
            if (classSource != null && classSource.equals(mod.source)) sameFile.add(mod);
        }
        if (!sameFile.isEmpty()) first = sameFile.get(0);
        Candidate byPackage = longestPackage(className, sameFile.isEmpty() ? mods : sameFile);
        if (byPackage != null) return byPackage.modId;
        return first == null ? null : first.modId;
    }

    private static Candidate longestPackage(String className, List<Candidate> mods) {
        Candidate best = null;
        for (Candidate mod : mods) {
            if (mod.packagePrefix == null || mod.packagePrefix.isEmpty()) continue;
            if (!className.startsWith(mod.packagePrefix + ".")) continue;
            if (best == null || mod.packagePrefix.length() > best.packagePrefix.length()) best = mod;
        }
        return best;
    }

    /** "jar:file:/a.jar!/x/Y.class" to "file:/a.jar"; other URLs unchanged. */
    static String stripJarUrl(String url) {
        if (!url.startsWith("jar:")) return url;
        int bang = url.indexOf("!/");
        return url.substring(4, bang < 0 ? url.length() : bang);
    }

    private static String sourceOf(Class<?> type) {
        try {
            CodeSource code = type.getProtectionDomain()
                .getCodeSource();
            URL location = code == null ? null : code.getLocation();
            if (location == null) return null;
            return canonical(new File(new URI(stripJarUrl(location.toString()))));
        } catch (Exception e) {
            return null;
        }
    }

    private static synchronized List<Candidate> candidates() {
        if (candidates != null) return candidates;
        List<Candidate> list = new ArrayList<>();
        for (ModContainer mc : Loader.instance()
            .getActiveModList()) {
            File source = mc.getSource();
            Object mod = mc.getMod();
            Package pkg = mod == null ? null
                : mod.getClass()
                    .getPackage();
            list.add(
                new Candidate(
                    mc.getModId(),
                    source == null ? null : canonical(source),
                    pkg == null ? null : pkg.getName()));
        }
        candidates = list;
        return list;
    }

    private static String canonical(File file) {
        try {
            return file.getCanonicalPath();
        } catch (Exception e) {
            return file.getAbsolutePath();
        }
    }
}
