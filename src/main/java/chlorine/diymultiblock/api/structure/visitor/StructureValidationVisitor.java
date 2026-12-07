package chlorine.diymultiblock.api.structure.visitor;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.world.World;

import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;

import chlorine.diymultiblock.api.structure.core.BlockMapping;
import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.core.IStructureLayer;
import chlorine.diymultiblock.api.structure.core.ISymbolMapping;
import chlorine.diymultiblock.api.structure.core.TierStructureRef;
import chlorine.diymultiblock.api.structure.io.IStructureRequirement;
import chlorine.diymultiblock.structure.StructureSlices;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Visitor that validates structure definitions.
 */
public class StructureValidationVisitor implements IStructureVisitor {

    private final List<String> errors = new ArrayList<>();
    // The JSON key each error is about, parallel to errors; null where there is none.
    private final List<String> errorKeys = new ArrayList<>();
    private IStructureEntry currentEntry;
    private Map<Character, ?> externalMappings;
    private Set<String> sideStructures = Collections.emptySet();

    public void setExternalMappings(Map<Character, ?> mappings) {
        this.externalMappings = mappings;
    }

    /** Names of structures matched around another machine's controller; they need no Q of their own. */
    public void setSideStructures(Set<String> names) {
        this.sideStructures = names != null ? names : Collections.emptySet();
    }

    /** Every name some entry lists in its tierStructures. */
    public static Set<String> sideStructureNames(Collection<IStructureEntry> entries) {
        Set<String> names = new HashSet<>();
        for (IStructureEntry entry : entries) {
            List<TierStructureRef> refs = entry.getTierStructures();
            if (refs == null) continue;
            for (TierStructureRef ref : refs) names.add(ref.getStructureName());
        }
        return names;
    }

    public List<String> getErrors() {
        return errors;
    }

    /** The JSON key of each error, in the order of {@link #getErrors}; null entries have no key. */
    public List<String> getErrorKeys() {
        return errorKeys;
    }

    public boolean hasErrors() {
        return !errors.isEmpty();
    }

    private void addError(String message) {
        addError(null, message);
    }

    private void addError(String key, String message) {
        String prefix = currentEntry != null ? "[" + currentEntry.getName() + "] " : "";
        errors.add(prefix + message);
        errorKeys.add(key);
    }

    @Override
    public void visit(IStructureEntry entry) {
        this.currentEntry = entry;
        validateShape(entry);
    }

    @Override
    public void visit(IStructureRequirement requirement) {
        // Validation for requirements can be added here if needed
        if (requirement.getMinCount() < 0) {
            addError("Requirement " + requirement.getType() + " has negative min count");
        }
        if (requirement.getMaxCount() < requirement.getMinCount()) {
            addError("Requirement " + requirement.getType() + " has max count less than min count");
        }
    }

    private void validateShape(IStructureEntry entry) {
        List<IStructureLayer> layers = entry.getLayers();
        if (layers == null || layers.isEmpty()) {
            addError("layers", "No layers defined");
            return;
        }

        // Use the first layer as the size baseline
        IStructureLayer firstLayer = layers.get(0);
        if (firstLayer.getRows() == null || firstLayer.getRows()
            .isEmpty()) {
            addError("layers[0]", "Layer 0 has no rows");
            return;
        }

        int expectedDepth = firstLayer.getRows()
            .size();
        int expectedWidth = firstLayer.getRows()
            .get(0)
            .length();

        int qCount = 0;

        for (int l = 0; l < layers.size(); l++) {
            IStructureLayer layer = layers.get(l);
            List<String> rows = layer.getRows();

            if (rows == null || rows.isEmpty()) {
                addError("layers[" + l + "]", "Layer " + l + " has no rows");
                continue;
            }

            if (rows.size() != expectedDepth) {
                addError(
                    "layers[" + l + "]",
                    "Layer " + l + " has " + rows.size() + " rows, expected " + expectedDepth);
            }

            for (int r = 0; r < rows.size(); r++) {
                String row = rows.get(r);
                if (row.length() != expectedWidth) {
                    addError(
                        "layers[" + l + "]",
                        "Layer " + l + " row " + r + " has length " + row.length() + ", expected " + expectedWidth);
                }

                for (int c = 0; c < row.length(); c++) {
                    char symbol = row.charAt(c);
                    if (symbol == ' ') continue;

                    if (symbol == 'Q') qCount++;

                    boolean hasMapping = entry.getMappings()
                        .containsKey(symbol);
                    if (!hasMapping && externalMappings != null) {
                        hasMapping = externalMappings.containsKey(symbol);
                    }

                    if (!hasMapping && symbol != '_' && symbol != 'Q') {
                        addError(
                            "layers[" + l + "]",
                            "Unknown symbol '" + symbol + "' at Layer " + l + " row " + r + " col " + c);
                    }
                }
            }
        }

        for (StructureSlices.Problem problem : StructureSlices.problems(layers)) {
            addError(problem.key, problem.message);
        }

        if (qCount == 0 && !sideStructures.contains(entry.getName())) {
            addError("layers", "No controller 'Q' found");
        } else if (qCount > 1) {
            addError("layers", "Multiple controllers 'Q' found (" + qCount + "), must be exactly 1");
        }
    }

    /**
     * Diagnostic scan to find mismatches in the world.
     */
    public void validateInWorld(World world, int x, int y, int z, ExtendedFacing facing, IStructureEntry entry) {
        this.currentEntry = entry;
        List<IStructureLayer> layers = entry.getLayers();

        // 1. Find Q in the entry to establish relative center
        int qL = -1, qR = -1, qC = -1;
        for (int l = 0; l < layers.size(); l++) {
            List<String> rows = layers.get(l)
                .getRows();
            for (int r = 0; r < rows.size(); r++) {
                int cIndex = rows.get(r)
                    .indexOf('Q');
                if (cIndex != -1) {
                    qL = l;
                    qR = r;
                    qC = cIndex;
                    break;
                }
            }
            if (qL != -1) break;
        }

        if (qL == -1) return;

        // 2. Scan each position
        for (int l = 0; l < layers.size(); l++) {
            List<String> rows = layers.get(l)
                .getRows();
            for (int r = 0; r < rows.size(); r++) {
                String row = rows.get(r);
                for (int c = 0; c < row.length(); c++) {
                    char symbol = row.charAt(c);
                    if (symbol == ' ' || symbol == 'Q' || symbol == '_') continue;

                    // Relative structure coordinates (A, B, C)
                    // A: width, B: height (DOWN), C: depth (BACK)
                    int relA = c - qC;
                    int relB = qL - l; // l=0 is bottom, so if l > qL, relB is negative (UP)
                    int relC = r - qR;

                    int[] relABC = new int[] { relA, relB, relC };
                    int[] worldOffset = new int[3];
                    facing.getWorldOffset(relABC, worldOffset);

                    int wx = x + worldOffset[0];
                    int wy = y + worldOffset[1];
                    int wz = z + worldOffset[2];

                    Block block = world.getBlock(wx, wy, wz);
                    int meta = world.getBlockMetadata(wx, wy, wz);

                    // Map symbol to mapping
                    ISymbolMapping mapping = entry.getMappings()
                        .get(symbol);
                    if (mapping == null && externalMappings != null) {
                        mapping = (ISymbolMapping) externalMappings.get(symbol);
                    }

                    if (mapping instanceof BlockMapping) {
                        if (!isMatch(block, meta, (BlockMapping) mapping)) {
                            addError("Mismatch at " + wx + "," + wy + "," + wz + ": expected '" + symbol + "'");
                        }
                    }
                }
            }
        }
    }

    private boolean isMatch(Block block, int meta, BlockMapping mapping) {
        String currentId = GameRegistry.findUniqueIdentifierFor(block)
            .toString();
        List<String> allowedIds = mapping.getBlockIds();
        if (allowedIds == null) {
            allowedIds = new ArrayList<>();
            if (mapping.getBlockId() != null) allowedIds.add(mapping.getBlockId());
        }

        for (String allowed : allowedIds) {
            String[] parts = allowed.split(":");
            if (parts.length < 2) continue;
            String cleanId = parts[0] + ":" + parts[1];

            if (cleanId.equals(currentId)) {
                if (parts.length < 3 || "*".equals(parts[2])) return true;
                try {
                    if (Integer.parseInt(parts[2]) == meta) return true;
                } catch (NumberFormatException ignored) {}
            }
        }
        return false;
    }
}
