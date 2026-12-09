package chlorine.diymultiblock.client.nei;

import chlorine.diymultiblock.Reference;

/** NEI handler ids. NEI saves them in its settings, so they carry the modid and a kind. */
public final class NEIHandlerIds {

    private NEIHandlerIds() {}

    public static String structure(String structureName) {
        return Reference.MOD_ID + "_structure_" + structureName;
    }

    public static String recipe(String recipeGroup) {
        return Reference.MOD_ID + "_recipe_" + recipeGroup;
    }

    /** The page that shows structure IO patterns (N11). */
    public static String structureIo() {
        return Reference.MOD_ID + "_structureio";
    }
}
