package chlorine.diymultiblock.api.recipe.visitor;

import chlorine.diymultiblock.api.recipe.core.IRecipe;
import chlorine.diymultiblock.api.recipe.io.BlockInput;
import chlorine.diymultiblock.api.recipe.io.BlockOutput;
import chlorine.diymultiblock.api.recipe.io.EnergyInput;
import chlorine.diymultiblock.api.recipe.io.EnergyOutput;
import chlorine.diymultiblock.api.recipe.io.EssentiaInput;
import chlorine.diymultiblock.api.recipe.io.EssentiaOutput;
import chlorine.diymultiblock.api.recipe.io.FluidInput;
import chlorine.diymultiblock.api.recipe.io.FluidOutput;
import chlorine.diymultiblock.api.recipe.io.GasInput;
import chlorine.diymultiblock.api.recipe.io.GasOutput;
import chlorine.diymultiblock.api.recipe.io.IModularRecipeInput;
import chlorine.diymultiblock.api.recipe.io.IModularRecipeOutput;
import chlorine.diymultiblock.api.recipe.io.IRecipeInput;
import chlorine.diymultiblock.api.recipe.io.IRecipeOutput;
import chlorine.diymultiblock.api.recipe.io.ItemInput;
import chlorine.diymultiblock.api.recipe.io.ItemOutput;
import chlorine.diymultiblock.api.recipe.io.ManaInput;
import chlorine.diymultiblock.api.recipe.io.ManaOutput;
import chlorine.diymultiblock.api.recipe.io.VisInput;
import chlorine.diymultiblock.api.recipe.io.VisOutput;

/**
 * Interface for visiting recipe elements.
 * Implementations define operations to be performed on recipe components.
 */
public interface IRecipeVisitor {

    /**
     * Visit the entire recipe.
     * Default implementation visits all inputs and outputs.
     */
    default void visit(IRecipe recipe) {
        if (recipe.getInputs() != null) {
            recipe.getInputs()
                .forEach(input -> input.accept(this));
        }
        if (recipe.getOutputs() != null) {
            recipe.getOutputs()
                .forEach(output -> output.accept(this));
        }
    }

    // --- Inputs ---

    default void visit(ItemInput input) {
        visit((IModularRecipeInput) input);
    }

    default void visit(FluidInput input) {
        visit((IModularRecipeInput) input);
    }

    default void visit(EnergyInput input) {
        visit((IModularRecipeInput) input);
    }

    default void visit(EssentiaInput input) {
        visit((IModularRecipeInput) input);
    }

    default void visit(GasInput input) {
        visit((IModularRecipeInput) input);
    }

    default void visit(ManaInput input) {
        visit((IModularRecipeInput) input);
    }

    default void visit(VisInput input) {
        visit((IModularRecipeInput) input);
    }

    default void visit(BlockInput input) {
        visit((IModularRecipeInput) input);
    }

    /**
     * Visit Modular Port-based inputs.
     * Fallback to base input visitor.
     */
    default void visit(IModularRecipeInput input) {
        visit((IRecipeInput) input);
    }

    /**
     * Fallback for unknown input types.
     */
    default void visit(IRecipeInput input) {}

    // --- Outputs ---

    default void visit(ItemOutput output) {
        visit((IModularRecipeOutput) output);
    }

    default void visit(FluidOutput output) {
        visit((IModularRecipeOutput) output);
    }

    default void visit(EnergyOutput output) {
        visit((IModularRecipeOutput) output);
    }

    default void visit(EssentiaOutput output) {
        visit((IModularRecipeOutput) output);
    }

    default void visit(GasOutput output) {
        visit((IModularRecipeOutput) output);
    }

    default void visit(ManaOutput output) {
        visit((IModularRecipeOutput) output);
    }

    default void visit(VisOutput output) {
        visit((IModularRecipeOutput) output);
    }

    default void visit(BlockOutput output) {
        visit((IModularRecipeOutput) output);
    }

    /**
     * Visit Modular Port-based outputs.
     * Fallback to base output visitor.
     */
    default void visit(IModularRecipeOutput output) {
        visit((IRecipeOutput) output);
    }

    /**
     * Fallback for unknown output types.
     */
    default void visit(IRecipeOutput output) {}
}
