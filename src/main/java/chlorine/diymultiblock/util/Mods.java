package chlorine.diymultiblock.util;

import cpw.mods.fml.common.Loader;

/** Optional mods DIY Multiblock! talks to. The modids are the ones OKCore used. */
public enum Mods {

    AE2FluidCrafting("ae2fc"),
    AppliedEnergistics2("appliedenergistics2"),
    BlockRenderer6343("blockrenderer6343"),
    Botania("Botania"),
    EnderIO("EnderIO"),
    Mekanism("Mekanism"),
    NotEnoughItems("NotEnoughItems"),
    Thaumcraft("Thaumcraft"),
    ThaumcraftNEIPlugin("thaumcraftneiplugin"),
    ThaumicEnergistics("thaumicenergistics"),
    Waila("Waila");

    public final String modid;
    private Boolean loaded;

    Mods(String modid) {
        this.modid = modid;
    }

    public boolean isLoaded() {
        if (loaded == null) {
            loaded = Loader.isModLoaded(modid);
        }
        return loaded;
    }
}
