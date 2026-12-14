package chlorine.diymultiblock.structure;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.core.StructureSymbols;
import chlorine.diymultiblock.api.structure.core.TierStructureRef;
import chlorine.diymultiblock.api.structure.core.TierStructureRef.OffsetPair;

/**
 * Where a tierStructures side structure stands: which of its cells meets the spot, and the base
 * offset StructureLib needs to put that cell there.
 * <p>
 * A spot counts {@code [right, up, back]} from the controller as seen from its front. In
 * StructureLib's frame that is {@code (A, -B, C)}, so turning the machine turns the spot with it.
 */
public final class SideAnchor {

    /** The piece a side structure is matched and built as: its min form with Q left unchecked. */
    public static final String SIDE_PIECE_SUFFIX = "@side";

    private SideAnchor() {}

    public static String sidePiece(String structure) {
        return structure + SIDE_PIECE_SUFFIX;
    }

    /** The min form of the structure as StructureLib holds it, {@code [B][C]} rows of A. */
    public static String[][] processedMinShape(IStructureEntry entry) {
        String[][] authored = StructureSlices
            .expand(entry.getLayers(), StructureSlices.mins(StructureSlices.slices(entry.getLayers())));
        return StructureShape.process(authored, entry.getDefaultFacing());
    }

    /** The side piece's shape: Q only marks the anchor, so its cell is not checked. */
    public static String[][] sideShape(String[][] processed) {
        String[][] out = new String[processed.length][];
        for (int b = 0; b < processed.length; b++) {
            out[b] = new String[processed[b].length];
            for (int c = 0; c < processed[b].length; c++) {
                out[b][c] = processed[b][c].replace(StructureSymbols.CONTROLLER, StructureSymbols.ANYTHING);
            }
        }
        return out;
    }

    /**
     * The {@code {A, B, C}} cell that stands on the spot: the first {@code symbol} when given,
     * otherwise Q, otherwise the bottom-left-front corner. Null when the symbol is not drawn.
     */
    public static int[] cell(String[][] processed, Character symbol) {
        if (symbol != null) return StructureShape.findSymbolOffset(processed, symbol);
        int[] q = StructureShape.findSymbolOffset(processed, StructureSymbols.CONTROLLER);
        if (q != null) return q;
        return new int[] { 0, Math.max(processed.length - 1, 0), 0 };
    }

    /** The base offset that stands {@code cell} at {@code target}. */
    public static int[] baseOffset(int[] target, int[] cell) {
        return new int[] { cell[0] - target[0], cell[1] + target[1], cell[2] - target[2] };
    }

    /** The base offset for a spot, or null when the side structure lacks the anchor symbol. */
    public static int[] baseOffset(IStructureEntry side, OffsetPair pair) {
        int[] cell = cell(processedMinShape(side), pair.getAnchorSymbol());
        return cell != null ? baseOffset(pair.getTarget(), cell) : null;
    }

    /** Spots whose anchor symbol the side structure does not draw; such a spot never stands. */
    public static List<StructureSlices.Problem> missingAnchors(IStructureEntry entry,
        Function<String, IStructureEntry> structures) {
        List<StructureSlices.Problem> out = new ArrayList<>();
        List<TierStructureRef> refs = entry.getTierStructures();
        if (refs == null) return out;
        for (int i = 0; i < refs.size(); i++) {
            TierStructureRef ref = refs.get(i);
            IStructureEntry side = structures.apply(ref.getStructureName());
            if (side == null) continue;
            List<OffsetPair> pairs = ref.getOffsetPairs();
            for (int j = 0; j < pairs.size(); j++) {
                Character symbol = pairs.get(j)
                    .getAnchorSymbol();
                if (symbol == null || cell(processedMinShape(side), symbol) != null) continue;
                out.add(
                    new StructureSlices.Problem(
                        "tierStructures[" + i + "].offsets[" + j + "].anchor",
                        "tierStructures anchor '" + symbol
                            + "' is not drawn in "
                            + ref.getStructureName()
                            + " (its min form), so this spot never stands"));
            }
        }
        return out;
    }
}
