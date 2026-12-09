package chlorine.diymultiblock.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;

import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.core.IStructureLayer;
import chlorine.diymultiblock.api.structure.io.StructureJsonReader;
import chlorine.diymultiblock.api.structure.visitor.StructureValidationVisitor;

// A scan writes its layers without names: a name is the author's, given when a repeat or a slice
// needs one. The unnamed layers read back and validate as before.
class StructureScannerEntryTest {

    private static IStructureEntry scanned() {
        List<List<String>> layers = Arrays.asList(Arrays.asList("AA", "AA"), Arrays.asList("AQ", "A "));
        Map<Character, String> mappings = new LinkedHashMap<>();
        mappings.put('A', "minecraft:stone");
        mappings.put('Q', "diymultiblock:controller");
        return StructureScanner.toEntry("scan", layers, mappings);
    }

    @Test
    void scannedLayersAreWrittenWithoutNames() {
        JsonArray layers = scanned().serialize()
            .getAsJsonArray("layers");

        assertEquals(2, layers.size());
        for (JsonElement layer : layers) {
            assertFalse(
                layer.getAsJsonObject()
                    .has("name"));
        }
    }

    @Test
    void unnamedScannedLayersReadBackAndValidate() throws Exception {
        JsonArray file = new JsonArray();
        file.add(scanned().serialize());
        IStructureEntry read = new StructureJsonReader(null).readStream(
            new ByteArrayInputStream(
                file.toString()
                    .getBytes(StandardCharsets.UTF_8))).structures.get("scan");

        for (IStructureLayer layer : read.getLayers()) {
            assertNull(layer.getName());
        }
        assertEquals(
            Arrays.asList("AQ", "A "),
            read.getLayers()
                .get(1)
                .getRows());
        StructureValidationVisitor visitor = new StructureValidationVisitor();
        read.accept(visitor);
        assertEquals(Arrays.asList(), visitor.getErrorKeys());
    }
}
