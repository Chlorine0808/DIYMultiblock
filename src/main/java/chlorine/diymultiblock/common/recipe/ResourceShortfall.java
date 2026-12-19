package chlorine.diymultiblock.common.recipe;

import java.util.List;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.modular.IPortType;
import chlorine.diymultiblock.api.recipe.core.IModularRecipe;
import chlorine.diymultiblock.api.recipe.error.ErrorReason;
import chlorine.diymultiblock.api.recipe.io.IModularRecipeInput;
import chlorine.diymultiblock.api.recipe.io.IRecipeInput;

/** Names energy or mana when that is all a recipe lacks. */
public final class ResourceShortfall {

    private ResourceShortfall() {}

    /**
     * {@link ErrorReason#NO_ENERGY} or {@link ErrorReason#NO_MANA} when every input this recipe
     * cannot draw is energy or mana, energy first; null when something else is short too, or
     * nothing is.
     */
    public static ErrorReason of(IModularRecipe recipe, List<IModularPort> inputPorts, int batch,
        ConditionContext context) {
        boolean energy = false;
        boolean mana = false;
        for (IRecipeInput input : recipe.getInputs()) {
            if (!(input instanceof IModularRecipeInput modular)) continue;
            if (modular.process(inputPorts, batch, true, context)) continue;
            IPortType.Type type = modular.getPortType();
            if (type == IPortType.Type.ENERGY) energy = true;
            else if (type == IPortType.Type.MANA) mana = true;
            else return null;
        }
        if (energy) return ErrorReason.NO_ENERGY;
        if (mana) return ErrorReason.NO_MANA;
        return null;
    }
}
