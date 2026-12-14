package chlorine.diymultiblock.structure;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import chlorine.diymultiblock.util.Logger;
import chlorine.diymultiblock.util.ShownPath;

/**
 * Collector that gathers and reports structure-system errors.
 */
public class StructureErrorCollector {

    private static StructureErrorCollector INSTANCE;

    private final List<StructureException> errors = new ArrayList<>();
    private File configDir;

    private StructureErrorCollector() {}

    public static StructureErrorCollector getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new StructureErrorCollector();
        }
        return INSTANCE;
    }

    /**
     * Configure the directory where error files are written.
     */
    public void setConfigDir(File configDir) {
        this.configDir = configDir;
    }

    /**
     * Collect an error instance.
     */
    public void collect(StructureException e) {
        errors.add(e);
        Logger.error("[Structure] " + e.getFormattedMessage());

        // Log the underlying cause when present
        if (e.getCause() != null) {
            Logger.error(
                "Caused by: " + e.getCause()
                    .getMessage());
        }
    }

    /**
     * Collect an error from basic fields (lightweight helper).
     */
    public void collect(StructureException.ErrorType type, String fileName, String message) {
        collect(new StructureException(type, fileName, message));
    }

    /**
     * Whether any errors have been recorded.
     */
    public boolean hasErrors() {
        return !errors.isEmpty();
    }

    /**
     * Return the total error count.
     */
    public int getErrorCount() {
        return errors.size();
    }

    /**
     * Get a copy of the error list.
     */
    public List<StructureException> getErrors() {
        return new ArrayList<>(errors);
    }

    /**
     * Clear all recorded errors.
     */
    public void clear() {
        errors.clear();

        // Remove the persisted error file
        if (configDir != null) {
            File errorsFile = new File(configDir, "structures/errors.txt");
            if (errorsFile.exists()) {
                errorsFile.delete();
            }
        }
    }

    /**
     * Write errors to disk.
     */
    public void writeToFile() {
        if (errors.isEmpty() || configDir == null) return;

        File errorsFile = new File(configDir, "structures/errors.txt");
        try (PrintWriter writer = new PrintWriter(
            new OutputStreamWriter(new FileOutputStream(errorsFile), StandardCharsets.UTF_8))) {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

            writer.println("=== DIY Multiblock! Structure Errors ===");
            writer.println("Generated: " + sdf.format(new Date()));
            writer.println("Error count: " + errors.size());
            writer.println();
            writer.println("--- Error Details ---");
            writer.println();

            for (int i = 0; i < errors.size(); i++) {
                StructureException e = errors.get(i);
                writer.println((i + 1) + ". " + e.getFormattedMessage());

                // File information
                if (e.getFileName() != null) {
                    writer.println("   File: " + e.getFileName());
                }
                if (e.getEntryName() != null) {
                    writer.println("   Entry: " + e.getEntryName());
                }

                // Cause
                if (e.getCause() != null) {
                    writer.println(
                        "   Cause: " + e.getCause()
                            .getClass()
                            .getSimpleName()
                            + " - "
                            + e.getCause()
                                .getMessage());
                }

                writer.println();
            }

            writer.println("--- How to Fix ---");
            writer.println("1. Check the JSON syntax in the affected files");
            writer.println("2. Ensure all required fields are present");
            writer.println("3. Verify block IDs are correct (format: mod:block:meta)");
            writer.println();
            writer.println("Config location: " + ShownPath.forLog(new File(configDir, "structures")) + "/");

            Logger.warn("Wrote " + errors.size() + " error(s) to: " + errorsFile.getName());
        } catch (IOException e) {
            Logger.error("Failed to write errors file", e);
        }
    }

    /**
     * Build a human-readable error summary.
     */
    public String getSummary() {
        if (errors.isEmpty()) return "No errors";

        StringBuilder sb = new StringBuilder();
        sb.append(errors.size())
            .append(" error(s): ");

        // Count by error type
        int[] counts = new int[StructureException.ErrorType.values().length];
        for (StructureException e : errors) {
            counts[e.getType()
                .ordinal()]++;
        }

        boolean first = true;
        for (StructureException.ErrorType type : StructureException.ErrorType.values()) {
            int count = counts[type.ordinal()];
            if (count > 0) {
                if (!first) sb.append(", ");
                sb.append(type.name())
                    .append("=")
                    .append(count);
                first = false;
            }
        }

        return sb.toString();
    }
}
