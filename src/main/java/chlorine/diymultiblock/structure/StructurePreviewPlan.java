package chlorine.diymultiblock.structure;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.core.IStructureLayer;
import chlorine.diymultiblock.api.structure.core.ISymbolMapping;
import chlorine.diymultiblock.api.structure.core.LayerRepeat;
import chlorine.diymultiblock.api.structure.core.StructureSymbols;
import chlorine.diymultiblock.api.structure.core.TierStructureRef;
import chlorine.diymultiblock.api.structure.core.TierStructureRef.OffsetPair;
import chlorine.diymultiblock.api.structure.core.TieredBlockMapping;
import chlorine.diymultiblock.util.LangHelpers;

/**
 * What the NEI structure page offers and builds: one slider (StructureLib channel) per repeat
 * and one per tierStructures component, the description lines, the shape to
 * build and the side structures to stand beside it.
 */
public final class StructurePreviewPlan {

    /** A side structure to build, with the piece and base offset handed to StructureLib. */
    public static final class Placement {

        public final String structure;
        public final String piece;
        public final int[] baseOffset;

        Placement(String structure, int[] baseOffset) {
            this.structure = structure;
            this.piece = SideAnchor.sidePiece(structure);
            this.baseOffset = baseOffset;
        }
    }

    private StructurePreviewPlan() {}

    /** Slider channel to its maximum, the repeats first; empty when nothing varies. */
    public static Map<String, Integer> channels(IStructureEntry entry) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (StructureSlices.Slice slice : StructureSlices.slices(entry.getLayers())) {
            out.put(sliceChannel(slice.name), slice.repeat.getMax());
        }
        for (Map.Entry<String, Integer> e : sideMaxima(entry).entrySet()) {
            out.put(componentChannel(entry, e.getKey()), e.getValue());
        }
        return out;
    }

    /** Side-structure component to the highest value it can take; components that never rise are left out. */
    static Map<String, Integer> sideMaxima(IStructureEntry entry) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (Map.Entry<String, List<TierStructureRef>> e : byComponent(entry).entrySet()) {
            int max = 0;
            boolean count = isCountMode(e.getValue());
            for (TierStructureRef ref : e.getValue()) {
                if (count) max += ref.getOffsetPairs()
                    .size();
                else if (!ref.isCountMode()) max = Math.max(max, ref.getTier());
            }
            if (max > 0) out.put(e.getKey(), max);
        }
        return out;
    }

    /** How many times each repeat stands, in slice order. Unset (0) means min. */
    public static int[] buildCounts(IStructureEntry entry, Map<String, Integer> values) {
        List<StructureSlices.Slice> slices = StructureSlices.slices(entry.getLayers());
        int[] out = new int[slices.size()];
        for (int i = 0; i < out.length; i++) {
            LayerRepeat repeat = slices.get(i).repeat;
            Integer v = values.get(sliceChannel(slices.get(i).name));
            int count = v == null || v <= 0 ? repeat.getMin() : v;
            out[i] = Math.max(repeat.getMin(), Math.min(repeat.getMax(), count));
        }
        return out;
    }

    /** The StructureLib piece to build for the slider values. */
    public static String piece(IStructureEntry entry, Map<String, Integer> values) {
        int[] counts = buildCounts(entry, values);
        return counts.length > 0 ? StructureSlices.pieceName(entry.getName(), counts) : entry.getName();
    }

    /**
     * The side structures that give each component the slider's tier. A tier component builds
     * the highest reached ref at all its spots; a count component fills spots in order.
     */
    public static List<Placement> sidePlacements(IStructureEntry entry, Map<String, Integer> values) {
        return sidePlacements(entry, values, StructureManager.getInstance()::getStructureEntry);
    }

    /**
     * {@link #sidePlacements(IStructureEntry, Map)} with {@code structures} finding a side structure
     * by name. A spot whose side structure is missing or lacks the anchor symbol is left out.
     */
    public static List<Placement> sidePlacements(IStructureEntry entry, Map<String, Integer> values,
        Function<String, IStructureEntry> structures) {
        List<Placement> out = new ArrayList<>();
        for (Map.Entry<String, List<TierStructureRef>> e : byComponent(entry).entrySet()) {
            Integer v = values.get(componentChannel(entry, e.getKey()));
            if (v == null || v <= 0) continue;
            if (isCountMode(e.getValue())) {
                int left = v;
                for (TierStructureRef ref : e.getValue()) {
                    for (OffsetPair pair : ref.getOffsetPairs()) {
                        if (left-- <= 0) break;
                        add(out, ref.getStructureName(), pair, structures);
                    }
                }
            } else {
                TierStructureRef best = null;
                for (TierStructureRef ref : e.getValue()) {
                    if (ref.isCountMode() || ref.getTier() > v
                        || ref.getOffsetPairs()
                            .isEmpty())
                        continue;
                    if (best == null || ref.getTier() > best.getTier()) best = ref;
                }
                if (best != null) {
                    for (OffsetPair pair : best.getOffsetPairs()) {
                        add(out, best.getStructureName(), pair, structures);
                    }
                }
            }
        }
        return out;
    }

    private static void add(List<Placement> out, String structure, OffsetPair pair,
        Function<String, IStructureEntry> structures) {
        IStructureEntry side = structures.apply(structure);
        if (side == null) return;
        int[] base = SideAnchor.baseOffset(side, pair);
        if (base != null) out.add(new Placement(structure, base));
    }

    /** The most tiers any tiered block mapping has; at least 1. Sizes the blueprint-tier slider. */
    public static int maxBlockTier(IStructureEntry entry) {
        int max = 1;
        for (ISymbolMapping mapping : entry.getMappings()
            .values()) {
            if (mapping instanceof TieredBlockMapping tiered) {
                for (int tier : tiered.getTiers()
                    .values()) max = Math.max(max, tier);
            }
        }
        return max;
    }

    /** Lines for the NEI page: the repeat range and how side structures raise component tiers. */
    public static List<String> lines(IStructureEntry entry) {
        List<String> out = new ArrayList<>();
        String repeat = StructureSlices.describe(entry.getLayers());
        if (repeat != null) out.add(repeat);
        List<TierStructureRef> refs = entry.getTierStructures();
        if (refs == null) return out;
        for (TierStructureRef ref : refs) {
            int spots = ref.getOffsetPairs()
                .size();
            if (ref.isCountMode()) {
                out.add(
                    LangHelpers.localizeOr(
                        "diymultiblock.structure.preview.tier_per_side",
                        "Tier: %1$s +1 per %2$s standing, up to %3$s spots",
                        ref.getComponentName(),
                        ref.getStructureName(),
                        spots));
            } else {
                out.add(
                    LangHelpers.localizeOr(
                        "diymultiblock.structure.preview.tier_if_side",
                        "Tier: %1$s %2$s if %3$s stands at 1 of %4$s spots",
                        ref.getComponentName(),
                        ref.getTier(),
                        ref.getStructureName(),
                        spots));
            }
        }
        return out;
    }

    /**
     * What StructureLib prints when the hologram is shown, and NEI's structure page: the structure's name, then its
     * {@link #lines}.
     */
    public static String[] description(String structure) {
        IStructureEntry entry = StructureManager.getInstance()
            .getCustomStructure(structure);
        String shown = entry != null && entry.getDisplayName() != null
            && !entry.getDisplayName()
                .isEmpty() ? entry.getDisplayName() : structure;
        return withLines(
            new String[] { LangHelpers.localizeOr("tooltip.machine_blueprint.structure", "Structure: %s", shown) },
            structure);
    }

    /** {@code lines} plus the {@link #lines} of the loaded structure. */
    public static String[] withLines(String[] lines, String structure) {
        IStructureEntry entry = StructureManager.getInstance()
            .getCustomStructure(structure);
        if (entry == null) return lines;
        List<String> out = new ArrayList<>(java.util.Arrays.asList(lines));
        out.addAll(lines(entry));
        return out.toArray(new String[0]);
    }

    /**
     * Whether the structure gets its own NEI page. A side structure without a controller only
     * stands beside its machine, so it shows on the machine's page instead.
     */
    public static boolean hasOwnPage(IStructureEntry entry, java.util.Set<String> sideStructures) {
        if (!sideStructures.contains(entry.getName())) return true;
        for (IStructureLayer layer : entry.getLayers()) {
            for (String row : layer.getRows()) {
                if (row.indexOf(StructureSymbols.CONTROLLER) >= 0) return true;
            }
        }
        return false;
    }

    /** The slider channel of the repeat with this name. */
    static String sliceChannel(String slice) {
        return channelName(slice);
    }

    static String componentChannel(IStructureEntry entry, String component) {
        String name = channelName(component);
        for (StructureSlices.Slice slice : StructureSlices.slices(entry.getLayers())) {
            if (name.equals(sliceChannel(slice.name))) return name + "_tier";
        }
        return name;
    }

    /** StructureLib keeps channel names in lower case. */
    private static String channelName(String name) {
        return name.toLowerCase(java.util.Locale.ROOT);
    }

    private static Map<String, List<TierStructureRef>> byComponent(IStructureEntry entry) {
        Map<String, List<TierStructureRef>> out = new LinkedHashMap<>();
        List<TierStructureRef> refs = entry.getTierStructures();
        if (refs == null) return out;
        for (TierStructureRef ref : refs) {
            out.computeIfAbsent(ref.getComponentName(), k -> new ArrayList<>())
                .add(ref);
        }
        return out;
    }

    /** A component counts only when all its refs count; mixed components use their tier refs. */
    private static boolean isCountMode(List<TierStructureRef> refs) {
        for (TierStructureRef ref : refs) if (!ref.isCountMode()) return false;
        return true;
    }
}
