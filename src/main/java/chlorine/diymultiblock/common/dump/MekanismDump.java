package chlorine.diymultiblock.common.dump;

import com.google.gson.JsonObject;

import mekanism.api.gas.Gas;
import mekanism.api.gas.GasRegistry;

/** gases.json. Touch this class only when Mekanism is loaded. */
final class MekanismDump {

    private MekanismDump() {}

    static DumpCollector gases(DumpCollector out) {
        for (final Gas gas : GasRegistry.getRegisteredGasses()) {
            out.attempt("gas " + gas, () -> {
                JsonObject row = new JsonObject();
                row.addProperty("name", gas.getName());
                row.addProperty("displayName", gas.getLocalizedName());
                return row;
            });
        }
        return out;
    }
}
