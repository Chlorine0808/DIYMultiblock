package chlorine.diymultiblock.common.item;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import chlorine.diymultiblock.api.modular.PortColor;

/**
 * Repaints the dyed blocks vanilla's recolourBlock leaves alone: its default paints only wool. The metadata of each
 * dyed block is the wool numbering, which {@link PortColor#toColorIndex()} shares.
 */
final class DyedBlockPaint {

    /** The block to put in place and its metadata. */
    static final class Result {

        final String blockId;
        final int meta;

        Result(String blockId, int meta) {
            this.blockId = blockId;
            this.meta = meta;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Result r && r.blockId.equals(blockId) && r.meta == meta;
        }

        @Override
        public int hashCode() {
            return Objects.hash(blockId, meta);
        }

        @Override
        public String toString() {
            return blockId + "@" + meta;
        }
    }

    /** Dyed block to its plain form, or to null when it has none. */
    private static final Map<String, String> DYED_TO_PLAIN = new HashMap<>();
    private static final Map<String, String> PLAIN_TO_DYED = new HashMap<>();

    static {
        dyed("minecraft:carpet", null);
        dyed("minecraft:stained_glass", "minecraft:glass");
        dyed("minecraft:stained_glass_pane", "minecraft:glass_pane");
        dyed("minecraft:stained_hardened_clay", "minecraft:hardened_clay");
        dyed("etfuturum:concrete", null);
        dyed("etfuturum:concrete_powder", null);
    }

    private static void dyed(String dyedId, String plainId) {
        DYED_TO_PLAIN.put(dyedId, plainId);
        if (plainId != null) PLAIN_TO_DYED.put(plainId, dyedId);
    }

    private DyedBlockPaint() {}

    /**
     * What painting the block with this colour index makes, or null to leave the block to recolourBlock (or
     * unchanged). Washing turns a dyed block plain when it has a plain form.
     */
    static Result repaint(String blockId, int meta, int colour) {
        if (blockId == null) return null;
        boolean wash = !PortColor.fromColorIndex(colour)
            .isColored();
        if (DYED_TO_PLAIN.containsKey(blockId)) {
            if (wash) {
                String plain = DYED_TO_PLAIN.get(blockId);
                return plain == null ? null : new Result(plain, 0);
            }
            return meta == colour ? null : new Result(blockId, colour);
        }
        String dyed = PLAIN_TO_DYED.get(blockId);
        if (dyed == null || wash) return null;
        return new Result(dyed, colour);
    }
}
