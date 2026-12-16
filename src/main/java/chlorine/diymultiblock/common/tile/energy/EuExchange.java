package chlorine.diymultiblock.common.tile.energy;

/** How much RF an energy port gives IC2. What it offers it must also lose, or energy is made. */
final class EuExchange {

    private EuExchange() {}

    static double offeredEu(int storedRf, int maxExtractRf, int rfPerEu) {
        return (double) Math.min(storedRf, maxExtractRf) / rfPerEu;
    }

    static int drawnRf(double eu, int rfPerEu) {
        return (int) Math.ceil(eu * rfPerEu);
    }
}
