package chlorine.diymultiblock.common.dump;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;

class DumpCollectorTest {

    private final List<String> warnings = new ArrayList<>();
    private final DumpCollector collector = new DumpCollector(warnings::add);

    @Test
    void aThrowingRowIsCountedAndTheRestKept() {
        collector.attempt("ok", JsonObject::new);
        collector.attempt("bad", () -> { throw new IllegalStateException("boom"); });
        collector.attempt("ok2", JsonObject::new);
        assertEquals(
            2,
            collector.entries()
                .size());
        assertEquals(1, collector.failures());
        assertEquals(1, warnings.size());
    }

    @Test
    void errorsAreCaughtToo() {
        collector.attempt("linkage", () -> { throw new NoClassDefFoundError("x"); });
        assertEquals(1, collector.failures());
    }

    @Test
    void aNullRowIsSkippedWithoutAFailure() {
        collector.attempt("none", () -> null);
        assertEquals(0, collector.failures());
        assertEquals(
            0,
            collector.entries()
                .size());
    }

    @Test
    void aSourceThatThrowsMidwayKeepsNoneOfItsRows() {
        collector.attemptAll("many", () -> { throw new RuntimeException("x"); });
        collector.attemptAll("fine", () -> Arrays.asList(new JsonObject(), new JsonObject()));
        assertEquals(
            2,
            collector.entries()
                .size());
        assertEquals(1, collector.failures());
    }
}
