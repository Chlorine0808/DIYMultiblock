package chlorine.diymultiblock.api.modular.port;

/**
 * A port that gives out a redstone signal the controller decides.
 */
public interface IRedstoneOutputPort {

    /** @param level 0-15; {@code strong} also powers the blocks the port touches */
    void setRedstoneLevel(int level, boolean strong);

    /** The running recipe's signal, kept apart from the structure's; the port gives out the stronger. */
    void setRecipeRedstoneLevel(int level, boolean strong);

    int getRedstoneLevel();

    boolean isStrong();
}
