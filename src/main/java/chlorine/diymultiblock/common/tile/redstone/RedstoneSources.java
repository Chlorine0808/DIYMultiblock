package chlorine.diymultiblock.common.tile.redstone;

/**
 * The two feeds of a redstone output port: the structure's redstoneOutputs and the running recipe's
 * redstone outputs. The port gives out the stronger. Each feed expires on its own.
 */
public final class RedstoneSources {

    private final RedstoneSignal machine = new RedstoneSignal();
    private final RedstoneSignal recipe = new RedstoneSignal();

    /** @return whether what the neighbours see changed */
    public boolean feedMachine(int level, boolean strong, long now) {
        int before = getLevel();
        boolean wasStrong = isStrong();
        machine.feed(level, strong, now);
        return changed(before, wasStrong);
    }

    /** @return whether what the neighbours see changed */
    public boolean feedRecipe(int level, boolean strong, long now) {
        int before = getLevel();
        boolean wasStrong = isStrong();
        recipe.feed(level, strong, now);
        return changed(before, wasStrong);
    }

    /** @return whether what the neighbours see changed */
    public boolean expire(long now) {
        int before = getLevel();
        boolean wasStrong = isStrong();
        machine.expire(now);
        recipe.expire(now);
        return changed(before, wasStrong);
    }

    public int getLevel() {
        return Math.max(machine.getLevel(), recipe.getLevel());
    }

    public boolean isStrong() {
        RedstoneSignal top = recipe.getLevel() > machine.getLevel() ? recipe : machine;
        return top.getLevel() > 0 && top.isStrong();
    }

    /** Restores the saved signal into the machine feed; it still expires unless fed again. */
    public void load(int level, boolean strong) {
        machine.load(level, strong);
    }

    private boolean changed(int level, boolean strong) {
        return level != getLevel() || strong != isStrong();
    }
}
