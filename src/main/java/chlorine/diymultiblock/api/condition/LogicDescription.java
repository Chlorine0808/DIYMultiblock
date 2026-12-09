package chlorine.diymultiblock.api.condition;

import java.util.ArrayList;
import java.util.List;

import chlorine.diymultiblock.api.text.LangText;

/** Words the logic conditions the way the editor's NEI preview does. */
final class LogicDescription {

    private LogicDescription() {}

    /** "(A) and (B)", with the joining word translated from {@code wordKey}. */
    static LangText joined(List<ICondition> children, String wordKey) {
        List<Object> parts = new ArrayList<>();
        for (ICondition child : children) {
            if (!parts.isEmpty()) {
                parts.add(" ");
                parts.add(LangText.key(wordKey));
                parts.add(" ");
            }
            parts.add("(");
            parts.add(child.describe());
            parts.add(")");
        }
        return LangText.concat(parts.toArray());
    }

    static LangText not(ICondition child) {
        return LangText.concat(LangText.key("diymultiblock.condition.not"), " (", child.describe(), ")");
    }

    /** "nand(A, B)": the editor has no wording for these either. */
    static LangText call(String name, List<ICondition> children) {
        List<Object> parts = new ArrayList<>();
        parts.add(name + "(");
        for (int i = 0; i < children.size(); i++) {
            if (i > 0) parts.add(", ");
            parts.add(
                children.get(i)
                    .describe());
        }
        parts.add(")");
        return LangText.concat(parts.toArray());
    }
}
