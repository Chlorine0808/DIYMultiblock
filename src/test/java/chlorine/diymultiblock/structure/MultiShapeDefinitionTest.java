package chlorine.diymultiblock.structure;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.isAir;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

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
}
