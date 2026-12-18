package chlorine.diymultiblock.structure;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.util.ChunkCoordinates;

/**
 * Manages wand selection areas per player.
 */
public class WandSelectionManager {

    private static final WandSelectionManager INSTANCE = new WandSelectionManager();

    /**
     * Temporarily stored scan data per player.
     */
    private final Map<UUID, PendingScan> pendingScans = new HashMap<>();

    private WandSelectionManager() {}

    public static WandSelectionManager getInstance() {
        return INSTANCE;
    }

    /**
     * Save pending scan data.
     */
    public void setPendingScan(UUID playerId, ChunkCoordinates pos1, ChunkCoordinates pos2, int dimensionId) {
        pendingScans.put(playerId, new PendingScan(pos1, pos2, dimensionId));
    }

    /**
     * Get pending scan data.
     */
    public PendingScan getPendingScan(UUID playerId) {
        return pendingScans.get(playerId);
    }

    /**
     * Clear pending scan data.
     */
    public void clearPendingScan(UUID playerId) {
        pendingScans.remove(playerId);
    }

    /**
     * Whether pending scan data exists.
     */
    public boolean hasPendingScan(UUID playerId) {
        return pendingScans.containsKey(playerId);
    }

    /**
     * Pending scan payload.
     */
    public static class PendingScan {

        public final ChunkCoordinates pos1;
        public final ChunkCoordinates pos2;
        public final int dimensionId;

        public PendingScan(ChunkCoordinates pos1, ChunkCoordinates pos2, int dimensionId) {
            this.pos1 = pos1;
            this.pos2 = pos2;
            this.dimensionId = dimensionId;
        }

        public long getBlockCount() {
            return volume(pos1.posX, pos1.posY, pos1.posZ, pos2.posX, pos2.posY, pos2.posZ);
        }
    }

    /** Blocks in the box between two corners, counted in long so a huge box cannot wrap past the limit. */
    public static long volume(int x1, int y1, int z1, int x2, int y2, int z2) {
        long sizeX = Math.abs((long) x2 - x1) + 1;
        long sizeY = Math.abs((long) y2 - y1) + 1;
        long sizeZ = Math.abs((long) z2 - z1) + 1;
        return sizeX * sizeY * sizeZ;
    }
}
