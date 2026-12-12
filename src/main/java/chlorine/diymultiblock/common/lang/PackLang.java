package chlorine.diymultiblock.common.lang;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import net.minecraft.util.StatCollector;
import net.minecraft.util.StringTranslate;

import chlorine.diymultiblock.util.Logger;
import chlorine.diymultiblock.util.ShownPath;

/**
 * The pack author's lang files, {@code config/diymultiblock/lang/<language>.lang}, laid over
 * the loaded translations: the current language's file wins, en_US only fills gaps.
 */
public final class PackLang {

    public static final String DIR = "lang";
    private static final String FALLBACK = "en_US";

    private PackLang() {}

    /** {@code key=value} lines; blank lines and lines starting with # are skipped. */
    public static Map<String, String> parse(List<String> lines) {
        Map<String, String> entries = new LinkedHashMap<>();
        for (String line : lines) {
            if (line.isEmpty() || line.charAt(0) == '#') continue;
            int split = line.indexOf('=');
            if (split <= 0) continue;
            entries.put(line.substring(0, split), line.substring(split + 1));
        }
        return entries;
    }

    /**
     * What to inject for {@code language}.
     *
     * @param files      entries by file language, matched to {@code language} ignoring case
     * @param translated whether a key already has a translation, before this overlay
     */
    public static Map<String, String> overlay(Map<String, Map<String, String>> files, String language,
        Predicate<String> translated) {
        Map<String, String> current = find(files, language);
        Map<String, String> out = new HashMap<>();
        if (!language.equalsIgnoreCase(FALLBACK)) {
            for (Map.Entry<String, String> e : find(files, FALLBACK).entrySet()) {
                if (!translated.test(e.getKey())) out.put(e.getKey(), e.getValue());
            }
        }
        out.putAll(current);
        return out;
    }

    private static Map<String, String> find(Map<String, Map<String, String>> files, String language) {
        for (Map.Entry<String, Map<String, String>> e : files.entrySet()) {
            if (e.getKey()
                .equalsIgnoreCase(language)) return e.getValue();
        }
        return Collections.emptyMap();
    }

    // ---------------------------------------------------------------- game side

    /** Reads every {@code *.lang} in {@code <configDir>/lang}, by file language. */
    static Map<String, Map<String, String>> read(File configDir) {
        Map<String, Map<String, String>> files = new HashMap<>();
        File[] found = new File(configDir, DIR).listFiles((d, name) -> name.endsWith(".lang"));
        if (found == null) return files;
        for (File file : found) {
            String name = file.getName();
            try {
                files.put(
                    name.substring(0, name.length() - ".lang".length()),
                    parse(Files.readAllLines(file.toPath(), StandardCharsets.UTF_8)));
            } catch (IOException e) {
                Logger.error("Could not read the lang file {}: {}", ShownPath.forLog(file), e.getMessage());
            }
        }
        return files;
    }

    /**
     * Lays the pack's lang over this side's translations for {@code language}.
     * Run it after the game has loaded its own, which it replaces on every resource reload.
     */
    public static void apply(File configDir, String language) {
        if (configDir == null) return;
        Map<String, String> entries = overlay(read(configDir), language, StatCollector::canTranslate);
        if (entries.isEmpty()) return;
        StringBuilder lines = new StringBuilder();
        for (Map.Entry<String, String> e : entries.entrySet()) {
            lines.append(e.getKey())
                .append('=')
                .append(e.getValue())
                .append('\n');
        }
        // inject() reads the same format as the game's own lang files, %d to %s included.
        StringTranslate.inject(
            new ByteArrayInputStream(
                lines.toString()
                    .getBytes(StandardCharsets.UTF_8)));
        Logger.info("Laid {} pack lang entries over {}", entries.size(), language);
    }
}
