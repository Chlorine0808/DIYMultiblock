package chlorine.diymultiblock.api.recipe.io;

/**
 * Turns a computed amount into the int the game's own APIs take.
 **/

public final class Amounts {

    private Amounts() {}

    /**
     * @param amount an amount computed in long; may be negative, or past what an int holds
     * @return the same amount, held inside {@code [0, Integer.MAX_VALUE]}
     */
    public static int toInt(long amount) {
        if (amount <= 0) return 0;
        return amount > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) amount;
    }

    /**
     * An amount times a batch, held at the end of the long range instead of wrapping. A wrapped
     * product came out negative, and a negative amount still wanted reads as "enough".
     */
    public static long times(long amount, long multiplier) {
        try {
            return Math.multiplyExact(amount, multiplier);
        } catch (ArithmeticException overflow) {
            return (amount < 0) == (multiplier < 0) ? Long.MAX_VALUE : Long.MIN_VALUE;
        }
    }

    /** A running total of amounts, held at the end of the long range instead of wrapping. */
    public static long plus(long total, long amount) {
        long sum = total + amount;
        if (((total ^ sum) & (amount ^ sum)) < 0) return total < 0 ? Long.MIN_VALUE : Long.MAX_VALUE;
        return sum;
    }
}
