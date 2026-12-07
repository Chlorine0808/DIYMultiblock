package chlorine.diymultiblock.structure;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.IntPredicate;

import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.core.IStructureLayer;
import chlorine.diymultiblock.api.structure.core.LayerRepeat;
import chlorine.diymultiblock.api.structure.core.StructureSymbols;

/**
 * Expands a repeatable layer ({@code layers[].repeat}) into one authored shape per count.
 * <p>
 * The registry adds each count as its own StructureLib piece and the structure check tries them
 * from the largest count down, so the longest built column wins.
 */
public final class StructureSlices {

    /** A load error: the JSON key it belongs to and what is wrong. */
    public static final class Problem {

        public final String key;
        public final String message;

        Problem(String key, String message) {
            this.key = key;
            this.message = message;
        }
    }

    private StructureSlices() {}

    /** The piece that holds the shape with the layer repeated {@code count} times. */
    public static String pieceName(String structure, int count) {
        return structure + "#" + count;
    }

    /** The index of the repeatable layer, or -1 when there is none or the layers are refused. */
    public static int repeatIndex(List<? extends IStructureLayer> layers) {
        if (!problems(layers).isEmpty()) return -1;
        for (int i = 0; i < layers.size(); i++) {
            if (layers.get(i)
                .getRepeat() != null) return i;
        }
        return -1;
    }

    /** The repeat of the repeatable layer, or null when there is none or the layers are refused. */
    public static LayerRepeat repeatOf(List<? extends IStructureLayer> layers) {
        int i = repeatIndex(layers);
        return i < 0 ? null
            : layers.get(i)
                .getRepeat();
    }

    /** One line naming the repeatable layer and its range, or null when there is none. */
    public static String describe(List<? extends IStructureLayer> layers) {
        int i = repeatIndex(layers);
        if (i < 0) return null;
        IStructureLayer layer = layers.get(i);
        String name = layer.getName() != null && !layer.getName()
            .isEmpty() ? layer.getName() : "layer " + i;
        return "Repeats: " + name
            + " x"
            + layer.getRepeat()
                .getMin()
            + "-"
            + layer.getRepeat()
                .getMax();
    }

    /** {@code lines} plus the {@link #describe} line of the loaded structure, when it repeats. */
    public static String[] withRepeatLine(String[] lines, String structure) {
        IStructureEntry entry = StructureManager.getInstance()
            .getCustomStructure(structure);
        String line = entry != null ? describe(entry.getLayers()) : null;
        if (line == null) return lines;
        String[] out = java.util.Arrays.copyOf(lines, lines.length + 1);
        out[lines.length] = line;
        return out;
    }

    /** Counts to check, largest first. */
    public static int[] countsToTry(LayerRepeat repeat) {
        int[] counts = new int[repeat.getMax() - repeat.getMin() + 1];
        for (int i = 0; i < counts.length; i++) counts[i] = repeat.getMax() - i;
        return counts;
    }

    /**
     * Tries the counts largest first and returns the first that {@code check} accepts, or -1 when
     * none does (0 is a count: the layer left out). Smaller counts are not tried once one matches.
     */
    public static int firstMatch(LayerRepeat repeat, IntPredicate check) {
        for (int count : countsToTry(repeat)) {
            if (check.test(count)) return count;
        }
        return -1;
    }

    /**
     * The authored {@code [layer][row]} shape with the repeatable layer standing {@code count}
     * times. Without a repeatable layer this is the layers as written, whatever the count.
     */
    public static String[][] expand(List<? extends IStructureLayer> layers, int count) {
        int at = repeatIndex(layers);
        List<String[]> out = new ArrayList<>();
        for (int i = 0; i < layers.size(); i++) {
            String[] rows = layers.get(i)
                .getRows()
                .toArray(new String[0]);
            int times = i == at ? count : 1;
            for (int t = 0; t < times; t++) out.add(rows.clone());
        }
        return out.toArray(new String[0][]);
    }

    /**
     * A note for a structure that some tierStructures lists and that repeats: a side structure is matched in its
     * {@code min} form, so the repeat does not widen it. Null when there is nothing to say.
     */
    public static Problem sideRepeatNote(String name, List<? extends IStructureLayer> layers,
        Set<String> sideStructures) {
        if (!sideStructures.contains(name)) return null;
        int i = repeatIndex(layers);
        if (i < 0) return null;
        return new Problem(
            "layers[" + i + "].repeat",
            "Layer " + i
                + " repeats, but this structure is a tierStructures side structure, which is matched only in its min form ("
                + layers.get(i)
                    .getRepeat()
                    .getMin()
                + " times)");
    }

    /** What makes the repeats unusable; empty when they load. */
    public static List<Problem> problems(List<? extends IStructureLayer> layers) {
        List<Problem> problems = new ArrayList<>();
        int seen = -1;
        for (int i = 0; i < layers.size(); i++) {
            IStructureLayer layer = layers.get(i);
            LayerRepeat r = layer.getRepeat();
            if (r == null) continue;
            String key = "layers[" + i + "].repeat";
            if (seen >= 0) {
                problems.add(
                    new Problem(key, "Layer " + i + " repeats, but layer " + seen + " already does; only one may"));
                continue;
            }
            seen = i;
            if (r.getMin() < 0) {
                problems.add(new Problem(key, "Layer " + i + " repeat min must be at least 0, not " + r.getMin()));
            } else if (r.getMax() < r.getMin()) {
                problems
                    .add(new Problem(key, "Layer " + i + " repeat max " + r.getMax() + " is below min " + r.getMin()));
            } else if (r.getMax() < 1) {
                problems.add(new Problem(key, "Layer " + i + " repeat max must be at least 1, not " + r.getMax()));
            } else if (r.getMax() > LayerRepeat.MAX_LIMIT) {
                problems.add(
                    new Problem(
                        key,
                        "Layer " + i + " repeat max must be at most " + LayerRepeat.MAX_LIMIT + ", not " + r.getMax()));
            }
            if (holdsController(layer)) {
                problems.add(new Problem(key, "Layer " + i + " holds the controller 'Q' and cannot repeat"));
            }
        }
        return problems;
    }

    private static boolean holdsController(IStructureLayer layer) {
        for (String row : layer.getRows()) {
            if (row.indexOf(StructureSymbols.CONTROLLER) >= 0) return true;
        }
        return false;
    }
}
