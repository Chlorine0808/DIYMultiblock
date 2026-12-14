package chlorine.diymultiblock.structure;

/**
 * Custom exception representing structure configuration errors.
 */
public class StructureException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final ErrorType type;
    private final String fileName;
    private final String entryName;
    // Where the editor should mark the error; set by loaders that know more than fileName/entryName say.
    private String locationFile;
    private String locationObject;
    private String locationKey;

    /**
     * Error categories.
     */
    public enum ErrorType {

        FILE_NOT_FOUND("File not found"),
        PARSE_ERROR("JSON parse error"),
        INVALID_FORMAT("Invalid format"),
        MISSING_FIELD("Required field missing"),
        INVALID_BLOCK("Invalid block specification"),
        EMPTY_STRUCTURE("Empty structure definition"),
        LOAD_FAILED("Load failed"),
        WRITE_FAILED("Write failed"),
        VALIDATION_ERROR("Validation error"),
        UNKNOWN("Unknown error");

        private final String description;

        ErrorType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * Base constructor.
     */
    public StructureException(ErrorType type, String message) {
        super(message);
        this.type = type;
        this.fileName = null;
        this.entryName = null;
    }

    /**
     * Constructor with file context.
     */
    public StructureException(ErrorType type, String fileName, String message) {
        super(message);
        this.type = type;
        this.fileName = fileName;
        this.entryName = null;
    }

    /**
     * Constructor with file and entry context.
     */
    public StructureException(ErrorType type, String fileName, String entryName, String message) {
        super(message);
        this.type = type;
        this.fileName = fileName;
        this.entryName = entryName;
    }

    /**
     * Constructor with a cause.
     */
    public StructureException(ErrorType type, String message, Throwable cause) {
        super(message, cause);
        this.type = type;
        this.fileName = null;
        this.entryName = null;
    }

    /**
     * Constructor with full context and a cause.
     */
    public StructureException(ErrorType type, String fileName, String entryName, String message, Throwable cause) {
        super(message, cause);
        this.type = type;
        this.fileName = fileName;
        this.entryName = entryName;
    }

    public ErrorType getType() {
        return type;
    }

    public String getFileName() {
        return fileName;
    }

    public String getEntryName() {
        return entryName;
    }

    /** Records where the error is for the editor: the file relative to the config root, the object and the key. */
    public StructureException at(String file, String object, String key) {
        this.locationFile = file;
        this.locationObject = object;
        this.locationKey = key;
        return this;
    }

    /** Records the JSON key the error is about, keeping any file and object already set. */
    public StructureException withKey(String key) {
        this.locationKey = key;
        return this;
    }

    /** The file relative to the config root, or null when the loader did not say. */
    public String getLocationFile() {
        return locationFile;
    }

    /** The object (structure or pattern name) the error is in, falling back to the entry name. */
    public String getLocationObject() {
        return locationObject != null ? locationObject : entryName;
    }

    public String getLocationKey() {
        return locationKey;
    }

    /**
     * Build a formatted error message.
     */
    public String getFormattedMessage() {
        StringBuilder sb = new StringBuilder();
        sb.append("[")
            .append(type.name())
            .append("] ");

        if (fileName != null) {
            sb.append(fileName);
            if (entryName != null) {
                sb.append(" > ")
                    .append(entryName);
            }
            sb.append(": ");
        }

        sb.append(getMessage());
        return sb.toString();
    }

    // ===== Factory methods =====

    public static StructureException fileNotFound(String fileName) {
        return new StructureException(ErrorType.FILE_NOT_FOUND, fileName, "Structure file not found: " + fileName);
    }

    public static StructureException parseError(String fileName, String detail) {
        return new StructureException(ErrorType.PARSE_ERROR, fileName, "Failed to parse: " + detail);
    }

    public static StructureException parseError(String fileName, String detail, Throwable cause) {
        return new StructureException(ErrorType.PARSE_ERROR, fileName, null, "Failed to parse: " + detail, cause);
    }

    public static StructureException invalidFormat(String fileName, String detail) {
        return new StructureException(ErrorType.INVALID_FORMAT, fileName, "Invalid format: " + detail);
    }

    public static StructureException missingField(String fileName, String entryName, String fieldName) {
        return new StructureException(
            ErrorType.MISSING_FIELD,
            fileName,
            entryName,
            "Missing required field: " + fieldName);
    }

    public static StructureException invalidBlock(String fileName, String entryName, String blockId) {
        return new StructureException(ErrorType.INVALID_BLOCK, fileName, entryName, "Invalid block ID: " + blockId);
    }

    public static StructureException emptyStructure(String fileName, String entryName) {
        return new StructureException(
            ErrorType.EMPTY_STRUCTURE,
            fileName,
            entryName,
            "Structure has no layers defined");
    }

    public static StructureException loadFailed(String fileName, Throwable cause) {
        return new StructureException(ErrorType.LOAD_FAILED, fileName, null, "Failed to load structure file", cause);
    }
}
