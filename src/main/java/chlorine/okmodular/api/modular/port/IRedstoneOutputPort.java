package chlorine.okmodular.api.modular.port;

/**
 * A port that gives out a redstone signal the controller decides.
 * <p>
 * Defined here rather than taken from OKCore, whose released builds do not carry a redstone
 * interface yet.
 */
public interface IRedstoneOutputPort {

    /** @param level 0-15; {@code strong} also powers the blocks the port touches */
    void setRedstoneLevel(int level, boolean strong);

    int getRedstoneLevel();

    boolean isStrong();
}
