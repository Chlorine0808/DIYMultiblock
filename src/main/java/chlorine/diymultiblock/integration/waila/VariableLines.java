package chlorine.diymultiblock.integration.waila;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import net.minecraft.nbt.NBTTagCompound;

/** Writes a machine's variables as WAILA lines. */
public final class VariableLines {

    private VariableLines() {}

    /** The header and the variables while sneaking, otherwise only the hint; nothing for a machine without any. */
    public static List<String> tooltip(Map<String, Double> variables, boolean sneaking, String header, String hint) {
        List<String> out = new ArrayList<>();
        if (variables.isEmpty()) return out;
        if (!sneaking) {
            out.add(hint);
            return out;
        }
        out.add(header);
        out.addAll(lines(variables));
        return out;
    }

    public static List<String> lines(Map<String, Double> variables) {
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, Double> e : variables.entrySet()) {
            lines.add("  " + e.getKey() + " = " + format(e.getValue()));
        }
        return lines;
    }

    /** Reads what MachineVariables#writeToNBT wrote under "variables", by name: NBT keeps no order. */
    public static Map<String, Double> read(NBTTagCompound nbt) {
        Map<String, Double> values = new TreeMap<>();
        if (nbt == null || !nbt.hasKey("variables")) return values;
        NBTTagCompound tag = nbt.getCompoundTag("variables");
        for (Object key : tag.func_150296_c()) values.put((String) key, tag.getDouble((String) key));
        return values;
    }

    private static String format(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) return Double.toString(value);
        return BigDecimal.valueOf(value)
            .setScale(3, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString();
    }
}
