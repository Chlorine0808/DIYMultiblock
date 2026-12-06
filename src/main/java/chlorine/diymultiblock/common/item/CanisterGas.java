package chlorine.diymultiblock.common.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import chlorine.diymultiblock.common.tile.gas.AbstractGasPortTE;
import mekanism.api.gas.GasStack;
import mekanism.api.gas.IGasHandler;

/** The canister's Mekanism side: clicks on gas handlers and how a gas looks. Loaded only when Mekanism is. */
final class CanisterGas {

    private CanisterGas() {}

    /** Our ports take a hand-held canister on any face; other handlers get the face that was clicked. */
    static ForgeDirection handSide(TileEntity tile, ForgeDirection clicked) {
        return tile instanceof AbstractGasPortTE ? ForgeDirection.UNKNOWN : clicked;
    }

    static boolean isGasHandler(TileEntity tile) {
        return tile instanceof IGasHandler;
    }

    /** Fills an empty canister from the handler, or empties a gas canister into it. */
    static boolean use(ItemFluidCanister canister, ItemStack stack, EntityPlayer player, World world, TileEntity tile,
        ForgeDirection clicked) {
        IGasHandler handler = (IGasHandler) tile;
        ForgeDirection side = handSide(tile, clicked);
        GasStack held = canister.getGas(stack);

        if (held == null) {
            GasStack available = handler.drawGas(side, canister.getMaxGas(stack), false);
            if (available == null || available.amount <= 0 || !handler.canDrawGas(side, available.getGas())) {
                return false;
            }
            GasStack taken = handler.drawGas(side, available.amount, true);
            if (taken == null || taken.amount <= 0) return false;
            player.inventory.setInventorySlotContents(
                player.inventory.currentItem,
                ItemFluidCanister.changeOne(stack, player, one -> canister.addGasToOne(one, taken)));
        } else {
            if (!handler.canReceiveGas(side, held.getGas())) return false;
            int accepted = handler.receiveGas(side, held, true);
            if (accepted <= 0) return false;
            player.inventory.setInventorySlotContents(
                player.inventory.currentItem,
                ItemFluidCanister.changeOne(stack, player, one -> canister.removeGasFromOne(one, accepted)));
        }
        world.playSoundAtEntity(player, "random.fizz", 0.4F, 1.4F);
        return true;
    }

    /** The held gas's icon, or null when it holds none or the gas has no icon. */
    static IIcon icon(ItemFluidCanister canister, ItemStack stack) {
        GasStack gas = canister.getGas(stack);
        return gas == null || gas.getGas() == null ? null
            : gas.getGas()
                .getIcon();
    }

    /** The held gas's name, or null when it holds none. */
    static String name(ItemFluidCanister canister, ItemStack stack) {
        GasStack gas = canister.getGas(stack);
        return gas == null || gas.getGas() == null ? null
            : gas.getGas()
                .getLocalizedName();
    }

    static int amount(ItemFluidCanister canister, ItemStack stack) {
        GasStack gas = canister.getGas(stack);
        return gas == null ? 0 : gas.amount;
    }

    static String id(ItemFluidCanister canister, ItemStack stack) {
        GasStack gas = canister.getGas(stack);
        return gas == null || gas.getGas() == null ? null
            : gas.getGas()
                .getName();
    }
}
