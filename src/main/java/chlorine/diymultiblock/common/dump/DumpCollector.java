package chlorine.diymultiblock.common.dump;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

import com.google.gson.JsonObject;

/** Gathers the rows of one dump file; a row that throws is counted and skipped, never fatal. */
public class DumpCollector {

    private final List<JsonObject> entries = new ArrayList<>();
    private final Consumer<String> warn;
    private int failures;

    public DumpCollector(Consumer<String> warn) {
        this.warn = warn;
    }

    /** Adds the row, or counts a failure when producing it throws. A null row is skipped silently. */
    public void attempt(String label, Callable<JsonObject> row) {
        try {
            JsonObject json = row.call();
            if (json != null) entries.add(json);
        } catch (Throwable t) {
            fail(label, t);
        }
    }

    /** Like {@link #attempt}, for a source that yields several rows; none are kept if it throws midway. */
    public void attemptAll(String label, Callable<List<JsonObject>> rows) {
        try {
            List<JsonObject> json = rows.call();
            for (JsonObject row : json) {
                if (row != null) entries.add(row);
            }
        } catch (Throwable t) {
            fail(label, t);
        }
    }

    public void fail(String label, Throwable t) {
        failures++;
        warn.accept(label + ": " + t);
    }

    public List<JsonObject> entries() {
        return entries;
    }

    public int failures() {
        return failures;
    }
}
