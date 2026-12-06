package chlorine.diymultiblock.api.recipe.core;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import net.minecraft.nbt.NBTTagCompound;

/**
 * The variables one machine holds, read and written as {@code var('name')}.
 * <p>
 * Only declared names exist; an undeclared read answers zero and an undeclared write is
 * dropped, each reported once per name.
 */
public final class MachineVariables {

    private static final Pattern NAME = Pattern.compile("[a-z][a-z0-9_]*");
    private static final String NBT_KEY = "variables";

    private final Map<String, Double> values = new LinkedHashMap<>();
    private final Set<String> reported = new HashSet<>();
    private final Consumer<String> onError;

    /** @param onError told about each misuse once; may be null */
    public MachineVariables(Consumer<String> onError) {
        this.onError = onError;
    }

    /** Whether a name may be declared. Dots, colons and capitals stay free for future scopes. */
    public static boolean isValidName(String name) {
        return name != null && NAME.matcher(name)
            .matches();
    }

    /** Keeps the values of names still declared, gives new names their initial value and drops the rest. */
    public void reconcile(Map<String, Double> declared) {
        values.keySet()
            .retainAll(declared.keySet());
        for (Map.Entry<String, Double> entry : declared.entrySet()) {
            values.putIfAbsent(entry.getKey(), entry.getValue());
        }
    }

    public void clear() {
        values.clear();
    }

    public boolean isDeclared(String name) {
        return values.containsKey(name);
    }

    public double get(String name) {
        Double value = values.get(name);
        if (value != null) return value;
        report(name, "Machine variable '" + name + "' is not declared in the structure's \"variables\"; reading 0");
        return 0;
    }

    public void set(String name, double value) {
        if (!values.containsKey(name)) {
            report(
                name,
                "Machine variable '" + name
                    + "' is not declared in the structure's \"variables\"; the write is dropped");
            return;
        }
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            report(name, "Machine variable '" + name + "' was assigned " + value + "; keeping " + values.get(name));
            return;
        }
        values.put(name, value);
    }

    /** Re-arms the once-only reports, for when the machine takes on another structure. */
    public void resetReports() {
        reported.clear();
    }

    public Map<String, Double> snapshot() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }

    public void writeToNBT(NBTTagCompound nbt) {
        NBTTagCompound tag = new NBTTagCompound();
        for (Map.Entry<String, Double> entry : values.entrySet()) {
            tag.setDouble(entry.getKey(), entry.getValue());
        }
        nbt.setTag(NBT_KEY, tag);
    }

    public void readFromNBT(NBTTagCompound nbt) {
        values.clear();
        NBTTagCompound tag = nbt.getCompoundTag(NBT_KEY);
        for (Object key : tag.func_150296_c()) {
            values.put((String) key, tag.getDouble((String) key));
        }
    }

    private void report(String name, String message) {
        if (onError != null && reported.add(name)) onError.accept(message);
    }
}
