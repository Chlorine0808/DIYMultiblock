package chlorine.diymultiblock.client.lang;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;

import chlorine.diymultiblock.MachineryModule;
import chlorine.diymultiblock.common.lang.PackLang;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Lays the pack's lang over the client's after every resource reload and on /dmb reload. */
@SideOnly(Side.CLIENT)
public final class PackLangClient implements IResourceManagerReloadListener {

    private PackLangClient() {}

    /** Registered after the language manager, so it runs after the game has loaded its own. */
    public static void register() {
        ((IReloadableResourceManager) Minecraft.getMinecraft()
            .getResourceManager()).registerReloadListener(new PackLangClient());
    }

    @Override
    public void onResourceManagerReload(IResourceManager manager) {
        apply();
    }

    /** Reads the game's lang afresh, so entries taken out of the pack files go too, then lays the pack over it. */
    public static void reload() {
        Minecraft mc = Minecraft.getMinecraft();
        mc.getLanguageManager()
            .onResourceManagerReload(mc.getResourceManager());
        apply();
    }

    private static void apply() {
        PackLang.apply(
            MachineryModule.getConfigDir(),
            Minecraft.getMinecraft()
                .getLanguageManager()
                .getCurrentLanguage()
                .getLanguageCode());
    }
}
