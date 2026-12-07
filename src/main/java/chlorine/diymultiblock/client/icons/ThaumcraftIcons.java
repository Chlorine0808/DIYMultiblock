package chlorine.diymultiblock.client.icons;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;

import chlorine.diymultiblock.common.dump.IconAtlas;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import thaumcraft.api.aspects.Aspect;

/** Aspect icons. Touch this class only when Thaumcraft is loaded. */
@SideOnly(Side.CLIENT)
final class ThaumcraftIcons {

    private ThaumcraftIcons() {}

    static List<IconTarget> aspects() {
        List<IconTarget> out = new ArrayList<>();
        for (final Aspect aspect : Aspect.aspects.values()) {
            out.add(new IconTarget(IconAtlas.kindId("aspect", aspect.getTag()), () -> {
                Minecraft.getMinecraft()
                    .getTextureManager()
                    .bindTexture(aspect.getImage());
                // An aspect's image is a white shape that Thaumcraft tints with the aspect's colour.
                FlatIcons.quad(aspect.getColor(), 0, 0, 1, 1);
            }));
        }
        return out;
    }
}
