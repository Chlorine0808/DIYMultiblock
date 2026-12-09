package chlorine.diymultiblock.common.recipe;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

/**
 * Expands a recipe's {@code forEach} into one recipe per combination of its variables.
 * The ore dictionary comes in as a list of names, asked for only when a pattern or an ore reference needs it.
 */
public final class RecipeForEach {

    public static final String KEY = "forEach";
    public static final String EXCEPT = "except";
    public static final String OVERRIDES = "overrides";

    private static final Pattern NAME = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");
    private static final Pattern REFERENCE = Pattern.compile("\\{([A-Za-z_][A-Za-z0-9_]*)}");

    private RecipeForEach() {}

    /** A problem at a key path of the template, such as "inputs[0].ore". */
    public static final class Problem {

        public final String key;
        public final String message;

        Problem(String key, String message) {
            this.key = key;
            this.message = message;
        }

        @Override
        public String toString() {
            return key + ": " + message;
        }
    }

    public static final class Result {

        public final List<JsonObject> recipes = new ArrayList<>();
        /** Combinations left out because an ore name they build is not registered. */
        public final List<String> skipped = new ArrayList<>();
        public final List<Problem> errors = new ArrayList<>();
    }

    public static boolean has(JsonObject json) {
        return json.has("forEach");
    }

    public static Result expand(JsonObject template, Supplier<? extends Collection<String>> oreNames) {
        Result result = new Result();
        Ores ores = new Ores(oreNames);
        String baseName = template.has("registryName") ? template.get("registryName")
            .getAsString() : "recipe";

        Map<String, List<JsonPrimitive>> variables = readVariables(template.get("forEach"), ores, result.errors);
        if (!result.errors.isEmpty()) return result;

        JsonObject body = copy(template);
        body.remove(KEY);
        body.remove(EXCEPT);
        body.remove(OVERRIDES);
        checkReferences(body, "", variables.keySet(), result.errors);
        // A value the ore dictionary lacks is this pack's gap, not a typo; only written lists are checked
        boolean allWritten = template.get("forEach")
            .getAsJsonObject()
            .entrySet()
            .stream()
            .allMatch(
                e -> e.getValue()
                    .isJsonArray());
        List<KeyOverride> overrides = readOverrides(
            template.get("overrides"),
            allWritten ? variables : null,
            result.errors);
        for (KeyOverride override : overrides) {
            checkReferences(override.keys, OVERRIDES + "[" + override.index + "]", variables.keySet(), result.errors);
        }
        if (result.errors.stream()
            .anyMatch(p -> !p.key.endsWith(".for"))) {
            result.recipes.clear();
            return result;
        }
        Set<String> except = readExcept(template.get("except"));

        for (Map<String, JsonPrimitive> combination : combinations(variables)) {
            if (combination.values()
                .stream()
                .anyMatch(v -> except.contains(v.getAsString()))) continue;

            List<String> builtOres = new ArrayList<>();
            JsonObject recipe = (JsonObject) substitute(body, null, combination, builtOres);
            for (KeyOverride override : overrides) {
                if (!override.applies(combination)) continue;
                for (Map.Entry<String, JsonElement> e : override.keys.entrySet()) {
                    recipe.add(e.getKey(), substitute(e.getValue(), e.getKey(), combination, builtOres));
                }
            }
            String suffix = suffix(combination);
            List<String> missing = new ArrayList<>();
            for (String ore : builtOres) {
                // An output takes "a|b": the first name that has an item
                if (Arrays.stream(ore.split("\\|"))
                    .noneMatch(ores.names()::contains)) missing.add(ore);
            }
            if (!missing.isEmpty()) {
                result.skipped
                    .add(baseName + "_" + suffix + ": " + String.join(", ", missing) + " is not in the ore dictionary");
                continue;
            }
            recipe.addProperty("registryName", baseName + "_" + suffix);
            result.recipes.add(recipe);
        }
        return result;
    }

    private static Map<String, List<JsonPrimitive>> readVariables(JsonElement spec, Ores ores, List<Problem> errors) {
        Map<String, List<JsonPrimitive>> variables = new LinkedHashMap<>();
        if (spec == null || !spec.isJsonObject()
            || spec.getAsJsonObject()
                .entrySet()
                .isEmpty()) {
            errors.add(new Problem(KEY, "forEach takes an object of variables, such as { \"m\": \"ingot*\" }"));
            return variables;
        }
        for (Map.Entry<String, JsonElement> e : spec.getAsJsonObject()
            .entrySet()) {
            String key = KEY + "." + e.getKey();
            if (!NAME.matcher(e.getKey())
                .matches()) {
                errors.add(new Problem(key, "a variable name is letters, digits and _, not starting with a digit"));
                continue;
            }
            List<JsonPrimitive> values = readValues(e.getValue(), ores, key, errors);
            if (values != null) variables.put(e.getKey(), values);
        }
        return variables;
    }

    private static List<JsonPrimitive> readValues(JsonElement spec, Ores ores, String key, List<Problem> errors) {
        List<JsonPrimitive> values = new ArrayList<>();
        if (spec.isJsonArray()) {
            for (JsonElement v : spec.getAsJsonArray()) {
                if (!v.isJsonPrimitive()) {
                    errors.add(new Problem(key, "a list holds names or numbers"));
                    return null;
                }
                values.add(v.getAsJsonPrimitive());
            }
            return values;
        }
        if (spec.isJsonPrimitive() && spec.getAsJsonPrimitive()
            .isString()) {
            Pattern glob = glob(spec.getAsString());
            for (String name : ores.names()) {
                if (glob.matcher(name)
                    .matches()) values.add(new JsonPrimitive(name));
            }
            return values;
        }
        if (spec.isJsonObject() && spec.getAsJsonObject()
            .has("material")) {
            String pattern = spec.getAsJsonObject()
                .get("material")
                .getAsString();
            int star = pattern.indexOf('*');
            if (star < 0 || star != pattern.lastIndexOf('*')) {
                errors.add(new Problem(key, "a material pattern has exactly one *, such as \"ingot*\""));
                return null;
            }
            String head = pattern.substring(0, star);
            String tail = pattern.substring(star + 1);
            for (String name : ores.names()) {
                if (name.length() > head.length() + tail.length() && name.startsWith(head) && name.endsWith(tail)) {
                    values.add(new JsonPrimitive(name.substring(head.length(), name.length() - tail.length())));
                }
            }
            return values;
        }
        errors.add(new Problem(key, "a variable takes an ore name pattern, { \"material\": pattern } or a list"));
        return null;
    }

    private static Pattern glob(String pattern) {
        List<String> parts = new ArrayList<>();
        for (String part : pattern.split("\\*", -1)) parts.add(Pattern.quote(part));
        return Pattern.compile(String.join(".*", parts));
    }

    private static final class KeyOverride {

        final int index;
        final Set<String> values;
        final JsonObject keys;

        KeyOverride(int index, Set<String> values, JsonObject keys) {
            this.index = index;
            this.values = values;
            this.keys = keys;
        }

        boolean applies(Map<String, JsonPrimitive> combination) {
            return combination.values()
                .stream()
                .anyMatch(v -> values.contains(v.getAsString()));
        }
    }

    /** @param variables null when a variable runs over the ore dictionary, so a "for" value is not checked */
    private static List<KeyOverride> readOverrides(JsonElement spec, Map<String, List<JsonPrimitive>> variables,
        List<Problem> errors) {
        List<KeyOverride> overrides = new ArrayList<>();
        if (spec == null) return overrides;
        Set<String> known = null;
        if (variables != null) {
            known = new HashSet<>();
            for (List<JsonPrimitive> values : variables.values()) {
                for (JsonPrimitive v : values) known.add(v.getAsString());
            }
        }
        if (spec.isJsonObject()) {
            int index = 0;
            for (Map.Entry<String, JsonElement> e : spec.getAsJsonObject()
                .entrySet()) {
                String key = OVERRIDES + "." + e.getKey();
                if (!e.getValue()
                    .isJsonObject()) {
                    errors.add(new Problem(key, "an override is an object of keys to replace"));
                    continue;
                }
                Set<String> values = new HashSet<>();
                values.add(e.getKey());
                checkKnown(values, known, key + ".for", errors);
                overrides.add(
                    new KeyOverride(
                        index++,
                        values,
                        e.getValue()
                            .getAsJsonObject()));
            }
            return overrides;
        }
        if (!spec.isJsonArray()) {
            errors.add(new Problem(OVERRIDES, "overrides is a list of { \"for\": [...], keys to replace }"));
            return overrides;
        }
        JsonArray array = spec.getAsJsonArray();
        for (int i = 0; i < array.size(); i++) {
            String key = OVERRIDES + "[" + i + "]";
            JsonElement entry = array.get(i);
            if (!entry.isJsonObject() || !entry.getAsJsonObject()
                .has("for")) {
                errors.add(new Problem(key, "an override needs \"for\", the values it applies to"));
                continue;
            }
            JsonObject keys = copy(entry.getAsJsonObject());
            Set<String> values = texts(keys.remove("for"));
            checkKnown(values, known, key + ".for", errors);
            overrides.add(new KeyOverride(i, values, keys));
        }
        return overrides;
    }

    /** @param known null when the values come from the ore dictionary and cannot be checked */
    private static void checkKnown(Set<String> values, Set<String> known, String key, List<Problem> errors) {
        if (known == null) return;
        for (String value : values) {
            if (!known.contains(value)) {
                errors.add(new Problem(key, value + " is not a value of any variable in forEach"));
            }
        }
    }

    private static Set<String> readExcept(JsonElement spec) {
        return spec == null ? new HashSet<>() : texts(spec);
    }

    private static Set<String> texts(JsonElement element) {
        Set<String> texts = new HashSet<>();
        if (element.isJsonArray()) {
            for (JsonElement e : element.getAsJsonArray()) {
                if (e.isJsonPrimitive()) texts.add(e.getAsString());
            }
        } else if (element.isJsonPrimitive()) {
            texts.add(element.getAsString());
        }
        return texts;
    }

    private static List<Map<String, JsonPrimitive>> combinations(Map<String, List<JsonPrimitive>> variables) {
        List<Map<String, JsonPrimitive>> combinations = new ArrayList<>();
        combinations.add(new LinkedHashMap<>());
        for (Map.Entry<String, List<JsonPrimitive>> variable : variables.entrySet()) {
            List<Map<String, JsonPrimitive>> next = new ArrayList<>();
            for (Map<String, JsonPrimitive> partial : combinations) {
                for (JsonPrimitive value : variable.getValue()) {
                    Map<String, JsonPrimitive> combination = new LinkedHashMap<>(partial);
                    combination.put(variable.getKey(), value);
                    next.add(combination);
                }
            }
            combinations = next;
        }
        return combinations;
    }

    private static String suffix(Map<String, JsonPrimitive> combination) {
        List<String> parts = new ArrayList<>();
        for (JsonPrimitive value : combination.values()) {
            parts.add(
                value.getAsString()
                    .toLowerCase()
                    .replaceAll("\\s+", "_")
                    .replaceAll("[^\\p{L}\\p{N}_]", ""));
        }
        return String.join("_", parts);
    }

    private static void checkReferences(JsonElement element, String path, Set<String> variables, List<Problem> errors) {
        if (element.isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : element.getAsJsonObject()
                .entrySet()) {
                checkReferences(e.getValue(), path.isEmpty() ? e.getKey() : path + "." + e.getKey(), variables, errors);
            }
        } else if (element.isJsonArray()) {
            JsonArray array = element.getAsJsonArray();
            for (int i = 0; i < array.size(); i++) {
                checkReferences(array.get(i), path + "[" + i + "]", variables, errors);
            }
        } else if (element.isJsonPrimitive() && element.getAsJsonPrimitive()
            .isString()) {
                Matcher m = REFERENCE.matcher(element.getAsString());
                while (m.find()) {
                    if (!variables.contains(m.group(1))) {
                        errors.add(
                            new Problem(
                                path,
                                m.group() + " is not a variable of forEach (" + String.join(", ", variables) + ")"));
                    }
                }
            }
    }

    /** A copy with every reference replaced; ore names built from a reference are added to {@code builtOres}. */
    private static JsonElement substitute(JsonElement element, String key, Map<String, JsonPrimitive> values,
        List<String> builtOres) {
        if (element.isJsonObject()) {
            JsonObject out = new JsonObject();
            for (Map.Entry<String, JsonElement> e : element.getAsJsonObject()
                .entrySet()) {
                out.add(e.getKey(), substitute(e.getValue(), e.getKey(), values, builtOres));
            }
            return out;
        }
        if (element.isJsonArray()) {
            JsonArray out = new JsonArray();
            for (JsonElement e : element.getAsJsonArray()) out.add(substitute(e, null, values, builtOres));
            return out;
        }
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive()
            .isString()) return copy(element);
        String text = element.getAsString();
        Matcher whole = REFERENCE.matcher(text);
        if (whole.matches()) {
            JsonPrimitive value = values.get(whole.group(1));
            if (value.isNumber()) return value;
        }
        Matcher m = REFERENCE.matcher(text);
        if (!m.find()) return copy(element);
        StringBuffer out = new StringBuffer();
        do {
            m.appendReplacement(
                out,
                Matcher.quoteReplacement(
                    values.get(m.group(1))
                        .getAsString()));
        } while (m.find());
        m.appendTail(out);
        if ("ore".equals(key)) builtOres.add(out.toString());
        return new JsonPrimitive(out.toString());
    }

    private static JsonObject copy(JsonObject object) {
        return copy((JsonElement) object).getAsJsonObject();
    }

    private static JsonElement copy(JsonElement element) {
        return new JsonParser().parse(element.toString());
    }

    /** The ore names, read once and sorted, on first use. */
    private static final class Ores {

        private final Supplier<? extends Collection<String>> source;
        private Set<String> names;

        Ores(Supplier<? extends Collection<String>> source) {
            this.source = source;
        }

        Set<String> names() {
            if (names == null) names = new TreeSet<>(source.get());
            return names;
        }
    }
}
