package chlorine.diymultiblock.api.condition;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.text.LangText;

/**
 * Logical NAND operator for conditions.
 * Returns false if all conditions are met, true otherwise.
 */
public class OpNand implements ICondition {

    private final List<ICondition> children;

    public OpNand(List<ICondition> children) {
        this.children = children;
    }

    @Override
    public boolean isMet(ConditionContext context) {
        for (ICondition child : children) {
            if (!child.isMet(context)) {
                return true; // If any is false, NAND is true
            }
        }
        return false; // All are true, NAND is false
    }

    @Override
    public LangText describe() {
        return LogicDescription.call("nand", children);
    }

    @Override
    public void write(JsonObject json) {
        json.addProperty("type", "nand");
        JsonArray array = new JsonArray();
        for (ICondition child : children) {
            JsonObject childJson = new JsonObject();
            child.write(childJson);
            array.add(childJson);
        }
        json.add("conditions", array);
    }

    public static ICondition fromJson(JsonObject json) {
        List<ICondition> children = new ArrayList<>();
        JsonElement element = null;
        if (json.has("conditions")) {
            element = json.get("conditions");
        } else if (json.has("nand")) {
            element = json.get("nand");
        }

        if (element != null && element.isJsonArray()) {
            JsonArray array = element.getAsJsonArray();
            for (JsonElement e : array) {
                ICondition parsed = ConditionParserRegistry.parse(e.getAsJsonObject());
                if (parsed != null) {
                    children.add(parsed);
                }
            }
        }
        return new OpNand(children);
    }
}
