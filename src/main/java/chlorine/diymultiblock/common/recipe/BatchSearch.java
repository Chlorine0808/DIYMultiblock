package chlorine.diymultiblock.common.recipe;

import java.util.function.IntPredicate;

/**
 * Finds the batch a recipe starts with.
 * <p>
 * Trying batchMax, batchMax - 1, ... one at a time hung the server for a structure whose batchMax
 * was in the billions while its inputs covered one run. Every input asks for amount x batch and
 * every block or structure check for count x batch, so a batch that fits means every smaller one
 * fits too; that is what makes bisecting give the same answer.
 */
final class BatchSearch {

    private BatchSearch() {}

    /**
     * @param fits whether a batch of that size has its inputs and outputs; must hold for every
     *             batch below one it holds for
     * @return the largest batch in {@code [min, max]} that fits, or -1 when none does
     */
    static int largest(int min, int max, IntPredicate fits) {
        if (min > max || !fits.test(min)) return -1;
        int low = min; // fits
        int high = max; // the answer is in [low, high]
        while (low < high) {
            int mid = low + (int) (((long) high - low + 1) / 2);
            if (fits.test(mid)) low = mid;
            else high = mid - 1;
        }
        return low;
    }
}
