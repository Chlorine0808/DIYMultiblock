package chlorine.diymultiblock.client.nei.modular.layout;

import java.awt.Rectangle;
import java.util.Map;

import net.minecraft.util.StatCollector;

import chlorine.diymultiblock.api.recipe.expression.ConstantExpression;
import chlorine.diymultiblock.api.recipe.expression.IExpression;
import chlorine.diymultiblock.api.recipe.io.StructureInput;
import chlorine.diymultiblock.api.recipe.io.StructureOutput;
import chlorine.diymultiblock.client.nei.modular.renderer.PositionedText;
import chlorine.diymultiblock.structure.pattern.StructurePattern;
import chlorine.diymultiblock.structure.pattern.StructurePatternLoader;

/** A structure pattern a recipe needs or builds, drawn as a line of text. */
public final class LayoutPartStructure {

    private LayoutPartStructure() {}

    public static RecipeLayoutPart<?> of(StructureInput in) {
        return line(text(in));
    }

    public static RecipeLayoutPart<?> of(StructureOutput out) {
        return line(text(out));
    }

    /** What the input asks for, in one line. */
    public static String text(StructureInput in) {
        return text("diymultiblock.nei.structure.input", in.getPatternName(), in.getSymbol(), in.isOptional(), "");
    }

    /** What the output builds, in one line. */
    public static String text(StructureOutput out) {
        String extra = "";
        if (out.getPick() == StructureOutput.Pick.RANDOM) {
            extra += " " + StatCollector.translateToLocal("diymultiblock.nei.structure.random");
        }
        StructurePattern pattern = StructurePatternLoader.getInstance()
            .get(out.getPatternName());
        if (pattern != null && pattern.hasAlternatives()) {
            extra += " " + StatCollector.translateToLocalFormatted(
                "diymultiblock.nei.structure.alternatives",
                candidates(pattern.alternatives()));
        }
        return text(
            "diymultiblock.nei.structure.output",
            out.getPatternName(),
            out.getSymbol(),
            out.isOptional(),
            extra);
    }

    /** "a 75%, b 25%" when every weight is a number; an expression weight is shown as written. */
    private static String candidates(Map<String, IExpression> alternatives) {
        double total = 0;
        boolean constant = true;
        for (IExpression weight : alternatives.values()) {
            if (weight instanceof ConstantExpression) total += weight.evaluateDouble(null);
            else constant = false;
        }
        StringBuilder text = new StringBuilder();
        for (Map.Entry<String, IExpression> entry : alternatives.entrySet()) {
            if (text.length() > 0) text.append(", ");
            text.append(entry.getKey())
                .append(' ');
            if (constant && total > 0) {
                text.append(
                    Math.round(
                        entry.getValue()
                            .evaluateDouble(null) * 100
                            / total))
                    .append('%');
            } else {
                text.append(entry.getValue());
            }
        }
        return text.toString();
    }

    private static String text(String key, String pattern, char symbol, boolean optional, String extra) {
        String text = StatCollector.translateToLocalFormatted(key, shownName(pattern), String.valueOf(symbol)) + extra;
        if (optional) text += " " + StatCollector.translateToLocal("diymultiblock.nei.optional");
        return text;
    }

    /** A pattern's display name, else its name (NR-15). */
    public static String shownName(String patternName) {
        StructurePattern pattern = StructurePatternLoader.getInstance()
            .get(patternName);
        return pattern != null ? pattern.getDisplayName() : patternName;
    }

    private static RecipeLayoutPart<?> line(String text) {
        return new LayoutPartRenderer(new PositionedText(text, 0x222222, new Rectangle(0, 0, 166, 10), false));
    }
}
