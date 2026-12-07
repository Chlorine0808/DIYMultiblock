package chlorine.diymultiblock.api.condition;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.util.StatCollector;

/** Words the logic conditions the way the editor's NEI preview does. */
final class LogicDescription {

    private LogicDescription() {}

    /** "(A) and (B)", with the joining word taken from {@code diymultiblock.condition.<word>}. */
    static String joined(List<ICondition> children, String word) {
        String join = " " + StatCollector.translateToLocal("diymultiblock.condition." + word) + " ";
        List<String> parts = new ArrayList<>();
        for (ICondition child : children) parts.add("(" + child.getDescription() + ")");
        return String.join(join, parts);
    }

    static String not(ICondition child) {
        return StatCollector.translateToLocal("diymultiblock.condition.not") + " (" + child.getDescription() + ")";
    }

    /** "nand(A, B)": the editor has no wording for these either. */
    static String call(String name, List<ICondition> children) {
        List<String> parts = new ArrayList<>();
        for (ICondition child : children) parts.add(child.getDescription());
        return name + "(" + String.join(", ", parts) + ")";
    }
}
