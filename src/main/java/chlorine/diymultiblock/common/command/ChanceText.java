package chlorine.diymultiblock.common.command;

/** Reads a chance typed as a fraction (0.25), a percentage (25) or with a percent sign (25%). */
final class ChanceText {

    private ChanceText() {}

    /** @return the chance in (0, 1] */
    static double parse(String text) {
        String trimmed = text.trim();
        boolean percent = trimmed.endsWith("%");
        if (percent) trimmed = trimmed.substring(0, trimmed.length() - 1)
            .trim();
        double value;
        try {
            value = Double.parseDouble(trimmed);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("not a chance: " + text);
        }
        // Above 1 can only be meant as a percentage; 1 itself stays 100%.
        if (percent || value > 1) value /= 100;
        if (!(value > 0 && value <= 1)) {
            throw new IllegalArgumentException("a chance is above 0 and at most 1 (100%): " + text);
        }
        return value;
    }
}
