package chlorine.diymultiblock.common.scan;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import chlorine.diymultiblock.api.recipe.expression.EvaluationValue;

// What the environment scanner writes, apart from the world it reads: each value in a form an
// expression takes back, packed into chat lines, and the same entries in a file on request.
class EnvironmentReportTest {

    @TempDir
    Path dir;

    @Test
    void valuesAreWrittenTheWayAnExpressionTakesThem() {
        assertEquals("3", EnvironmentReport.format(new EvaluationValue(3.0)));
        assertEquals("-64", EnvironmentReport.format(new EvaluationValue(-64.0)));
        assertEquals("0.8", EnvironmentReport.format(new EvaluationValue(0.8f)));
        assertEquals("0.333", EnvironmentReport.format(new EvaluationValue(1.0 / 3)));
        assertEquals("1", EnvironmentReport.format(EvaluationValue.TRUE));
        assertEquals("0", EnvironmentReport.format(EvaluationValue.FALSE));
    }

    @Test
    void eachNameIsPairedWithItsValueInOrder() {
        List<String> entries = EnvironmentReport.entries(
            Arrays.asList("dimension", "is_raining", "temp"),
            name -> name.equals("temp") ? new EvaluationValue(0.8) : EvaluationValue.ZERO);

        assertEquals(Arrays.asList("dimension = 0", "is_raining = 0", "temp = 0.8"), entries);
    }

    @Test
    void entriesArePackedIntoLinesNoWiderThanAsked() {
        List<String> lines = EnvironmentReport
            .pack(Arrays.asList("day = 3", "dimension = 0", "humidity = 0.4", "a_very_long_name_here = 12345"), 30);

        assertEquals(
            Arrays.asList("day = 3   dimension = 0", "humidity = 0.4", "a_very_long_name_here = 12345"),
            lines);
    }

    @Test
    void savingWritesOneEntryALineAndCountsUp() throws IOException {
        File folder = dir.toFile();
        List<String> entries = Arrays.asList("day = 3", "temp = 0.8");

        File first = EnvironmentReport.save(folder, entries);
        File second = EnvironmentReport.save(folder, entries);

        assertEquals("environment_1.txt", first.getName());
        assertEquals("environment_2.txt", second.getName());
        assertEquals(entries, Files.readAllLines(first.toPath(), StandardCharsets.UTF_8));
    }
}
