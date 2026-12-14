package chlorine.diymultiblock.client.icons;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** One cell of icons.png: its ID in icons.json and how to draw it into the 16 by 16 GUI square at the origin. */
@SideOnly(Side.CLIENT)
final class IconTarget {

    final String id;
    final Runnable draw;

    IconTarget(String id, Runnable draw) {
        this.id = id;
        this.draw = draw;
    }
}
