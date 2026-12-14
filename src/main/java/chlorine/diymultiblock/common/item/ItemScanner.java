package chlorine.diymultiblock.common.item;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import chlorine.diymultiblock.common.scan.EnvironmentScan;
import chlorine.diymultiblock.core.item.ItemDMB;
import chlorine.diymultiblock.util.LangHelpers;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Right-click into the air: the environment where the player stands, as expression names and values. */
public class ItemScanner extends ItemDMB {

    public ItemScanner() {
        super("scanner");
        setMaxStackSize(1);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister register) {
        this.itemIcon = Items.compass.getIconFromDamage(0);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) return stack;
        // Vanilla calls this for a click on a block that did nothing too; that click is for the
        // block scanner, which is not made yet.
        MovingObjectPosition hit = getMovingObjectPositionFromPlayer(world, player, true);
        if (hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) return stack;
        EnvironmentScan.scan(player);
        return stack;
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(EnumChatFormatting.GRAY + LangHelpers.localize("tooltip.diymultiblock.scanner.air"));
    }
}
