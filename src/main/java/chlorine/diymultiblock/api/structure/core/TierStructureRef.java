package chlorine.diymultiblock.api.structure.core;

import java.util.Collections;
import java.util.List;

/**
 * References a structure that contributes to a machine's tier.
 * Supports multiple offset slots and count-based or max-tier-based recognition.
 */
public class TierStructureRef {

    private final String structureName;
    private final int tier;
    private final String componentName;
    private final List<OffsetPair> offsetPairs;
    private final boolean isCountMode;

    public TierStructureRef(String structureName, int tier, String componentName, List<OffsetPair> offsetPairs,
        boolean isCountMode) {
        this.structureName = structureName;
        this.tier = tier;
        this.componentName = componentName != null ? componentName : "structure";
        this.offsetPairs = offsetPairs != null ? Collections.unmodifiableList(offsetPairs) : Collections.emptyList();
        this.isCountMode = isCountMode;
    }

    public String getStructureName() {
        return structureName;
    }

    public int getTier() {
        return tier;
    }

    public String getComponentName() {
        return componentName;
    }

    public List<OffsetPair> getOffsetPairs() {
        return offsetPairs;
    }

    public boolean isCountMode() {
        return isCountMode;
    }

    /**
     * One spot: {@code target} counts {@code [right, up, back]} from the controller as seen from its
     * front, and {@code anchor} names the side structure's symbol that stands there.
     */
    public static class OffsetPair {

        public final int[] target;
        /** As written; null when absent. Only a single character names a symbol. */
        public final String anchor;

        public OffsetPair(int[] target, String anchor) {
            this.target = target != null ? target.clone() : new int[] { 0, 0, 0 };
            this.anchor = anchor;
        }

        public int[] getTarget() {
            return target.clone();
        }

        /** The anchor symbol, or null for the default (Q, else the bottom-left-front corner). */
        public Character getAnchorSymbol() {
            return anchor != null && anchor.length() == 1 ? anchor.charAt(0) : null;
        }

        /** Whether an anchor was written that is not one symbol, such as the old {@code [x, y, z]}. */
        public boolean hasBadAnchor() {
            return anchor != null && anchor.length() != 1;
        }
    }
}
