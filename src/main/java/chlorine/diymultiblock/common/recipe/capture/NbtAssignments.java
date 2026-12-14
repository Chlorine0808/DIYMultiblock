package chlorine.diymultiblock.common.recipe.capture;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagByte;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagDouble;
import net.minecraft.nbt.NBTTagFloat;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagLong;
import net.minecraft.nbt.NBTTagShort;
import net.minecraft.nbt.NBTTagString;

/**
 * Writes an item's NBT as the recipe {@code nbt} assignment scripts, one per leaf.
 * Lists of compounds, arrays and a few other shapes have no script form.
 */
public final class NbtAssignments {

    private NbtAssignments() {}

    /** @return the scripts, empty for an empty tag, or null when any part has no script form */
    public static List<String> of(NBTTagCompound tag) {
        List<String> scripts = new ArrayList<>();
        return collect(tag, "", scripts) ? scripts : null;
    }

    @SuppressWarnings("unchecked")
    private static boolean collect(NBTTagCompound tag, String prefix, List<String> scripts) {
        for (String key : (Iterable<String>) tag.func_150296_c()) {
            if (key.isEmpty() || key.contains(".") || key.contains("'")) return false;
            NBTBase value = tag.getTag(key);
            String path = prefix + key;
            if (value instanceof NBTTagCompound compound) {
                if (compound.hasNoTags() || !collect(compound, path + ".", scripts)) return false;
                continue;
            }
            String literal = literal(value);
            if (literal == null) return false;
            scripts.add("nbt('" + path + "') = " + literal);
        }
        return true;
    }

    private static String literal(NBTBase value) {
        if (value instanceof NBTTagList list) return list(list);
        if (value instanceof NBTTagString string) return quote(string.func_150285_a_());
        return number(value);
    }

    private static String list(NBTTagList list) {
        // An empty list keeps its element type, which [] cannot carry.
        if (list.tagCount() == 0) return null;
        StringBuilder out = new StringBuilder("[");
        NBTTagList copy = (NBTTagList) list.copy();
        for (int i = 0; copy.tagCount() > 0; i++) {
            NBTBase element = copy.removeTag(0);
            if (element instanceof NBTTagList) return null;
            String literal = element instanceof NBTTagString string ? quote(string.func_150285_a_()) : number(element);
            // A list element is typed by inference, so even a negative double loses its type.
            if (literal != null && literal.startsWith("-")) return null;
            if (literal == null) return null;
            if (i > 0) out.append(", ");
            out.append(literal);
        }
        return out.append(']')
            .toString();
    }

    /** The parser has no escapes, so a string holding both quote kinds cannot be written. */
    private static String quote(String text) {
        if (!text.contains("'")) return "'" + text + "'";
        if (!text.contains("\"")) return "\"" + text + "\"";
        return null;
    }

    /**
     * Every number carries its type suffix; without one the parser makes a double. Unary minus
     * also makes a double, so a negative number of any other type has no script form.
     */
    private static String number(NBTBase value) {
        String literal = typedNumber(value);
        if (literal == null || !literal.startsWith("-") || value instanceof NBTTagDouble) return literal;
        return null;
    }

    private static String typedNumber(NBTBase value) {
        if (value instanceof NBTTagByte b) return b.func_150290_f() + "b";
        if (value instanceof NBTTagShort s) return s.func_150289_e() + "s";
        if (value instanceof NBTTagInt i) return i.func_150287_d() + "i";
        if (value instanceof NBTTagLong l) return l.func_150291_c() + "L";
        if (value instanceof NBTTagFloat f) return decimal(Float.toString(f.func_150288_h()), "f");
        if (value instanceof NBTTagDouble d) return decimal(Double.toString(d.func_150286_g()), "d");
        return null;
    }

    /** Plain digits, since the parser reads no exponent. */
    private static String decimal(String text, String suffix) {
        if (text.equals("NaN") || text.contains("Infinity")) return null;
        return new BigDecimal(text).toPlainString() + suffix;
    }
}
