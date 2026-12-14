package chlorine.diymultiblock.client.nei;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import chlorine.diymultiblock.util.Logger;
import codechicken.nei.Widget;
import codechicken.nei.WidgetContainer;
import codechicken.nei.recipe.GuiRecipe;
import codechicken.nei.recipe.IRecipeHandler;
import codechicken.nei.recipe.RecipeHandlerRef;

/**
 * Makes NEI take up a recipe's stacks again at once after its page rebuilt them (NR-3).
 * <p>
 * The tier buttons rebuild the page's stacks, yet the slot showed the old amount until NEI's
 * next once-a-second cycle of permutations. This starts that cycle now: it clears the widget's
 * cached permutations, as a change of favourites does, and asks for a fresh cycle.
 * <p>
 * The recipe widget is reached by name only: NEI renamed its class between versions.
 */
final class NeiWidgetRefresh {

    /** The recipe widget's class: NEI 2.8.165 and later first, then 2.8.102. */
    static final String[] WIDGET_CLASSES = { "codechicken.nei.recipe.widget.RecipeWidget",
        "codechicken.nei.recipe.NEIRecipeWidget" };
    static final String CONTAINER = "container";
    static final String[] RESET_TO_NEW = { "favoriteRevision", "lastcycle" };

    private static boolean warned;

    private NeiWidgetRefresh() {}

    static void now(GuiRecipe<?> gui, IRecipeHandler handler, int recipe) {
        try {
            Class<?> widgetClass = firstLoadable(WIDGET_CLASSES);
            if (widgetClass == null) throw new ClassNotFoundException(String.join(" / ", WIDGET_CLASSES));
            Method refOf = widgetClass.getMethod("getRecipeHandlerRef");
            Method update = widgetClass.getMethod("update");
            for (Widget widget : container(gui).getWidgets()) {
                if (!widgetClass.isInstance(widget)) continue;
                RecipeHandlerRef ref = (RecipeHandlerRef) refOf.invoke(widget);
                if (ref.handler != handler || ref.recipeIndex != recipe) continue;
                // -1 is what a new widget starts from: the next draw clears its caches and cycles
                for (String name : RESET_TO_NEW) field(widgetClass, name).setInt(widget, -1);
                update.invoke(widget);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            if (!warned) Logger.warn("NEI widget refresh failed; the slot catches up at NEI's next cycle: " + e);
            warned = true;
        }
    }

    /** The first of the names that loads, or null. */
    static Class<?> firstLoadable(String[] names) {
        for (String name : names) {
            try {
                return Class.forName(name);
            } catch (ClassNotFoundException | LinkageError e) {
                // try the next name
            }
        }
        return null;
    }

    /** The field of that name declared in the class or one of its superclasses, made accessible. */
    static Field field(Class<?> type, String name) throws NoSuchFieldException {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            try {
                Field field = c.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException e) {
                // look in the superclass
            }
        }
        throw new NoSuchFieldException(type.getName() + "." + name);
    }

    private static WidgetContainer container(GuiRecipe<?> gui) throws ReflectiveOperationException {
        return (WidgetContainer) field(GuiRecipe.class, CONTAINER).get(gui);
    }
}
