package chlorine.diymultiblock.client.render;

import java.awt.Color;

/** Picks the colour a gas canister's contents are drawn in. */
public final class GasColor {

    /** No colour found. */
    public static final int NONE = -1;

    private static final int WHITE = 0xFFFFFF;

    private GasColor() {}

    /**
     * @param fluidColor the gas's fluid colour, white when it has no fluid (Fluid's default colour)
     * @param iconColor  the icon's average colour, or {@link #NONE}
     */
    public static int pick(int fluidColor, int iconColor, String name) {
        if ((fluidColor & WHITE) != WHITE) return fluidColor & WHITE;
        if (iconColor != NONE) return iconColor;
        return fromName(name);
    }

    /** The average RGB of the ARGB pixels that are not fully transparent, or {@link #NONE}. */
    public static int average(int[] argb) {
        long r = 0, g = 0, b = 0;
        int n = 0;
        for (int p : argb) {
            if ((p >>> 24) == 0) continue;
            r += (p >> 16) & 0xFF;
            g += (p >> 8) & 0xFF;
            b += p & 0xFF;
            n++;
        }
        if (n == 0) return NONE;
        return (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
    }

    /** A bright colour made up from the name, the same every time. */
    public static int fromName(String name) {
        float hue = (name.hashCode() & 0xFFFF) / 65536f;
        return Color.HSBtoRGB(hue, 0.55f, 0.95f) & WHITE;
    }
}
