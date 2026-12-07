package chlorine.diymultiblock.structure;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.isAir;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import chlorine.diymultiblock.api.structure.core.LayerRepeat;
import chlorine.diymultiblock.api.structure.core.StructureLayer;

// The repeat design registers one StructureLib piece per count in a single definition; each
// piece must keep its own element list or a check of one count would walk another's cells.
class MultiShapeDefinitionTest {

    @Test
    void eachPieceKeepsItsOwnCells() {
        IStructureDefinition<Object> def = StructureDefinition.builder()
            .addShape("m", transpose(new String[][] { { "_" } }))
            .addShape("m#3", transpose(new String[][] { { "_" }, { "_" }, { "_" } }))
            .addElement('_', isAir())
            .build();

        int one = def.getStructureFor("m").length;
        int three = def.getStructureFor("m#3").length;

        assertTrue(three > one, "m#3 walks more elements than m: " + three + " vs " + one);
    }

    // A repeat with min 0 registers the shape without the repeating layer as a piece of its own.
    @Test
    void aPieceWithoutTheRepeatingLayerBuilds() {
        String[][] zero = StructureSlices.expand(
            Arrays.asList(
                new StructureLayer("q", Arrays.asList("_"), null),
                new StructureLayer(
                    "body",
                    Arrays.asList("_"),
                    new LayerRepeat(0, 2))),
            0);
        IStructureDefinition<Object> def = StructureDefinition.builder()
            .addShape("m#0", transpose(zero))
            .addShape("m#2", transpose(new String[][] { { "_" }, { "_" }, { "_" } }))
            .addElement('_', isAir())
            .build();

        assertTrue(def.getStructureFor("m#0").length < def.getStructureFor("m#2").length);
    }
}
