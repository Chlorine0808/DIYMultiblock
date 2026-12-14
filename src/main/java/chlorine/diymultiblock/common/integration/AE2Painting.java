package chlorine.diymultiblock.common.integration;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import appeng.api.implementations.tiles.IColorableTile;
import appeng.api.util.AEColor;

/**
 * Paints AE2's colourable tiles the way its Color Applicator does. With ForgeMultipart installed a cable sits in a
 * multipart tile that answers only through {@link IColorableTile}, not through Block#recolourBlock.
 * Load only when AE2 is.
 */
public final class AE2Painting {

    private AE2Painting() {}

    /** @param colour wool metadata 0 to 15, or 16 to make the cable plain (AEColor's own order) */
    public static boolean recolour(TileEntity te, ForgeDirection side, int colour, EntityPlayer player) {
        if (!(te instanceof IColorableTile tile)) return false;
        AEColor[] colours = AEColor.values();
        if (colour < 0 || colour >= colours.length) return false;
        return tile.recolourBlock(side, colours[colour], player);
    }
}
