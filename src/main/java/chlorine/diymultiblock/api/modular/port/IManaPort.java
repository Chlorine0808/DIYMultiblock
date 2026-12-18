package chlorine.diymultiblock.api.modular.port;

/** A mana port as the machine's own recipes use it. */
public interface IManaPort {

    /**
     * Adds mana, or takes it when negative, limited only by what is stored and the capacity.
     * <p>
     * Botania's {@code recieveMana} answers nothing, so a transfer rate applied there loses the
     * rest without the recipe knowing.
     */
    void moveMana(int amount);
}
