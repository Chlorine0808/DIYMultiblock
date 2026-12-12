package chlorine.diymultiblock.api.structure.io;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.structure.core.IStructureEntry;

/**
 * A structure without a recipeGroup runs the "default" group, as the controller does; NEI must
 * agree, or a recipe without a group points at whichever structure names "default" outright (DC9-6).
 */
class StructureRecipeGroupTest {

    private static IStructureEntry read(String json) {
        return StructureJsonReader.readFile(new JsonParser().parse(json)).structures.get("M");
    }

    @Test
    void noRecipeGroupRunsTheDefaultGroup() {
        IStructureEntry entry = read("[{\"name\":\"M\",\"layers\":[{\"rows\":[\"Q\"]}]}]");
        assertTrue(entry.runsRecipeGroup("default"));
        assertFalse(entry.runsRecipeGroup("other"));
    }

    @Test
    void anEmptyRecipeGroupRunsTheDefaultGroup() {
        assertTrue(
            read("[{\"name\":\"M\",\"recipeGroup\":[],\"layers\":[{\"rows\":[\"Q\"]}]}]").runsRecipeGroup("default"));
    }

    @Test
    void aNamedRecipeGroupRunsOnlyThatGroup() {
        IStructureEntry entry = read("[{\"name\":\"M\",\"recipeGroup\":[\"a\"],\"layers\":[{\"rows\":[\"Q\"]}]}]");
        assertTrue(entry.runsRecipeGroup("a"));
        assertFalse(entry.runsRecipeGroup("default"));
    }
}
