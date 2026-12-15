package chlorine.diymultiblock.structure.pattern;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import chlorine.diymultiblock.config.MachineryConfig;
import chlorine.diymultiblock.json.LegacyIds;
import chlorine.diymultiblock.structure.StructureException;
import chlorine.diymultiblock.structure.migration.StructureMigrationRegistry;
import chlorine.diymultiblock.util.ErrorsFile;
import chlorine.diymultiblock.util.Logger;
import chlorine.diymultiblock.util.ShownPath;

/**
 * Loads the structure IO patterns a recipe can name.
 * <p>
 * Patterns live in their own directory rather than inside recipe JSON, for two reasons. An
 * n&times;n&times;n arrangement written inline makes the recipe unreadable, and -- the reason that
 * outlives the release -- <b>a separate file can be migrated</b>. Recipe JSON has no schema
 * versioning, so anything written there is frozen at the tag; {@link StructureMigrationRegistry}
 * only looks at {@code modVersion}, so it works here just as well as on structure JSON.
 * <p>
 * That mechanism only exists if the load path calls it, which is why {@link #readFile} does.
 * <p>
 * A file that cannot be read is dropped on its own and kept in {@link #getErrors}, matching how
 * structures and recipes behave: one typo should not take every machine with it. {@link #loadAll}
 * writes them to {@code errors.txt} beside the pattern files.
 */
public final class StructurePatternLoader {

    private static StructurePatternLoader instance;

    private final Map<String, StructurePattern> patterns = new LinkedHashMap<>();

    private final List<StructureException> errors = new ArrayList<>();

    /** Which file each loaded pattern came from, for errors found after every file is read. */
    private final Map<String, String> sources = new HashMap<>();

    private StructurePatternLoader() {}

    public static StructurePatternLoader getInstance() {
        if (instance == null) {
            instance = new StructurePatternLoader();
        }
        return instance;
    }

    /**
     * Where patterns are read from, under this mod's config root.
     * <p>
     * The leaf is a config value, so a pack can keep patterns beside {@code recipes/} and
     * {@code structures/} under whatever name it prefers. Only the leaf: the root itself is
     * resolved once by {@code MachineryModule.preInit} and everyone else is handed it.
     */
    public static File resolveDir(File configDir) {
        String leaf = MachineryConfig.structureIoDirectory;
        if (leaf == null || leaf.trim()
            .isEmpty()) {
            leaf = "structure_io";
        }
        return new File(configDir, leaf.trim());
    }

    /**
     * The production entry point: load, then report whatever went wrong.
     */
    public void loadAll(File configDir) {
        File dir = resolveDir(configDir);
        loadFrom(dir);

        List<String> lines = new ArrayList<>();
        for (StructureException error : errors) {
            Logger.error("[Structure IO] " + error.getFormattedMessage());
            lines.add(error.getFormattedMessage() + (error.getFileName() != null ? " in " + error.getFileName() : ""));
        }
        ErrorsFile.write(dir, "DIY Multiblock! Structure IO Pattern Errors", lines);
    }

    /**
     * Replaces everything loaded so far with the contents of {@code dir}.
     * <p>
     * Replaces rather than adds, so a pattern whose file was deleted between reloads does not
     * outlive it.
     */
    public void loadFrom(File dir) {
        patterns.clear();
        errors.clear();
        sources.clear();

        if (!dir.exists()) {
            dir.mkdirs();
            return;
        }

        File[] files = dir.listFiles();
        if (files == null) return;

        Map<String, List<String>> filesByName = new LinkedHashMap<>();
        for (File file : files) {
            if (!file.isFile() || !file.getName()
                .endsWith(".json")) continue;
            readFile(file, filesByName);
        }
        // The order listFiles gives is not fixed, so no copy of a shared name can be the one meant.
        for (Map.Entry<String, List<String>> e : filesByName.entrySet()) {
            if (e.getValue()
                .size() < 2) continue;
            patterns.remove(e.getKey());
            for (String fileName : e.getValue()) {
                errors.add(
                    new StructureException(
                        StructureException.ErrorType.VALIDATION_ERROR,
                        fileName,
                        e.getKey(),
                        "Pattern name '" + e.getKey()
                            + "' is used more than once ("
                            + e.getValue()
                            + "); none is loaded"));
            }
        }
        dropBrokenAlternatives();
        int loaded = patterns.size();

        if (loaded > 0) {
            Logger.info("Loaded {} structure IO pattern(s) from {}", loaded, dir.getName());
        }
    }

    /**
     * Drops every {@code alternatives} pattern that names a missing pattern or another
     * {@code alternatives} pattern. Only possible once every file is read.
     *
     * @return how many were dropped
     */
    private int dropBrokenAlternatives() {
        List<String> broken = new ArrayList<>();
        for (StructurePattern pattern : patterns.values()) {
            if (!pattern.hasAlternatives()) continue;
            for (String candidate : pattern.alternatives()
                .keySet()) {
                StructurePattern target = patterns.get(candidate);
                String problem = target == null ? "names the unknown pattern '" + candidate + "'"
                    : target.hasAlternatives()
                        ? "names '" + candidate + "', which is itself 'alternatives'; only one level is allowed"
                        : null;
                if (problem != null) {
                    errors.add(
                        new StructureException(
                            StructureException.ErrorType.VALIDATION_ERROR,
                            sources.getOrDefault(pattern.getName(), "?"),
                            pattern.getName(),
                            "'alternatives' " + problem).withKey("alternatives"));
                    broken.add(pattern.getName());
                    break;
                }
            }
        }
        for (String name : broken) patterns.remove(name);
        return broken.size();
    }

    public StructurePattern get(String name) {
        return patterns.get(name);
    }

    public Set<String> getNames() {
        return Collections.unmodifiableSet(patterns.keySet());
    }

    /** What the last load could not use. Reported by {@link #loadAll}. */
    public List<StructureException> getErrors() {
        return Collections.unmodifiableList(errors);
    }

    public void clear() {
        patterns.clear();
        errors.clear();
        sources.clear();
    }

    /** Reads the file's patterns, noting each name against the file it came from. */
    private void readFile(File file, Map<String, List<String>> filesByName) {
        JsonElement root;
        LegacyIds.tryRewriteFile(file);
        try (Reader reader = new InputStreamReader(Files.newInputStream(file.toPath()), StandardCharsets.UTF_8)) {
            root = new JsonParser().parse(reader);
            LegacyIds.upgrade(root);
        } catch (Exception e) {
            // An I/O message holds the absolute path and /dmb errors prints this one; the log has the whole.
            String io = ShownPath.ioNote(e, ShownPath.forLog(file));
            if (io != null) Logger.error("Could not read " + ShownPath.forLog(file), e);
            errors.add(StructureException.parseError(file.getName(), io != null ? io : e.getMessage(), e));
            return;
        }

        if (StructureMigrationRegistry.migrate(root)) {
            saveMigrated(file, root);
        }

        for (JsonElement element : patternObjects(root, file)) {
            try {
                StructurePattern pattern = StructurePatternParser.parse(element.getAsJsonObject(), file.getName());
                patterns.put(pattern.getName(), pattern);
                filesByName.computeIfAbsent(pattern.getName(), k -> new ArrayList<>())
                    .add(file.getName());
                sources.put(pattern.getName(), file.getName());
            } catch (StructureException e) {
                errors.add(e);
            } catch (Exception e) {
                errors.add(StructureException.parseError(file.getName(), e.getMessage(), e));
            }
        }
    }

    /**
     * Accepts the three shapes a hand-written file arrives in: a {@code patterns} array, a bare
     * array, or a single pattern object.
     */
    private JsonArray patternObjects(JsonElement root, File file) {
        JsonArray result = new JsonArray();

        if (root.isJsonArray()) {
            result = root.getAsJsonArray();
        } else if (root.isJsonObject()) {
            JsonObject obj = root.getAsJsonObject();
            if (obj.has("patterns") && obj.get("patterns")
                .isJsonArray()) {
                result = obj.getAsJsonArray("patterns");
            } else {
                result.add(obj);
            }
        } else {
            errors.add(StructureException.invalidFormat(file.getName(), "expected an object or an array at the root"));
        }
        return result;
    }

    /**
     * Writes a migrated file back, keeping the original as {@code .bak}.
     * <p>
     * The migrated {@code JsonElement} is written straight out rather than re-serialised from the
     * parsed pattern: a migrator's whole job is to fix files the current parser may not accept yet,
     * so routing the result through that parser would defeat it.
     */
    private void saveMigrated(File file, JsonElement root) {
        try {
            File backup = new File(file.getAbsolutePath() + ".bak");
            if (backup.exists()) backup.delete();
            Files.copy(file.toPath(), backup.toPath());

            Gson gson = new GsonBuilder().setPrettyPrinting()
                .create();
            try (Writer writer = new OutputStreamWriter(Files.newOutputStream(file.toPath()), StandardCharsets.UTF_8)) {
                gson.toJson(root, writer);
            }
            Logger.info("[Migration] Migrated structure IO patterns: " + file.getName());
        } catch (IOException e) {
            Logger.error("[Migration] Failed to save migrated pattern file: " + file.getName(), e);
        }
    }
}
