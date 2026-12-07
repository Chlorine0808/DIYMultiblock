package chlorine.diymultiblock.api.structure.io;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;

/** The object form of requirements reads a plain number as the minimum (run/docs_audit_2026-12-07.md DC10). */
class RequirementsJsonTest {

    private static List<IStructureRequirement> read(String requirements) {
        String json = "{\"name\":\"M\",\"layers\":[{\"rows\":[\"QC\"]}],"
            + "\"mappings\":{\"C\":{\"blocks\":[\"minecraft:stone:0\"]}},\"requirements\":"
            + requirements
            + "}";
        return StructureJsonReader.readEntry(
            new JsonParser().parse(json)
                .getAsJsonObject())
            .getRequirements();
    }

    @Test
    void aNumberIsTheMinimum() {
        List<IStructureRequirement> reqs = read("{\"itemOutput\": 2}");

        assertEquals(1, reqs.size());
        assertEquals(2, ((ItemRequirement) reqs.get(0)).getMinCount());
    }

    @Test
    void anObjectIsReadAsBefore() {
        List<IStructureRequirement> reqs = read("{\"itemOutput\": {\"min\": 3}}");

        assertEquals(3, ((ItemRequirement) reqs.get(0)).getMinCount());
    }
}
