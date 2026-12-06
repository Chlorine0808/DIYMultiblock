package chlorine.diymultiblock.common.tile.redstone;

/**
 * The strength a redstone output port gives out, fed by its controller.
 * <p>
 * A port that is not fed for {@link #EXPIRY_TICKS} falls to 0 on its own. That one rule covers a
 * broken controller, an unloaded chunk and a port that left the structure.
 */
public final class RedstoneSignal {

    public static final int EXPIRY_TICKS = 10;

    private int level;
    private boolean strong;
    private long lastFed = Long.MIN_VALUE;

    /** @return whether what the neighbours see changed */
    public boolean feed(int level, boolean strong, long now) {
        lastFed = now;
        return set(Math.max(0, Math.min(15, level)), strong);
    }

    /** @return whether the signal fell to 0 on this call */
    public boolean expire(long now) {
        if (level == 0 && !strong) return false;
        // Just loaded: start the clock here, so a world load does not blink the signal off.
        if (lastFed == Long.MIN_VALUE) lastFed = now;
        if (now - lastFed <= EXPIRY_TICKS) return false;
        return set(0, false);
    }

    /** Restores a saved signal; it still expires unless fed again. */
    public void load(int level, boolean strong) {
        this.level = Math.max(0, Math.min(15, level));
        this.strong = strong;
        this.lastFed = Long.MIN_VALUE;
    }

    private boolean set(int level, boolean strong) {
        boolean changed = level != this.level || strong != this.strong;
        this.level = level;
        this.strong = strong;
        return changed;
    }

    public int getLevel() {
        return level;
    }

    public boolean isStrong() {
        return strong;
    }
}
