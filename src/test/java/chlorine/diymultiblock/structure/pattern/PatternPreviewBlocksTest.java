package chlorine.diymultiblock.structure.pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;

/** The blocks NEI draws for a structure IO pattern's small 3D picture (N11). */
class PatternPreviewBlocksTest {

    private static StructurePattern parse(String json) {
        return StructurePatternParser.parse(
            new JsonParser().parse(json.replace('\'', '"'))
                .getAsJsonObject(),
            "test.json");
    }

    @Test
    void everyMappedCellIsDrawnWithItsBlock() {
        StructurePattern pattern = parse(
            "{ 'name': 'p', 'mappings': { 'X': 'minecraft:obsidian', 'Y': 'minecraft:glowstone' },"
                + " 'layers': [ ['XX'], ['Y '] ] }");
        List<StructurePattern.PreviewBlock> blocks = pattern.previewBlocks();
        assertEquals(3, blocks.size());
        long glowstone = blocks.stream()
            .filter(b -> b.blockId.equals("minecraft:glowstone"))
            .count();
        assertEquals(1, glowstone);
    }

    @Test
    void theLayersStackAtDifferentHeights() {
        StructurePattern pattern = parse(
            "{ 'name': 'p', 'mappings': { 'X': 'minecraft:obsidian', 'Y': 'minecraft:glowstone' },"
                + " 'layers': [ ['X'], ['Y'] ] }");
        List<StructurePattern.PreviewBlock> blocks = pattern.previewBlocks();
        assertNotEquals(blocks.get(0).y, blocks.get(1).y);
    }

    @Test
    void airIsNotDrawn() {
        StructurePattern pattern = parse(
            "{ 'name': 'p', 'mappings': { 'X': 'minecraft:obsidian', 'O': 'minecraft:air' }, 'layers': [ ['XO'] ] }");
        assertEquals(
            1,
            pattern.previewBlocks()
                .size());
    }

    @Test
    void aPatternOfOnlyAirCountsTheCellsItClears() {
        StructurePattern pattern = parse("{ 'name': 'p', 'layers': [ ['__', '_ '], ['__'] ] }");
        assertEquals(
            0,
            pattern.previewBlocks()
                .size());
        assertEquals(5, pattern.clearedCells());
    }

    @Test
    void aDrawnBlockIsNotCountedAsCleared() {
        StructurePattern pattern = parse(
            "{ 'name': 'p', 'mappings': { 'X': 'minecraft:obsidian' }, 'layers': [ ['X_'] ] }");
        assertEquals(1, pattern.clearedCells());
    }
}
