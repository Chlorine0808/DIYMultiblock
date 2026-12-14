package chlorine.diymultiblock.client.nei.modular.layout;

import java.awt.Rectangle;

import net.minecraft.util.StatCollector;

import chlorine.diymultiblock.api.recipe.io.RedstoneInput;
import chlorine.diymultiblock.api.recipe.io.RedstoneOutput;
import chlorine.diymultiblock.client.nei.modular.renderer.PositionedText;

/** A redstone signal a recipe needs or gives, drawn as a line of text. */
public final class LayoutPartRedstone {

    private LayoutPartRedstone() {}

    public static RecipeLayoutPart<?> of(RedstoneInput in) {
        return line(
            in.isPerTick() ? "diymultiblock.nei.redstone.input_held" : "diymultiblock.nei.redstone.input",
            in.getStrengthText());
    }

    public static RecipeLayoutPart<?> of(RedstoneOutput out) {
        return line(
            out.isPerTick() ? "diymultiblock.nei.redstone.output_held" : "diymultiblock.nei.redstone.output",
            out.getStrengthText());
    }

    private static RecipeLayoutPart<?> line(String key, String strength) {
        String text = StatCollector.translateToLocalFormatted(key, strength);
        return new LayoutPartRenderer(new PositionedText(text, 0x222222, new Rectangle(0, 0, 166, 10), false));
    }
}
