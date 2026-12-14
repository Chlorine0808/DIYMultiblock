package chlorine.diymultiblock.common.scan;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import chlorine.diymultiblock.api.recipe.expression.EvaluationValue;

/** What the environment scanner shows and saves: {@code name = value} for each world property. */
public final class EnvironmentReport {

    static final String SEPARATOR = "   ";

    private EnvironmentReport() {}

    /** A number as an expression takes it back: no trailing zeros, at most 3 decimals; a boolean as 1 or 0. */
    static String format(EvaluationValue value) {
        BigDecimal number = BigDecimal.valueOf(value.asDouble())
            .setScale(3, RoundingMode.HALF_UP)
            .stripTrailingZeros();
        return number.scale() < 0 ? number.setScale(0)
            .toPlainString() : number.toPlainString();
    }

    public static List<String> entries(List<String> names, Function<String, EvaluationValue> valueOf) {
        List<String> out = new ArrayList<>();
        for (String name : names) out.add(name + " = " + format(valueOf.apply(name)));
        return out;
    }

    /** Several entries a line, so the list fits on the chat screen; one too wide stands alone. */
    public static List<String> pack(List<String> entries, int width) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String entry : entries) {
            if (line.length() > 0 && line.length() + SEPARATOR.length() + entry.length() > width) {
                lines.add(line.toString());
                line.setLength(0);
            }
            if (line.length() > 0) line.append(SEPARATOR);
            line.append(entry);
        }
        if (line.length() > 0) lines.add(line.toString());
        return lines;
    }

    /** Writes the entries, one a line, to the first free {@code environment_<n>.txt}. */
    public static File save(File dir, List<String> entries) throws IOException {
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Cannot create " + dir.getName());
        File file;
        for (int n = 1;; n++) {
            file = new File(dir, "environment_" + n + ".txt");
            if (!file.exists()) break;
        }
        Files.write(file.toPath(), entries, StandardCharsets.UTF_8);
        return file;
    }
}
