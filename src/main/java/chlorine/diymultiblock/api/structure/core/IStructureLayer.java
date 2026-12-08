package chlorine.diymultiblock.api.structure.core;

import java.util.List;

import chlorine.diymultiblock.api.structure.io.IStructureSerializable;

/**
 * Represents a single layer of a structure.
 */
public interface IStructureLayer extends IStructureSerializable {

    /**
     * Get the name of this layer (optional).
     */
    String getName();

    /**
     * Get the rows of symbols that define this layer.
     */
    List<String> getRows();

    /**
     * How many times this layer may stand in a row, or null when it stands exactly once.
     */
    default LayerRepeat getRepeat() {
        return null;
    }

    /**
     * The set this layer stands in, shared by every member, or null outside a set.
     */
    default LayerGroup getGroup() {
        return null;
    }

    /**
     * Converts this layer into the format expected by StructureLib (XY plane).
     * If the internal representation is XZ (horizontal), this should perform
     * transposition.
     * 
     * @return A 2D array of strings representing the layer in XY format.
     */
    String[][] toStructureLibRows();
}
