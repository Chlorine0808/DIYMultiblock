package chlorine.diymultiblock.selftest.scenario;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import com.google.gson.JsonObject;

/** A scheduled action; all keys except "at" and "action" stay in args. */
public final class Step {

    public static final Set<String> ACTIONS = new HashSet<String>(
        Arrays.asList(
            "setBlock",
            "useCanister",
            "fill",
            "weather",
            "time",
            "biome",
            "insert",
            "clearOutputs",
            "fillOutputs",
            "unloadReload",
            "recordNbt",
            "recordRedstone",
            "snapshot",
            "putOutput",
            "recipeCapture",
            "recipeAmountOf",
            "recipeEdit",
            "recipeAdd",
            "recipeSave",
            "clearInputs",
            "redstoneMode",
            "command",
            "paint",
            "putContainer",
            "clickTank",
            "recordPort",
            "selectTank",
            "openSide",
            "recordEnergy",
            "recordOutputNbt",
            "linkMe",
            "recordMe"));

    public final int at;
    public final String action;
    public final JsonObject args;

    public Step(int at, String action, JsonObject args) {
        this.at = at;
        this.action = action;
        this.args = args;
    }
}
