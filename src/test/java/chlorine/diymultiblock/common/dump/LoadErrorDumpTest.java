package chlorine.diymultiblock.common.dump;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;

import chlorine.diymultiblock.structure.StructureException;

class LoadErrorDumpTest {

    @Test
    void noErrorsStillWriteAnEmptyList() {
        JsonObject file = LoadErrorDump.toJson("2026-12-06T10:00:00", Collections.<LoadErrorEntry>emptyList());

        assertEquals(
            0,
            file.getAsJsonArray("entries")
                .size());
        assertEquals(
            "2026-12-06T10:00:00",
            file.get("generated")
                .getAsString());
    }

    @Test
    void structureThenPatternThenRecipeEntriesAreKeptInOrderAndUnlocatedOnesDropped() {
        StructureException structure = new StructureException(
            StructureException.ErrorType.VALIDATION_ERROR,
            "custom:S",
            "[S] No layers defined").at("structures/s.json", "S", "layers");
        StructureException unlocated = new StructureException(StructureException.ErrorType.LOAD_FAILED, "boom");
        StructureException pattern = new StructureException(
            StructureException.ErrorType.INVALID_FORMAT,
            "p.json",
            "p",
            "bad");
        LoadErrorEntry recipe = new LoadErrorEntry("recipes/r.json", "recipe", 0, null, "bad");

        List<LoadErrorEntry> entries = LoadErrorDump.collect(
            Arrays.asList(structure, unlocated),
            Collections.singletonList(pattern),
            "structure_io",
            Collections.singletonList(recipe));

        assertEquals(
            Arrays.asList("structures/s.json", "structure_io/p.json", "recipes/r.json"),
            Arrays.asList(entries.get(0).file, entries.get(1).file, entries.get(2).file));
        assertEquals(3, entries.size());
    }
}
