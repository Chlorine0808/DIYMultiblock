package chlorine.diymultiblock.client.nei;

import java.lang.reflect.Field;

import chlorine.diymultiblock.util.Logger;
import codechicken.nei.Widget;
import codechicken.nei.WidgetContainer;
import codechicken.nei.recipe.GuiRecipe;
import codechicken.nei.recipe.IRecipeHandler;
import codechicken.nei.recipe.NEIRecipeWidget;
import codechicken.nei.recipe.RecipeHandlerRef;

/**
 * Makes NEI take up a recipe's stacks again at once after its page rebuilt them (NR-3).
 * <p>
 * The tier buttons rebuild the page's stacks, yet the slot showed the old amount until NEI's
 * next once-a-second cycle of permutations. This starts that cycle now: it clears the widget's
 * cached permutations, as a change of favourites does, and asks for a fresh cycle.
 */
final class NeiWidgetRefresh {

    /** NEI 2.8.102 field names, read by reflection; a rename only logs a warning. */
    static final String CONTAINER = "container";
    static final String[] RESET_TO_NEW = { "favoriteRevision", "lastcycle" };

    private static boolean warned;

    private NeiWidgetRefresh() {}

    static void now(GuiRecipe<?> gui, IRecipeHandler handler, int recipe) {
        try {
            for (Widget widget : container(gui).getWidgets()) {
                if (!(widget instanceof NEIRecipeWidget recipeWidget)) continue;
                RecipeHandlerRef ref = recipeWidget.getRecipeHandlerRef();
                if (ref.handler != handler || ref.recipeIndex != recipe) continue;
                // -1 is what a new widget starts from: the next draw clears its caches and cycles
                for (String name : RESET_TO_NEW) setInt(recipeWidget, name, -1);
                recipeWidget.update();
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (!warned) Logger.warn("NEI widget refresh failed; the slot catches up at NEI's next cycle: " + e);
            warned = true;
        }
    }

    private static WidgetContainer container(GuiRecipe<?> gui) throws ReflectiveOperationException {
        Field field = GuiRecipe.class.getDeclaredField(CONTAINER);
        field.setAccessible(true);
        return (WidgetContainer) field.get(gui);
    }

    private static void setInt(NEIRecipeWidget widget, String name, int value) throws ReflectiveOperationException {
        Field field = NEIRecipeWidget.class.getDeclaredField(name);
        field.setAccessible(true);
        field.setInt(widget, value);
    }
}
