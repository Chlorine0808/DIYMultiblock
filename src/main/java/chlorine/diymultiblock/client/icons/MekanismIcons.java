package chlorine.diymultiblock.client.icons;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.util.IIcon;

import chlorine.diymultiblock.common.dump.IconAtlas;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasRegistry;

/** Gas icons. Touch this class only when Mekanism is loaded. */
@SideOnly(Side.CLIENT)
final class MekanismIcons {

    private MekanismIcons() {}

    static List<IconTarget> gases() {
        List<IconTarget> out = new ArrayList<>();
        for (final Gas gas : GasRegistry.getRegisteredGasses()) {
            out.add(new IconTarget(IconAtlas.kindId("gas", gas.getName()), () -> {
                IIcon icon = gas.getIcon();
                if (icon == null) throw new IllegalStateException("no icon");
                FlatIcons.drawAtlasIcon(icon, 0xFFFFFF);
            }));
        }
        return out;
    }
}
