package chlorine.diymultiblock.common.dump;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.monster.IMob;
import net.minecraft.util.StatCollector;

import com.google.gson.JsonObject;

import cpw.mods.fml.common.registry.EntityRegistry;

/** entities.json: every name EntityList knows, with the mod that registered it. */
final class EntityDump {

    private EntityDump() {}

    static DumpCollector entities(DumpCollector out) {
        Map<Class<?>, Integer> globalIds = new HashMap<>();
        for (Object e : EntityList.IDtoClassMapping.entrySet()) {
            Map.Entry<?, ?> entry = (Map.Entry<?, ?>) e;
            globalIds.put((Class<?>) entry.getValue(), (Integer) entry.getKey());
        }
        for (final String name : sortedNames()) {
            final Class<?> type = (Class<?>) EntityList.stringToClassMapping.get(name);
            if (type == null) continue;
            out.attempt(name, () -> row(name, type, globalIds.get(type)));
        }
        return out;
    }

    static List<String> sortedNames() {
        List<String> names = new ArrayList<>();
        for (Object key : EntityList.stringToClassMapping.keySet()) {
            names.add(String.valueOf(key));
        }
        Collections.sort(names);
        return names;
    }

    @SuppressWarnings("unchecked")
    private static JsonObject row(String name, Class<?> type, Integer globalId) {
        JsonObject row = new JsonObject();
        row.addProperty("name", name);
        String key = "entity." + name + ".name";
        if (StatCollector.canTranslate(key)) row.addProperty("displayName", StatCollector.translateToLocal(key));
        String mod = modOf((Class<? extends Entity>) type);
        if (mod != null) row.addProperty("mod", mod);
        if (globalId != null) row.addProperty("id", globalId);
        row.addProperty("class", type.getName());
        row.addProperty("living", EntityLiving.class.isAssignableFrom(type));
        row.addProperty("monster", IMob.class.isAssignableFrom(type));
        row.addProperty("egg", globalId != null && EntityList.entityEggs.containsKey(globalId));
        return row;
    }

    /** FML's record for registerModEntity; otherwise the class's jar. */
    static String modOf(Class<? extends Entity> type) {
        EntityRegistry.EntityRegistration registration = EntityRegistry.instance()
            .lookupModSpawn(type, false);
        if (registration != null && registration.getContainer() != null) {
            return registration.getContainer()
                .getModId();
        }
        return ModOwner.ofClass(type);
    }
}
