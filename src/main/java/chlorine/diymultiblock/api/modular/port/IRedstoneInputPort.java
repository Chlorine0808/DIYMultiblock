package chlorine.diymultiblock.api.modular.port;

/** A port that reads the redstone signal it receives, for the machine's {@code redstone_input}. */
public interface IRedstoneInputPort {

    /** 0-15 */
    int getReceivedLevel();
}
