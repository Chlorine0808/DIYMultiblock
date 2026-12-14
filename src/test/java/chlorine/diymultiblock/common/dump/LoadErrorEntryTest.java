package chlorine.diymultiblock.common.dump;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.file.Paths;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;

import chlorine.diymultiblock.structure.StructureException;

class LoadErrorEntryTest {

    @Test
    void aRecipeEntryCarriesTheIndexAsANumber() {
        JsonObject json = new LoadErrorEntry("recipes/foo.json", "recipe", 2, "duration", "bad").toJson();

        assertEquals(
            "recipes/foo.json",
            json.get("file")
                .getAsString());
        assertEquals(
            "recipe",
            json.get("kind")
                .getAsString());
        assertEquals(
            2,
            json.get("object")
                .getAsInt());
        assertEquals(
            "duration",
            json.get("key")
                .getAsString());
        assertEquals(
            "bad",
            json.get("message")
                .getAsString());
    }

    @Test
    void aStructureEntryCarriesTheNameAsAString() {
        JsonObject json = new LoadErrorEntry("structures/a.json", "structure", "Smelter", null, "bad").toJson();

        assertEquals(
            "Smelter",
            json.get("object")
                .getAsString());
    }

    @Test
    void unknownFieldsAreLeftOut() {
        JsonObject json = new LoadErrorEntry("recipes/foo.json", "recipe", null, null, "bad").toJson();

        assertFalse(json.has("object"));
        assertFalse(json.has("key"));
    }

    @Test
    void pathsAreRelativeToTheBaseWithForwardSlashes() {
        assertEquals(
            "recipes/captured/x.json",
            LoadErrorEntry.relativePath(Paths.get("cfg"), Paths.get("cfg", "recipes", "captured", "x.json")));
    }

    @Test
    void aPatternExceptionTakesItsFolderAndNameFromTheException() {
        StructureException e = new StructureException(
            StructureException.ErrorType.INVALID_FORMAT,
            "ring.json",
            "ring",
            "mapping 'X' is odd").withKey("mappings.X");

        LoadErrorEntry entry = LoadErrorEntry.fromStructureException("pattern", "structure_io", e);

        assertEquals("structure_io/ring.json", entry.file);
        assertEquals("pattern", entry.kind);
        assertEquals("ring", entry.object);
        assertEquals("mappings.X", entry.key);
    }

    @Test
    void anExplicitLocationWinsAndTheObjectPrefixIsStripped() {
        StructureException e = new StructureException(
            StructureException.ErrorType.VALIDATION_ERROR,
            "custom:Smelter",
            "[Smelter] No controller 'Q' found").at("structures/s.json", "Smelter", "layers");

        LoadErrorEntry entry = LoadErrorEntry.fromStructureException("structure", "structures", e);

        assertEquals("structures/s.json", entry.file);
        assertEquals("Smelter", entry.object);
        assertEquals("layers", entry.key);
        assertEquals("No controller 'Q' found", entry.message);
    }

    @Test
    void anExceptionWithoutAFileGivesNoEntry() {
        StructureException e = new StructureException(StructureException.ErrorType.LOAD_FAILED, "boom");

        assertNull(LoadErrorEntry.fromStructureException("structure", "structures", e));
    }
}
