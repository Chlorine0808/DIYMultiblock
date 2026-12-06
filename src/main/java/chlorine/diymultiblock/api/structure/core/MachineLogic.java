package chlorine.diymultiblock.api.structure.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.modular.PortColor;
import chlorine.diymultiblock.api.recipe.core.MachineVariables;
import chlorine.diymultiblock.api.recipe.expression.ExpressionsParser;
import chlorine.diymultiblock.api.recipe.expression.IExpression;
import chlorine.diymultiblock.api.recipe.expression.VariableActions;
import chlorine.diymultiblock.api.recipe.expression.VariableAssignment;

/**
 * A structure's {@code variables}, {@code periodic} and {@code redstoneOutputs}.
 * <p>
 * Kept as one value so {@link StructureEntry} grows by one argument, not three. A bad line is
 * dropped and reported rather than failing the whole structure.
 */
public final class MachineLogic {

    private static final String[] KEYS = { "variables", "periodic", "redstoneOutputs" };

    public static final int DEFAULT_INTERVAL = 20;
    public static final int MIN_INTERVAL = 2;

    public static final MachineLogic NONE = new MachineLogic(
        Collections.emptyMap(),
        Collections.emptyList(),
        Collections.emptyList(),
        new JsonObject());

    /** One {@code periodic} entry. */
    public static final class Periodic {

        private final int interval;
        private final List<VariableAssignment> actions;

        Periodic(int interval, List<VariableAssignment> actions) {
            this.interval = interval;
            this.actions = actions;
        }

        public int getInterval() {
            return interval;
        }

        public List<VariableAssignment> getActions() {
            return actions;
        }
    }

    private final Map<String, Double> variables;
    private final List<Periodic> periodic;
    private final List<RedstoneOutputRule> redstoneOutputs;
    /** The three keys as written, for {@link #writeTo}. */
    private final JsonObject source;

    private MachineLogic(Map<String, Double> variables, List<Periodic> periodic,
        List<RedstoneOutputRule> redstoneOutputs, JsonObject source) {
        this.variables = variables;
        this.periodic = periodic;
        this.redstoneOutputs = redstoneOutputs;
        this.source = source;
    }

    public Map<String, Double> getVariables() {
        return variables;
    }

    public List<Periodic> getPeriodic() {
        return periodic;
    }

    public List<RedstoneOutputRule> getRedstoneOutputs() {
        return redstoneOutputs;
    }

    public boolean isEmpty() {
        return variables.isEmpty() && periodic.isEmpty() && redstoneOutputs.isEmpty();
    }

    /** Puts the three keys back as they were written. */
    public void writeTo(JsonObject json) {
        for (Map.Entry<String, JsonElement> entry : source.entrySet()) {
            json.add(entry.getKey(), entry.getValue());
        }
    }

    public static MachineLogic fromJson(JsonObject json, Consumer<String> warn) {
        // Literal keys, not the constants: DocumentedJsonKeyTest finds the keys a parser reads by them.
        if (!json.has("variables") && !json.has("periodic") && !json.has("redstoneOutputs")) return NONE;

        JsonObject source = new JsonObject();
        for (String key : KEYS) {
            if (json.has(key)) source.add(key, json.get(key));
        }
        return new MachineLogic(
            readVariables(json.get("variables"), warn),
            readPeriodic(json.get("periodic"), warn),
            readRedstoneOutputs(json.get("redstoneOutputs"), warn),
            source);
    }

    private static Map<String, Double> readVariables(JsonElement element, Consumer<String> warn) {
        if (element == null) return Collections.emptyMap();
        if (!element.isJsonObject()) {
            warn.accept("\"variables\" must be an object of name to initial value");
            return Collections.emptyMap();
        }
        Map<String, Double> variables = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject()
            .entrySet()) {
            String name = entry.getKey();
            JsonElement value = entry.getValue();
            if (!MachineVariables.isValidName(name)) {
                warn.accept(
                    "\"variables\": '" + name
                        + "' is not a valid name (lowercase letters, digits and '_', starting with a letter)");
            } else if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive()
                .isNumber()) {
                    warn.accept("\"variables\": the initial value of '" + name + "' must be a number");
                } else {
                    variables.put(name, value.getAsDouble());
                }
        }
        return Collections.unmodifiableMap(variables);
    }

    private static List<Periodic> readPeriodic(JsonElement element, Consumer<String> warn) {
        if (element == null) return Collections.emptyList();
        List<JsonElement> entries = new ArrayList<>();
        if (element.isJsonArray()) {
            for (JsonElement e : element.getAsJsonArray()) entries.add(e);
        } else {
            entries.add(element);
        }

        List<Periodic> periodic = new ArrayList<>();
        for (JsonElement e : entries) {
            if (!e.isJsonObject()) {
                warn.accept("\"periodic\": each entry must be an object with \"actions\"");
                continue;
            }
            JsonObject obj = e.getAsJsonObject();
            int interval = obj.has("interval") ? obj.get("interval")
                .getAsInt() : DEFAULT_INTERVAL;
            if (interval < MIN_INTERVAL) {
                warn.accept(
                    "\"periodic\": interval " + interval
                        + " is below "
                        + MIN_INTERVAL
                        + "; raised to "
                        + MIN_INTERVAL
                        + " (variables are never assigned every tick)");
                interval = MIN_INTERVAL;
            }
            List<VariableAssignment> actions = VariableActions.parse(obj.get("actions"), "\"periodic\"", warn);
            if (!actions.isEmpty()) periodic.add(new Periodic(interval, actions));
        }
        return Collections.unmodifiableList(periodic);
    }

    private static List<RedstoneOutputRule> readRedstoneOutputs(JsonElement element, Consumer<String> warn) {
        if (element == null) return Collections.emptyList();
        if (!element.isJsonArray()) {
            warn.accept("\"redstoneOutputs\" must be an array");
            return Collections.emptyList();
        }
        List<RedstoneOutputRule> rules = new ArrayList<>();
        for (JsonElement e : element.getAsJsonArray()) {
            if (!e.isJsonObject() || !e.getAsJsonObject()
                .has("signal")) {
                warn.accept("\"redstoneOutputs\": each entry needs a \"signal\"");
                continue;
            }
            JsonObject obj = e.getAsJsonObject();
            IExpression signal;
            try {
                signal = ExpressionsParser.parse(obj.get("signal"));
            } catch (RuntimeException ex) {
                warn.accept("\"redstoneOutputs\": signal " + obj.get("signal") + " does not parse: " + ex.getMessage());
                continue;
            }
            Integer index = obj.has("index") ? obj.get("index")
                .getAsInt() : null;
            PortColor color = null;
            if (obj.has("color")) {
                String name = obj.get("color")
                    .getAsString();
                color = PortColor.fromName(name.toUpperCase(Locale.ROOT));
                if (color == PortColor.NONE) {
                    warn.accept("\"redstoneOutputs\": unknown color '" + name + "'");
                    continue;
                }
            }
            boolean strong = obj.has("strong") && obj.get("strong")
                .getAsBoolean();
            rules.add(new RedstoneOutputRule(signal, index, color, strong));
        }
        return Collections.unmodifiableList(rules);
    }
}
