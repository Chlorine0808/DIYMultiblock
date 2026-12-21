package chlorine.diymultiblock;

public class Reference {

    public static final String MOD_ID = Tags.MOD_ID;
    public static final String MOD_NAME = Tags.MOD_NAME;
    public static final String VERSION = Tags.VERSION;
    public static final String DEPENDENCIES = "required-after:gtnhlib@[0.11.60,);"
        + "required-after:structurelib@[1.4.47,);"
        + "required-after:modularui2@[2.3.99-1.7.10,);"
        + "after:Thaumcraft;"
        + "after:Mekanism;"
        + "after:appliedenergistics2;"
        + "after:thaumicenergistics;"
        + "after:Botania;"
        + "required-after:NotEnoughItems@[2.8.178-GTNH,);"
        + "after:Waila;"
        // 1.4.25 changed ConstructableData.setMaxTier, which the NEI shape page calls.
        + "after:blockrenderer6343@[1.4.25,);";

    public static final String PROXY_COMMON = Tags.MOD_GROUP + ".MachineryCommon";
    public static final String PROXY_CLIENT = Tags.MOD_GROUP + ".MachineryClient";
    public static final String GUI_FACTORY = Tags.MOD_GROUP + ".config.GuiConfigFactory";

    public static final String PREFIX_MOD = MOD_ID + ":";

    /** The id a block's TileEntity is saved under. TE ids share one namespace across mods, hence the modid. */
    public static String tileEntityId(String registryName) {
        return PREFIX_MOD + registryName;
    }

    /** The name a block or item is translated under: tile.diymultiblock.item_input.name, and so on. */
    public static String unlocalizedName(String registryName) {
        return MOD_ID + "." + registryName;
    }

    public static final String PREFIX_GUI = PREFIX_MOD + "textures/gui/";
    public static final String PREFIX_BLOCK = PREFIX_MOD + "textures/blocks/";
    public static final String PREFIX_ITEM = PREFIX_MOD + "textures/items/";
    public static final String PREFIX_MODEL = PREFIX_MOD + "models/";
    public static final String CONFIG = "config.";
    public static final String TOOLTIP = "tooltip.";

    /**
     * This mod's config directory, relative to Minecraft's {@code config/}.
     * <p>
     * Single source of truth for the config layout. Everything under it is one level deep:
     *
     * <pre>
     * config/diymultiblock/
     *   general.cfg      worldgen.cfg      tiers.json
     *   recipes/         structures/
     * </pre>
     *
     * Must stay a compile-time constant: {@code @Config(configSubDirectory = ...)} is an annotation
     * attribute, so this cannot be computed at runtime.
     * <p>
     * Whoever resolves this against the Minecraft config directory hands the result around; nothing
     * downstream prepends it again. See {@link MachineryModule#getConfigDir()}.
     */
    public static final String CONFIG_DIR = MOD_ID;
}
