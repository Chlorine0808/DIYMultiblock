package chlorine.diymultiblock.common.init;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;

import chlorine.diymultiblock.Reference;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** The creative tab every block and item of this mod is listed in. */
public class DIYMultiblockCreativeTab extends CreativeTabs {

    public static final DIYMultiblockCreativeTab TAB = new DIYMultiblockCreativeTab();

    private DIYMultiblockCreativeTab() {
        super(Reference.MOD_ID);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public Item getTabIconItem() {
        return Item.getItemFromBlock(MachineryBlocks.MACHINE_CONTROLLER.getBlock());
    }
}
