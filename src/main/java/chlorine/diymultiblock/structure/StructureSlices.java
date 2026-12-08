package chlorine.diymultiblock.structure;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;
import java.util.function.Predicate;

import chlorine.diymultiblock.api.structure.core.IStructureLayer;
import chlorine.diymultiblock.api.structure.core.LayerGroup;
import chlorine.diymultiblock.api.structure.core.LayerRepeat;
import chlorine.diymultiblock.api.structure.core.StructureSymbols;

/**
 * Expands the repeating parts of a structure: a layer with {@code repeat} or a set of layers
 * ({@code { "repeat", "layers" }}), each a slice. Every combination of counts is a shape of its
 * own; the registry adds each as a StructureLib piece and the structure check tries them greedily.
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

    /** A repeating run of layers: {@code layers[from]} up to but not including {@code layers[to]}. */
    public static final class Slice {

        public final String name;
        public final int from;
        public final int to;
        public final LayerRepeat repeat;

        Slice(String name, int from, int to, LayerRepeat repeat) {
            this.name = name;
            this.from = from;
            this.to = to;
            this.repeat = repeat;
        }

        /** How many counts the slice can take. */
        public int choices() {
            return repeat.getMax() - repeat.getMin() + 1;
        }
    }

    /** More combinations than this load with a warning: each is a piece checked while unformed. */
    public static final int MANY_COMBINATIONS = 1024;

    private StructureSlices() {}

    /** The piece that holds the shape with each slice standing its count of times, in slice order. */
    public static String pieceName(String structure, int... counts) {
        StringBuilder sb = new StringBuilder(structure);
        for (int c : counts) sb.append('#')
            .append(c);
        return sb.toString();
    }

    /** The slices in layer order; empty when there are none or the layers are refused. */
    public static List<Slice> slices(List<? extends IStructureLayer> layers) {
        if (!problems(layers).isEmpty()) return Collections.emptyList();
        return scan(layers);
    }

    private static List<Slice> scan(List<? extends IStructureLayer> layers) {
        List<Slice> out = new ArrayList<>();
        for (int i = 0; i < layers.size(); i++) {
            IStructureLayer layer = layers.get(i);
            LayerGroup group = layer.getGroup();
            if (group != null) {
                int end = i + 1;
                while (end < layers.size() && layers.get(end)
                    .getGroup() == group) end++;
                if (group.getRepeat() != null) out.add(new Slice(label(group.getName(), i), i, end, group.getRepeat()));
                i = end - 1;
            } else if (layer.getRepeat() != null) {
                out.add(new Slice(label(layer.getName(), i), i, i + 1, layer.getRepeat()));
            }
        }
        return out;
    }

    /** The name a slice goes by; an unnamed one by its first layer's index. */
    public static String label(String name, int index) {
        return name != null && !name.isEmpty() ? name : "layer " + index;
    }

    /** Each slice's min, the form the plain structure name holds. */
    public static int[] mins(List<Slice> slices) {
        int[] out = new int[slices.size()];
        for (int i = 0; i < out.length; i++) out[i] = slices.get(i).repeat.getMin();
        return out;
    }

    /** How many count combinations the slices make; 1 without slices. */
    public static long combinations(List<Slice> slices) {
        long n = 1;
        for (Slice s : slices) n *= s.choices();
        return n;
    }

    /**
     * Every combination of counts, greedy first: the first slice from its max down, and for each of
     * its counts the later slices from their max down.
     */
    public static List<int[]> combinationsToTry(List<Slice> slices) {
        List<int[]> out = new ArrayList<>();
        fill(slices, 0, new int[slices.size()], out);
        return out;
    }

    private static void fill(List<Slice> slices, int at, int[] counts, List<int[]> out) {
        if (at == slices.size()) {
            out.add(counts.clone());
            return;
        }
        LayerRepeat r = slices.get(at).repeat;
        for (int c = r.getMax(); c >= r.getMin(); c--) {
            counts[at] = c;
            fill(slices, at + 1, counts, out);
        }
    }

    /** The first combination {@code check} accepts in greedy order, or null when none does. */
    public static int[] firstMatch(List<Slice> slices, Predicate<int[]> check) {
        for (int[] counts : combinationsToTry(slices)) {
            if (check.test(counts)) return counts;
        }
        return null;
    }

    /** Counts to check for one repeat, largest first. */
    public static int[] countsToTry(LayerRepeat repeat) {
        int[] counts = new int[repeat.getMax() - repeat.getMin() + 1];
        for (int i = 0; i < counts.length; i++) counts[i] = repeat.getMax() - i;
        return counts;
    }

    /** {@link #firstMatch(List, Predicate)} for one repeat: the count, or -1 when none matches. */
    public static int firstMatch(LayerRepeat repeat, IntPredicate check) {
        for (int count : countsToTry(repeat)) {
            if (check.test(count)) return count;
        }
        return -1;
    }

    /**
     * The authored {@code [layer][row]} shape with each slice standing its count of times, in slice
     * order; a slice without a count stands its min. Without slices this is the layers as written.
     */
    public static String[][] expand(List<? extends IStructureLayer> layers, int... counts) {
        List<Slice> slices = slices(layers);
        List<String[]> out = new ArrayList<>();
        int next = 0;
        for (int i = 0; i < layers.size();) {
            Slice slice = next < slices.size() && slices.get(next).from == i ? slices.get(next) : null;
            if (slice == null) {
                out.add(rows(layers.get(i)));
                i++;
                continue;
            }
            int times = next < counts.length ? counts[next] : slice.repeat.getMin();
            for (int t = 0; t < times; t++) {
                for (int j = slice.from; j < slice.to; j++) out.add(rows(layers.get(j)));
            }
            next++;
            i = slice.to;
        }
        return out.toArray(new String[0][]);
    }

    private static String[] rows(IStructureLayer layer) {
        return layer.getRows()
            .toArray(new String[0]);
    }

    /** Slice name to count, in slice order. */
    public static Map<String, Integer> named(List<Slice> slices, int[] counts) {
        Map<String, Integer> out = new java.util.LinkedHashMap<>();
        for (int i = 0; i < slices.size(); i++) out.put(slices.get(i).name, i < counts.length ? counts[i] : 0);
        return out;
    }

    /** One line naming each slice and its range, or null when there is none. */
    public static String describe(List<? extends IStructureLayer> layers) {
        List<Slice> slices = slices(layers);
        if (slices.isEmpty()) return null;
        StringBuilder sb = new StringBuilder("Repeats: ");
        for (int i = 0; i < slices.size(); i++) {
            Slice s = slices.get(i);
            if (i > 0) sb.append(", ");
            sb.append(s.name)
                .append(" x")
                .append(s.repeat.getMin())
                .append('-')
                .append(s.repeat.getMax());
        }
        return sb.toString();
    }

    /** The first slice's first layer, or -1 when there is none or the layers are refused. */
    public static int repeatIndex(List<? extends IStructureLayer> layers) {
        List<Slice> slices = slices(layers);
        return slices.isEmpty() ? -1 : slices.get(0).from;
    }

    /** The first slice's repeat, or null when there is none or the layers are refused. */
    public static LayerRepeat repeatOf(List<? extends IStructureLayer> layers) {
        List<Slice> slices = slices(layers);
        return slices.isEmpty() ? null : slices.get(0).repeat;
    }

    /**
     * A note for a structure that some tierStructures lists and that repeats: a side structure is matched in its
     * {@code min} form, so the repeat does not widen it. Null when there is nothing to say.
     */
    public static Problem sideRepeatNote(String name, List<? extends IStructureLayer> layers,
        Set<String> sideStructures) {
        if (!sideStructures.contains(name)) return null;
        List<Slice> slices = slices(layers);
        if (slices.isEmpty()) return null;
        Slice first = slices.get(0);
        return new Problem(
            "layers[" + first.from + "].repeat",
            "Layer " + first.from
                + " repeats, but this structure is a tierStructures side structure, which is matched only in its min form ("
                + first.repeat.getMin()
                + " times)");
    }

    /**
     * Warnings for slices that load: combinations that read as the same shape, so the greedy order
     * decides the counts, and more combinations than {@link #MANY_COMBINATIONS}.
     */
    public static List<Problem> notes(List<? extends IStructureLayer> layers) {
        List<Problem> out = new ArrayList<>();
        List<Slice> slices = slices(layers);
        if (slices.size() < 2) return out;
        long n = combinations(slices);
        if (n > MANY_COMBINATIONS) {
            out.add(
                new Problem(
                    "layers",
                    "The repeats make " + n
                        + " combinations; each is checked while the machine is unformed, which can be slow"));
            return out;
        }
        Map<String, int[]> seen = new HashMap<>();
        for (int[] counts : combinationsToTry(slices)) {
            String shape = Arrays.deepToString(expand(layers, counts));
            int[] earlier = seen.putIfAbsent(shape, counts);
            if (earlier != null) {
                out.add(
                    new Problem(
                        "layers",
                        "The repeats read the same shape as " + named(slices, earlier)
                            + " and as "
                            + named(slices, counts)
                            + "; the first is formed. Put a different layer between the repeats"));
                break;
            }
        }
        return out;
    }

    /** What makes the repeats unusable; empty when they load. */
    public static List<Problem> problems(List<? extends IStructureLayer> layers) {
        List<Problem> problems = new ArrayList<>();
        Set<String> names = new HashSet<>();
        for (int i = 0; i < layers.size(); i++) {
            IStructureLayer layer = layers.get(i);
            LayerGroup group = layer.getGroup();
            if (group != null) {
                int end = i + 1;
                while (end < layers.size() && layers.get(end)
                    .getGroup() == group) end++;
                String key = "layers[" + i + "]";
                String label = label(group.getName(), i);
                if (group.isNested()) {
                    problems.add(new Problem(key, "Set " + label + " holds another set; sets do not nest"));
                }
                if (group.getRepeat() == null) {
                    problems.add(new Problem(key, "Set " + label + " has no repeat"));
                } else {
                    checkRange(problems, key + ".repeat", "Set " + label, group.getRepeat());
                }
                for (int j = i; j < end; j++) {
                    if (layers.get(j)
                        .getRepeat() != null) {
                        problems.add(
                            new Problem(
                                "layers[" + j + "].repeat",
                                "Layer " + j + " is in set " + label + " and cannot repeat on its own"));
                    }
                    if (holdsController(layers.get(j))) {
                        problems.add(
                            new Problem(
                                key,
                                "Set " + label + " holds the controller 'Q' in layer " + j + " and cannot repeat"));
                    }
                }
                if (group.getRepeat() != null && !names.add(label)) {
                    problems.add(new Problem(key, "Another repeat is also named " + label));
                }
                i = end - 1;
                continue;
            }
            LayerRepeat r = layer.getRepeat();
            if (r == null) continue;
            String key = "layers[" + i + "].repeat";
            checkRange(problems, key, "Layer " + i, r);
            if (holdsController(layer)) {
                problems.add(new Problem(key, "Layer " + i + " holds the controller 'Q' and cannot repeat"));
            }
            String label = label(layer.getName(), i);
            if (!names.add(label)) problems.add(new Problem(key, "Another repeat is also named " + label));
        }
        return problems;
    }

    private static void checkRange(List<Problem> problems, String key, String what, LayerRepeat r) {
        if (r.getMin() < 0) {
            problems.add(new Problem(key, what + " repeat min must be at least 0, not " + r.getMin()));
        } else if (r.getMax() < r.getMin()) {
            problems.add(new Problem(key, what + " repeat max " + r.getMax() + " is below min " + r.getMin()));
        } else if (r.getMax() < 1) {
            problems.add(new Problem(key, what + " repeat max must be at least 1, not " + r.getMax()));
        }
    }

    private static boolean holdsController(IStructureLayer layer) {
        for (String row : layer.getRows()) {
            if (row.indexOf(StructureSymbols.CONTROLLER) >= 0) return true;
        }
        return false;
    }
}
