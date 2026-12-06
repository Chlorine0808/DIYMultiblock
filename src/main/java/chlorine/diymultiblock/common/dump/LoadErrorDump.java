package chlorine.diymultiblock.common.dump;

import java.io.File;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import com.google.gson.JsonObject;

import chlorine.diymultiblock.common.recipe.RecipeLoader;
import chlorine.diymultiblock.structure.StructureErrorCollector;
import chlorine.diymultiblock.structure.StructureException;
import chlorine.diymultiblock.structure.pattern.StructurePatternLoader;
import chlorine.diymultiblock.util.Logger;

/** Writes dump/load_errors.json after each load so the editor can mark the files and fields that failed. */
public final class LoadErrorDump {

    public static final String FILE_NAME = "load_errors.json";

    private LoadErrorDump() {}

    /** Writes what the loaders hold now; an empty list when there are no errors. Failures are only logged. */
    public static void writeCurrent() {
        try {
            List<LoadErrorEntry> entries = collect(
                StructureErrorCollector.getInstance()
                    .getErrors(),
                StructurePatternLoader.getInstance()
                    .getErrors(),
                StructurePatternLoader.resolveDir(new File(""))
                    .getName(),
                RecipeLoader.getInstance()
                    .getErrorEntries());
            DumpWriter.write(RegistryDump.dumpDir(), FILE_NAME, toJson(DumpFormat.timestamp(new Date()), entries));
        } catch (Throwable t) {
            Logger.warn("Could not write {}: {}", FILE_NAME, t.toString());
        }
    }

    /** Structure, then pattern, then recipe errors; those that name no file are left out. */
    static List<LoadErrorEntry> collect(List<StructureException> structureErrors,
        List<StructureException> patternErrors, String patternFolder, List<LoadErrorEntry> recipeErrors) {
        List<LoadErrorEntry> entries = new ArrayList<>();
        for (StructureException e : structureErrors) {
            add(entries, LoadErrorEntry.fromStructureException(LoadErrorEntry.KIND_STRUCTURE, "structures", e));
        }
        for (StructureException e : patternErrors) {
            add(entries, LoadErrorEntry.fromStructureException(LoadErrorEntry.KIND_PATTERN, patternFolder, e));
        }
        entries.addAll(recipeErrors);
        return entries;
    }

    static JsonObject toJson(String generated, List<LoadErrorEntry> entries) {
        List<JsonObject> rows = new ArrayList<>();
        for (LoadErrorEntry entry : entries) rows.add(entry.toJson());
        return DumpFormat.file(generated, rows);
    }

    private static void add(List<LoadErrorEntry> entries, LoadErrorEntry entry) {
        if (entry != null) entries.add(entry);
    }
}
