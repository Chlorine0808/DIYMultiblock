package chlorine.diymultiblock.client.nei;

/** The scale of the corner badge and the catalyst mark on a NEI slot (NR-6, NR-11). */
final class NeiBadgeScale {

    static final float SMALL = 0.5f;
    /** About 2 pt taller than {@link #SMALL}. */
    static final float BADGE = 0.75f;

    private NeiBadgeScale() {}

    /**
     * The largest scale up to {@link #BADGE} that keeps the text in {@code room} pixels, never below {@link #SMALL}.
     */
    static float fitted(int textWidth, int room) {
        if (textWidth <= 0) return BADGE;
        return Math.max(SMALL, Math.min(BADGE, (float) room / textWidth));
    }
}
