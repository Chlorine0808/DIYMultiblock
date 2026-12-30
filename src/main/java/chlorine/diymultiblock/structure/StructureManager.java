package chlorine.diymultiblock.structure;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.core.ISymbolMapping;
import chlorine.diymultiblock.api.structure.io.StructureJsonReader;
import chlorine.diymultiblock.api.structure.io.StructureJsonWriter;
import chlorine.diymultiblock.api.structure.visitor.StructureValidationVisitor;
import chlorine.diymultiblock.util.LangHelpers;
import chlorine.diymultiblock.util.Logger;

/**
 * Main manager for the custom structure system.
 * Refactored to use IStructureEntry API.
 */
public class StructureManager {

    private static final String STRUCTURES_DIR_NAME = "structures";

    private static StructureManager INSTANCE;

    /** Cached structure definitions (name -> IStructureEntry). */
    private final Map<String, IStructureEntry> structureEntries = new LinkedHashMap<>();

    /** Custom structures that have recipe groups. */
    private final Map<String, IStructureEntry> customStructures = new LinkedHashMap<>();

    private final StructureErrorCollector errorCollector = StructureErrorCollector.getInstance();
    private File configDir;
    private boolean initialized = false;

    /**
     * Optional generator invoked before loading to create missing defaults.
     * MachineryModule sets it to DefaultConfigWriter, which writes the bundled example machines.
     */
    private static Consumer<File> defaultStructureGenerator;

    /** Optional callback fired after reload() (e.g. StructureLib refresh). */
    private static Runnable reloadCallback;

    public static void setDefaultStructureGenerator(Consumer<File> generator) {
        defaultStructureGenerator = generator;
    }

    public static void setReloadCallback(Runnable callback) {
        reloadCallback = callback;
    }

    private StructureManager() {}

    public static StructureManager getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new StructureManager();
        }
        return INSTANCE;
    }

    public boolean isInitialized() {
        return initialized;
    }

    public boolean hasErrors() {
        return errorCollector.hasErrors();
    }

    /**
     * This mod's config root (e.g. {@code config/diymultiblock}).
     */
    public File getConfigDir() {
        return configDir;
    }

    /**
     * The single directory structure JSON is both read from and written to.
     * Anything that writes a structure file must use this, or the result will not be loaded.
     */
    public File getStructuresDir() {
        return new File(configDir, STRUCTURES_DIR_NAME);
    }

    /**
     * @param modConfigDir this mod's config root, already resolved (see
     *                     {@link chlorine.diymultiblock.MachineryModule#getConfigDir()}). Minecraft's
     *                     {@code config/} is <b>not</b> accepted -- structures would then be looked
     *                     for one level too high.
     */
    public void initialize(File modConfigDir) {
        if (initialized) return;

        try {
            this.configDir = modConfigDir;
            if (!configDir.exists()) {
                configDir.mkdirs();
            }

            errorCollector.setConfigDir(configDir);
            errorCollector.clear();

            if (defaultStructureGenerator != null) {
                defaultStructureGenerator.accept(configDir);
            }

            loadCustomStructures();

            if (errorCollector.hasErrors()) {
                errorCollector.writeToFile();
            }

            initialized = true;
            Logger.info(
                "StructureManager initialized, " + structureEntries.size()
                    + " structures, "
                    + customStructures.size()
                    + " custom structures");
        } catch (Exception e) {
            errorCollector.collect(StructureException.loadFailed("initialization", e));
            errorCollector.writeToFile();
        }
    }

    /**
     * Validate and register a structure entry.
     *
     * @param entry           The structure entry to validate and register
     * @param defaultMappings External default mappings for validation
     * @param sideStructures  Names listed in some tierStructures; these need no controller
     * @param source          Source identifier for error reporting (e.g., "ore_miner.json",
     *                        "custom:myStructure")
     * @param isCustom        Whether this is a custom structure (will be added to customStructures map)
     * @param relativeFile    The file the entry came from, relative to the config root, for the editor's error list
     * @return true if validation succeeded and structure was registered, false otherwise
     */
    private boolean validateAndRegister(IStructureEntry entry, Map<Character, ISymbolMapping> defaultMappings,
        Set<String> sideStructures, String source, boolean isCustom, String relativeFile) {
        // Validate structure
        StructureValidationVisitor validator = new StructureValidationVisitor();
        validator.setExternalMappings(defaultMappings);
        validator.setSideStructures(sideStructures);
        entry.accept(validator);

        if (validator.hasErrors()) {
            // Collect all validation errors
            List<String> messages = validator.getErrors();
            for (int i = 0; i < messages.size(); i++) {
                errorCollector.collect(
                    new StructureException(StructureException.ErrorType.VALIDATION_ERROR, source, messages.get(i)).at(
                        relativeFile,
                        entry.getName(),
                        validator.getErrorKeys()
                            .get(i)));
            }

            // Log warning
            String structureType = isCustom ? "Custom structure" : "Structure";
            Logger.warn(
                structureType + " '"
                    + entry.getName()
                    + "' from "
                    + source
                    + " has validation errors and will not be registered");

            return false; // Validation failed
        }

        // Register structure (validation succeeded)
        structureEntries.put(entry.getName(), entry);

        // Registered all the same; the note only says the repeat does not apply where it is used.
        StructureSlices.Problem sideRepeat = StructureSlices
            .sideRepeatNote(entry.getName(), entry.getLayers(), sideStructures);
        if (sideRepeat != null) {
            errorCollector.collect(
                new StructureException(StructureException.ErrorType.VALIDATION_ERROR, source, sideRepeat.message)
                    .at(relativeFile, entry.getName(), sideRepeat.key));
        }

        // Also registered as they are: the greedy order still settles which counts form.
        for (StructureSlices.Problem note : StructureSlices.notes(entry.getLayers())) {
            errorCollector.collect(
                new StructureException(StructureException.ErrorType.VALIDATION_ERROR, source, note.message)
                    .at(relativeFile, entry.getName(), note.key));
        }

        for (Map.Entry<String, String> unknown : SliceNameCheck.unknownInStructure(entry)
            .entrySet()) {
            errorCollector.collect(
                new StructureException(
                    StructureException.ErrorType.VALIDATION_ERROR,
                    source,
                    "slice_count('" + unknown.getKey()
                        + "') names no repeat of structure '"
                        + entry.getName()
                        + "' and reads 0").at(relativeFile, entry.getName(), unknown.getValue()));
        }

        // Also add to customStructures if this is a custom structure
        if (isCustom) {
            customStructures.put(entry.getName(), entry);
        }

        return true; // Successfully registered
    }

    public void reload() {
        structureEntries.clear();
        customStructures.clear();
        errorCollector.clear();

        loadCustomStructures();

        // Before the callback builds every repeat combination: if that is too many to finish, the
        // file already names the structure.
        if (errorCollector.hasErrors()) {
            errorCollector.writeToFile();
        }
        int written = errorCollector.getErrorCount();

        if (reloadCallback != null) {
            reloadCallback.run();
        }

        if (errorCollector.getErrorCount() > written) {
            errorCollector.writeToFile();
        }
    }

    private void saveMigratedFile(File file, StructureJsonReader.FileData fileData) {
        try {
            // Create backup
            File backup = new File(file.getAbsolutePath() + ".bak");
            if (file.exists()) {
                if (backup.exists()) backup.delete();
                file.renameTo(backup);
            }

            // Write updated content
            StructureJsonWriter writer = new StructureJsonWriter(file);
            writer.writeWithDefaults(fileData.structures.values(), fileData.defaultMappings);

            Logger.info("[Migration] Successfully migrated and saved: " + file.getName());
        } catch (Exception e) {
            Logger.error("[Migration] Failed to save migrated file: " + file.getName(), e);
        }
    }

    private void loadCustomStructures() {
        File customDir = getStructuresDir();
        if (!customDir.exists()) {
            customDir.mkdirs();
            return;
        }

        File[] files = customDir.listFiles();
        if (files == null) return;

        // Read every file before validating any entry: a side structure may be named in another file.
        Map<File, StructureJsonReader.FileData> read = new LinkedHashMap<>();
        for (File jsonFile : files) {
            if (!jsonFile.isFile() || !jsonFile.getName()
                .endsWith(".json")) continue;
            try {
                StructureJsonReader reader = new StructureJsonReader(jsonFile);
                StructureJsonReader.FileData fileData = reader.readFile(jsonFile);
                if (fileData == null) continue;

                if (fileData.dirty) {
                    saveMigratedFile(jsonFile, fileData);
                }
                for (RuntimeException failure : fileData.failures) {
                    errorCollector.collect(
                        StructureException.loadFailed("custom:" + jsonFile.getName(), failure)
                            .at(STRUCTURES_DIR_NAME + "/" + jsonFile.getName(), null, null));
                }
                read.put(jsonFile, fileData);
            } catch (Exception e) {
                errorCollector.collect(
                    StructureException.loadFailed("custom:" + jsonFile.getName(), e)
                        .at(STRUCTURES_DIR_NAME + "/" + jsonFile.getName(), null, null));
            }
        }

        Map<String, StructureJsonReader.FileData> byFileName = new LinkedHashMap<>();
        for (Map.Entry<File, StructureJsonReader.FileData> e : read.entrySet()) {
            byFileName.put(
                e.getKey()
                    .getName(),
                e.getValue());
        }
        Map<String, List<String>> shared = sharedNames(byFileName);
        for (Map.Entry<String, List<String>> e : shared.entrySet()) {
            for (String fileName : new LinkedHashSet<>(e.getValue())) {
                errorCollector.collect(
                    new StructureException(
                        StructureException.ErrorType.VALIDATION_ERROR,
                        "custom:" + e.getKey(),
                        LangHelpers.localizeOr(
                            "diymultiblock.structure.error.duplicate_name",
                            "Structure name '%s' is used more than once (%s); none is registered",
                            e.getKey(),
                            e.getValue())).at(STRUCTURES_DIR_NAME + "/" + fileName, e.getKey(), "name"));
            }
        }

        List<IStructureEntry> all = new ArrayList<>();
        for (StructureJsonReader.FileData fileData : read.values()) all.addAll(fileData.structures.values());
        Set<String> sideStructures = StructureValidationVisitor.sideStructureNames(all);

        int successCount = 0;
        int errorCount = 0;
        for (Map.Entry<File, StructureJsonReader.FileData> e : read.entrySet()) {
            for (IStructureEntry entry : e.getValue().structures.values()) {
                if (shared.containsKey(entry.getName())) {
                    errorCount++;
                    continue;
                }
                if (validateAndRegister(
                    entry,
                    e.getValue().defaultMappings,
                    sideStructures,
                    "custom:" + entry.getName(),
                    true,
                    STRUCTURES_DIR_NAME + "/"
                        + e.getKey()
                            .getName())) {
                    successCount++;
                } else {
                    errorCount++;
                }
            }
        }

        // Side structures may come from any file, so their anchors are checked once all have loaded.
        for (Map.Entry<File, StructureJsonReader.FileData> e : read.entrySet()) {
            for (IStructureEntry entry : e.getValue().structures.values()) {
                if (structureEntries.get(entry.getName()) != entry) continue;
                for (StructureSlices.Problem note : SideAnchor.missingAnchors(entry, structureEntries::get)) {
                    errorCollector.collect(
                        new StructureException(
                            StructureException.ErrorType.VALIDATION_ERROR,
                            "custom:" + entry.getName(),
                            note.message).at(
                                STRUCTURES_DIR_NAME + "/"
                                    + e.getKey()
                                        .getName(),
                                entry.getName(),
                                note.key));
                }
            }
        }

        if (successCount > 0 || errorCount > 0) {
            Logger.info(
                "Custom structures: " + successCount + " loaded successfully, " + errorCount + " failed validation");
        }
    }

    /**
     * Names carried by more than one entry, with the file of each entry. The order listFiles gives is not fixed, so
     * no copy of a shared name can be the one meant.
     */
    static Map<String, List<String>> sharedNames(Map<String, StructureJsonReader.FileData> byFileName) {
        Map<String, List<String>> files = new LinkedHashMap<>();
        for (Map.Entry<String, StructureJsonReader.FileData> e : byFileName.entrySet()) {
            e.getValue().nameCounts.forEach((name, count) -> {
                List<String> list = files.computeIfAbsent(name, k -> new ArrayList<>());
                for (int i = 0; i < count; i++) list.add(e.getKey());
            });
        }
        files.values()
            .removeIf(list -> list.size() < 2);
        return files;
    }

    public IStructureEntry getStructureEntry(String name) {
        return structureEntries.get(name);
    }

    public Set<String> getStructureNames() {
        return structureEntries.keySet();
    }

    public IStructureEntry getCustomStructure(String name) {
        return customStructures.get(name);
    }

    public Set<String> getCustomStructureNames() {
        return customStructures.keySet();
    }

    public Collection<IStructureEntry> getCustomStructures() {
        return Collections.unmodifiableCollection(customStructures.values());
    }

    public boolean hasCustomStructure(String name) {
        return customStructures.containsKey(name);
    }

    public StructureErrorCollector getErrorCollector() {
        return errorCollector;
    }
}
