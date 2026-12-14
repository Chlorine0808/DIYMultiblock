package chlorine.diymultiblock.common.command;

import chlorine.diymultiblock.util.LangHelpers;
import chlorine.diymultiblock.util.Mods;
import thaumcraft.api.aspects.Aspect;

/**
 * Checks a kind and name typed into the add command (and the selftest's recipeAdd step). Each mod's API is touched only
 * after
 * that mod is known to be loaded, inside its own holder class.
 */
public final class ResourceNames {

    private ResourceNames() {}

    /** @throws IllegalArgumentException with a chat-ready message when the kind or name is unusable */
    public static void check(String kind, String name) {
        boolean known;
        switch (kind) {
            case "mana":
                if (!Mods.Botania.isLoaded()) throw unavailable(kind);
                return;
            case "gas":
                if (!Mods.Mekanism.isLoaded()) throw unavailable(kind);
                known = Gases.exists(name);
                break;
            case "essentia":
                if (!Mods.Thaumcraft.isLoaded()) throw unavailable(kind);
                known = Aspects.exists(name, false);
                break;
            case "vis":
                if (!Mods.Thaumcraft.isLoaded()) throw unavailable(kind);
                known = Aspects.exists(name, true);
                break;
            default:
                throw new IllegalArgumentException("unknown kind: " + kind);
        }
        if (!known) {
            throw new IllegalArgumentException(
                LangHelpers.localize("command.diymultiblock.recipe_unknown_name", kind, name));
        }
    }

    private static IllegalArgumentException unavailable(String kind) {
        return new IllegalArgumentException(
            LangHelpers.localize("command.diymultiblock.recipe_kind_unavailable", kind));
    }

    private static final class Gases {

        static boolean exists(String name) {
            return mekanism.api.gas.GasRegistry.getGas(name) != null;
        }
    }

    private static final class Aspects {

        /** Vis comes only in primal aspects. */
        static boolean exists(String tag, boolean primal) {
            Aspect aspect = Aspect.getAspect(tag);
            return aspect != null && (!primal || aspect.isPrimal());
        }
    }
}
