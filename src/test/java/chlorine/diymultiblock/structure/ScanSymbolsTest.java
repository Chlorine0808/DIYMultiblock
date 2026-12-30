package chlorine.diymultiblock.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;

import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.io.StructureJsonReader;
import chlorine.diymultiblock.api.structure.visitor.StructureValidationVisitor;

// The 62nd kind of block in a selection crashed the wand save (WS2, 2026-12-26). The branch meant for
// it wrote "{block id}" into the row, which no reader understands, so it now gets a symbol like the rest.
class ScanSymbolsTest {

    @Test
    void everyKindGetsItsOwnUnreservedSymbol() {
        ScanSymbols symbols = new ScanSymbols();
        Set<Character> seen = new HashSet<>();
        for (int i = 0; i < 3000; i++) {
            Character symbol = symbols.of("mod:block:" + i);
            assertFalse(symbol == 'Q' || symbol == '_' || symbol == ' ', "reserved at " + i);
            assertTrue(seen.add(symbol), "repeated at " + i);
        }
        assertEquals(symbols.of("mod:block:70"), symbols.of("mod:block:70"));
        assertEquals(3000, seen.size());
    }

    // StructureLib marks skips and line ends in a shape with characters from U+A000 up.
    @Test
    void symbolsRunOutBeforeStructureLibsOwnCharacters() {
        ScanSymbols symbols = new ScanSymbols();
        int kinds = 0;
        Character symbol;
        while ((symbol = symbols.of("mod:block:" + kinds)) != null) {
            assertTrue(symbol < 0xA000, "reserved by StructureLib at " + kinds);
            kinds++;
        }
        assertTrue(kinds > 20000, "only " + kinds);
    }

    @Test
    void aSymbolPastTheAsciiOnesReadsBackAndValidates() throws Exception {
        ScanSymbols symbols = new ScanSymbols();
        for (int i = 0; i < 61; i++) symbols.of("mod:block:" + i);
        char extra = symbols.of("minecraft:stone");
        Map<Character, String> mappings = new LinkedHashMap<>();
        mappings.put(extra, "minecraft:stone");
        mappings.put('Q', "diymultiblock:controller");
        JsonArray file = new JsonArray();
        file.add(
            StructureScanner.toEntry("scan", Arrays.asList(Arrays.asList(extra + "Q")), mappings)
                .serialize());

        IStructureEntry read = new StructureJsonReader(null).readStream(
            new ByteArrayInputStream(
                file.toString()
                    .getBytes(StandardCharsets.UTF_8))).structures.get("scan");

        StructureValidationVisitor visitor = new StructureValidationVisitor();
        read.accept(visitor);
        assertEquals(Arrays.asList(), visitor.getErrorKeys());
        assertTrue(
            read.getMappings()
                .containsKey(extra));
    }
}
