package chlorine.diymultiblock.structure;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import net.minecraftforge.common.util.ForgeDirection;

import chlorine.diymultiblock.api.structure.core.BlockMapping;
import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.core.ISymbolMapping;
import chlorine.diymultiblock.api.structure.core.StructureSymbols;
import chlorine.diymultiblock.api.structure.core.TieredBlockMapping;

/**
 * The shape and blocks of a blueprint's chosen form (C6). Counts like the machine editor's
 * material list: empty cells are skipped, the controller is one block, several candidates count
 * as the first.
 */
public final class BlueprintPlan {

    private BlueprintPlan() {}

    /** The authored {@code [layer][row]} shape with the chosen count of each repeat. */
    public static String[][] shape(IStructureEntry entry, BuildSettings settings) {
        BuildSettings s = settings.clampTo(entry);
        return StructureSlices.expand(entry.getLayers(), StructurePreviewPlan.buildCounts(entry, s.planValues(entry)));
    }

    /**
     * The face the controller turns to in {@link #shape} drawn with the column on x, the layer
     * counted from the bottom on y and the row on z: the built machine's front, where the player
     * stands.
     */
    public static ForgeDirection previewFront(String defaultFacing) {
        // The last row is the front of a lying machine; an upright one fronts with its first
        // layer (UP) or its last (DOWN), as StructureShape.toProcessed lays them.
        if ("UP".equalsIgnoreCase(defaultFacing)) return ForgeDirection.UP;
        if ("DOWN".equalsIgnoreCase(defaultFacing)) return ForgeDirection.DOWN;
        return ForgeDirection.SOUTH;
    }

    /** The block a cell holds, or null for an empty cell, the controller or an unmapped symbol. */
    public static String blockFor(IStructureEntry entry, BuildSettings settings, char symbol) {
        if (StructureSymbols.isReserved(symbol)) return null;
        ISymbolMapping mapping = entry.getMappings()
            .get(symbol);
        if (mapping instanceof TieredBlockMapping tiered) {
            List<String> ordered = BlockResolver.orderByTier(tiered.getTiers());
            if (ordered.isEmpty()) return null;
            int tier = settings.tier(tiered.getComponentName());
            return ordered.get(Math.min(Math.max(tier, 1), ordered.size()) - 1);
        }
        if (mapping instanceof BlockMapping block) {
            if (block.getBlockId() != null) return block.getBlockId();
            List<String> ids = block.getBlockIds();
            return ids == null || ids.isEmpty() ? null : ids.get(0);
        }
        return null;
    }

    /**
     * Block id to count for the machine and its chosen side structures, the controller as
     * {@code controllerId}; {@code structures} finds a side structure by name.
     */
    public static Map<String, Integer> materials(IStructureEntry entry, BuildSettings settings,
        Function<String, IStructureEntry> structures, String controllerId) {
        BuildSettings s = settings.clampTo(entry);
        Map<String, Integer> out = new LinkedHashMap<>();
        count(entry, s, shape(entry, s), controllerId, out);
        for (StructurePreviewPlan.Placement side : StructurePreviewPlan
            .sidePlacements(entry, s.planValues(entry), structures)) {
            IStructureEntry sideEntry = structures.apply(side.structure);
            if (sideEntry == null) continue;
            // A side structure is matched in its min form, and its Q only marks the anchor.
            BuildSettings sideSettings = s.clampTo(sideEntry);
            count(sideEntry, sideSettings, shape(sideEntry, BuildSettings.fromNbt(null)), null, out);
        }
        return out;
    }

    /** What {@code required} asks for beyond {@code carried}, by block id. */
    public static Map<String, Integer> missing(Map<String, Integer> required, Map<String, Integer> carried) {
        Map<String, Integer> out = new LinkedHashMap<>();
        required.forEach((id, need) -> {
            int short_ = need - carried.getOrDefault(id, 0);
            if (short_ > 0) out.put(id, short_);
        });
        return out;
    }

    private static void count(IStructureEntry entry, BuildSettings settings, String[][] shape, String controllerId,
        Map<String, Integer> into) {
        for (String[] layer : shape) {
            for (String row : layer) {
                for (char c : row.toCharArray()) {
                    String id = c == StructureSymbols.CONTROLLER ? controllerId : blockFor(entry, settings, c);
                    if (id != null) into.merge(id, 1, Integer::sum);
                }
            }
        }
    }
}
