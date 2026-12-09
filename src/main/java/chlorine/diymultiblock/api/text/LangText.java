package chlorine.diymultiblock.api.text;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

/**
 * Text kept as lang keys and arguments, so the side that shows it puts it into words.
 * <p>
 * A server that translated condition text itself sent its own language to every client.
 * Arguments are strings, numbers, or texts of their own; an item is named by the client.
 */
public final class LangText {

    /** Puts a text into words; the game's is {@code GameTranslator}. */
    public interface Translator {

        /** The translated, formatted key; an unknown key comes back as itself. */
        String translate(String key, Object... args);

        /** The display name of the item or block with this registry name. */
        String itemName(String id, int meta);
    }

    private enum Kind {
        KEY,
        LITERAL,
        CONCAT,
        ITEM
    }

    private final Kind kind;
    /** The key, the literal text, or the item's registry name. */
    private final String text;
    /** Arguments of a key, parts of a concat: String, Long, Double or LangText. */
    private final Object[] args;
    private final int meta;

    private LangText(Kind kind, String text, Object[] args, int meta) {
        this.kind = kind;
        this.text = text;
        this.args = args;
        this.meta = meta;
    }

    public static LangText key(String key, Object... args) {
        return new LangText(Kind.KEY, key, normalize(args), 0);
    }

    public static LangText literal(String text) {
        return new LangText(Kind.LITERAL, text, new Object[0], 0);
    }

    /** The parts one after another; a plain string is shown as written. */
    public static LangText concat(Object... parts) {
        return new LangText(Kind.CONCAT, "", normalize(parts), 0);
    }

    /** The name of an item or block, by registry name; meta -1 is read as 0. */
    public static LangText item(String id, int meta) {
        return new LangText(Kind.ITEM, id, new Object[0], Math.max(meta, 0));
    }

    /**
     * Text an author wrote: shown as written, or a lang key when it starts with {@code @}.
     * {@code @@} writes a single {@code @} literally.
     */
    public static LangText author(String description) {
        if (description.startsWith("@@")) return literal(description.substring(1));
        if (description.startsWith("@")) return key(description.substring(1));
        return literal(description);
    }

    public String resolve(Translator translator) {
        switch (kind) {
            case KEY:
                return translator.translate(text, resolvedArgs(translator));
            case CONCAT:
                StringBuilder out = new StringBuilder();
                for (Object part : resolvedArgs(translator)) out.append(part);
                return out.toString();
            case ITEM:
                return translator.itemName(text, meta);
            default:
                return text;
        }
    }

    private Object[] resolvedArgs(Translator translator) {
        Object[] out = args.clone();
        for (int i = 0; i < out.length; i++) {
            if (out[i] instanceof LangText nested) out[i] = nested.resolve(translator);
        }
        return out;
    }

    private static Object[] normalize(Object[] values) {
        Object[] out = new Object[values.length];
        for (int i = 0; i < values.length; i++) {
            Object value = values[i];
            if (value instanceof Byte || value instanceof Short || value instanceof Integer || value instanceof Long) {
                out[i] = ((Number) value).longValue();
            } else if (value instanceof Number number) {
                out[i] = number.doubleValue();
            } else if (value instanceof LangText) {
                out[i] = value;
            } else {
                out[i] = String.valueOf(value);
            }
        }
        return out;
    }

    // ---------------------------------------------------------------- wire form

    /** The form that goes over the network: JSON, or "" for no text. */
    public static String toWire(LangText text) {
        return text == null ? "" : text.toWire();
    }

    public String toWire() {
        return toJson().toString();
    }

    /** Reads {@link #toWire}; null for "" or null. */
    public static LangText fromWire(String wire) {
        if (wire == null || wire.isEmpty()) return null;
        return fromJson(
            new JsonParser().parse(wire)
                .getAsJsonObject());
    }

    private JsonObject toJson() {
        JsonObject json = new JsonObject();
        switch (kind) {
            case KEY:
                json.addProperty("k", text);
                if (args.length > 0) json.add("a", argsToJson());
                break;
            case CONCAT:
                json.add("c", argsToJson());
                break;
            case ITEM:
                json.addProperty("i", text);
                if (meta != 0) json.addProperty("m", meta);
                break;
            default:
                json.addProperty("t", text);
        }
        return json;
    }

    private JsonArray argsToJson() {
        JsonArray array = new JsonArray();
        for (Object arg : args) {
            if (arg instanceof LangText nested) array.add(nested.toJson());
            else if (arg instanceof Number number) array.add(new JsonPrimitive(number));
            else array.add(new JsonPrimitive((String) arg));
        }
        return array;
    }

    private static LangText fromJson(JsonObject json) {
        if (json.has("k")) return key(
            json.get("k")
                .getAsString(),
            argsFromJson(json.getAsJsonArray("a")));
        if (json.has("c")) return concat(argsFromJson(json.getAsJsonArray("c")));
        if (json.has("i")) return item(
            json.get("i")
                .getAsString(),
            json.has("m") ? json.get("m")
                .getAsInt() : 0);
        return literal(
            json.has("t") ? json.get("t")
                .getAsString() : "");
    }

    private static Object[] argsFromJson(JsonArray array) {
        if (array == null) return new Object[0];
        List<Object> out = new ArrayList<>();
        for (JsonElement element : array) {
            if (element.isJsonObject()) {
                out.add(fromJson(element.getAsJsonObject()));
                continue;
            }
            JsonPrimitive primitive = element.getAsJsonPrimitive();
            if (!primitive.isNumber()) {
                out.add(primitive.getAsString());
                continue;
            }
            String digits = primitive.getAsString();
            boolean integral = digits.indexOf('.') < 0 && digits.indexOf('e') < 0 && digits.indexOf('E') < 0;
            out.add(integral ? (Object) primitive.getAsLong() : (Object) primitive.getAsDouble());
        }
        return out.toArray();
    }

    // ---------------------------------------------------------------- value

    /** The arguments or parts, for tests and callers that look inside. */
    public List<Object> getArgs() {
        return Collections.unmodifiableList(Arrays.asList(args));
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof LangText that)) return false;
        return kind == that.kind && meta == that.meta && text.equals(that.text) && Arrays.equals(args, that.args);
    }

    @Override
    public int hashCode() {
        return Objects.hash(kind, text, meta, Arrays.hashCode(args));
    }

    @Override
    public String toString() {
        return toWire();
    }
}
