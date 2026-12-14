package chlorine.diymultiblock.util;

import cpw.mods.fml.common.FMLCommonHandler;

/** Side checks. */
public final class MinecraftHelpers {

    private MinecraftHelpers() {}

    /** The effective side, so the integrated server thread counts as the server. */
    public static boolean isClientSide() {
        return FMLCommonHandler.instance()
            .getEffectiveSide()
            .isClient();
    }
}
