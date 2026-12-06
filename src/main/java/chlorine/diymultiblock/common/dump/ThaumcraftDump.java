package chlorine.diymultiblock.common.dump;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonObject;

import thaumcraft.api.aspects.Aspect;

/** aspects.json. Touch this class only when Thaumcraft is loaded. */
final class ThaumcraftDump {

    private ThaumcraftDump() {}

    static DumpCollector aspects(DumpCollector out) {
        for (final Aspect aspect : Aspect.aspects.values()) {
            out.attempt("aspect " + aspect.getTag(), () -> {
                JsonObject row = new JsonObject();
                row.addProperty("tag", aspect.getTag());
                row.addProperty("name", aspect.getName());
                List<String> components = new ArrayList<>();
                if (aspect.getComponents() != null) {
                    for (Aspect part : aspect.getComponents()) {
                        components.add(part.getTag());
                    }
                }
                row.add("components", DumpFormat.stringArray(components));
                return row;
            });
        }
        return out;
    }
}
