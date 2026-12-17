package chlorine.diymultiblock.client.nei;

import chlorine.diymultiblock.api.recipe.io.Amounts;
import chlorine.diymultiblock.api.recipe.io.EssentiaInput;
import chlorine.diymultiblock.api.recipe.io.EssentiaOutput;
import chlorine.diymultiblock.api.recipe.io.GasInput;
import chlorine.diymultiblock.api.recipe.io.GasOutput;
import chlorine.diymultiblock.api.recipe.io.IRecipeInput;
import chlorine.diymultiblock.api.recipe.io.IRecipeOutput;
import chlorine.diymultiblock.api.recipe.io.VisInput;
import chlorine.diymultiblock.api.recipe.io.VisOutput;

/**
 * Stand-ins for the gas, vis and essentia of a recipe that hold the amount at the picked tier. Their
 * renderers read the amount off the input or output, which is 0 when the recipe writes an expression.
 */
final class NeiAmounts {

    private NeiAmounts() {}

    /** A copy to draw with {@code amount}; {@code in} itself for a type drawn from its amount elsewhere. */
    static IRecipeInput with(IRecipeInput in, long amount) {
        int shown = Amounts.toInt(amount);
        if (in instanceof GasInput gas) return new GasInput(gas.getGasName(), shown);
        if (in instanceof VisInput vis) return new VisInput(vis.getAspectTag(), shown);
        if (in instanceof EssentiaInput essentia) return new EssentiaInput(essentia.getAspectTag(), shown);
        return in;
    }

    /** The output side of {@link #with(IRecipeInput, long)}. */
    static IRecipeOutput with(IRecipeOutput out, long amount) {
        int shown = Amounts.toInt(amount);
        if (out instanceof GasOutput gas) return new GasOutput(gas.getGasName(), shown);
        if (out instanceof VisOutput vis) return new VisOutput(vis.getAspectTag(), shown);
        if (out instanceof EssentiaOutput essentia) return new EssentiaOutput(essentia.getAspectTag(), shown);
        return out;
    }
}
