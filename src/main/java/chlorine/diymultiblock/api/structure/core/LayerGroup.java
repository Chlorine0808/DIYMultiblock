package chlorine.diymultiblock.api.structure.core;

/**
 * A set of layers that repeats as one ({@code { "name", "repeat", "layers": [...] }}). The reader
 * flattens the set and hands every member the same instance; problems live in {@code StructureSlices}.
 */
public final class LayerGroup {

    private final String name;
    private final LayerRepeat repeat;
    private boolean nested;

    /** @param repeat the set's repeat, or null when the file leaves it out */
    public LayerGroup(String name, LayerRepeat repeat) {
        this.name = name;
        this.repeat = repeat;
    }

    public String getName() {
        return name;
    }

    public LayerRepeat getRepeat() {
        return repeat;
    }

    /** Whether the file put another set inside this one; its layers were flattened into this set. */
    public boolean isNested() {
        return nested;
    }

    public void markNested() {
        nested = true;
    }
}
