package chlorine.diymultiblock.api.structure.core;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

/**
 * Standard implementation of IStructureLayer.
 */
public class StructureLayer implements IStructureLayer {

    private final String name;
    private final List<String> rows;
    private final LayerRepeat repeat;
    private final LayerGroup group;

    public StructureLayer(String name, List<String> rows) {
        this(name, rows, null);
    }

    /** @param repeat how many times the layer may stand in a row, or null for exactly once */
    public StructureLayer(String name, List<String> rows, LayerRepeat repeat) {
        this(name, rows, repeat, null);
    }

    /** @param group the set the layer stands in, or null outside a set */
    public StructureLayer(String name, List<String> rows, LayerRepeat repeat, LayerGroup group) {
        this.name = name;
        this.rows = new ArrayList<>(rows);
        this.repeat = repeat;
        this.group = group;
    }

    @Override
    public LayerRepeat getRepeat() {
        return repeat;
    }

    @Override
    public LayerGroup getGroup() {
        return group;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public List<String> getRows() {
        return rows;
    }

    @Override
    public String[][] toStructureLibRows() {
        if (rows.isEmpty()) return new String[0][0];

        int height = rows.size();
        // int width = rows.get(0).length(); // unused

        String[][] array = new String[height][];
        for (int i = 0; i < height; i++) {
            array[i] = new String[] { rows.get(i) };
        }
        return array;
    }

    @Override
    public JsonObject serialize() {
        JsonObject json = new JsonObject();
        if (name != null && !name.isEmpty()) {
            json.addProperty("name", name);
        }
        JsonArray rowsArray = new JsonArray();
        for (String row : rows) {
            rowsArray.add(new JsonPrimitive(row));
        }
        json.add("rows", rowsArray);
        if (repeat != null) {
            json.add("repeat", repeat.serialize());
        }
        return json;
    }
}
