package chlorine.diymultiblock.common.tile.gas;

import net.minecraft.item.ItemStack;

import chlorine.diymultiblock.core.gas.SmartGasTank;
import mekanism.api.gas.GasStack;
import mekanism.api.gas.IGasItem;

/** Moves gas between a gas port's tank and the gas item in its slot. */
final class GasItemSlot {

    private GasItemSlot() {}

    /** @return true when gas moved from the item into the tank */
    static boolean empty(ItemStack stack, SmartGasTank tank) {
        if (stack == null || !(stack.getItem() instanceof IGasItem item)) return false;
        GasStack held = item.getGas(stack);
        if (held == null || held.amount <= 0) return false;
        int room = tank.receive(new GasStack(held.getGas(), Math.min(held.amount, item.getRate(stack))), false);
        if (room <= 0) return false;
        GasStack taken = item.removeGas(stack, room);
        if (taken == null || taken.amount <= 0) return false;
        tank.receive(taken, true);
        return true;
    }

    /** @return true when gas moved from the tank into the item */
    static boolean fill(ItemStack stack, SmartGasTank tank) {
        if (stack == null || !(stack.getItem() instanceof IGasItem item)) return false;
        GasStack available = tank.draw(item.getRate(stack), false);
        if (available == null || available.amount <= 0) return false;
        if (!item.canReceiveGas(stack, available.getGas())) return false;
        int added = item.addGas(stack, available);
        if (added <= 0) return false;
        tank.draw(added, true);
        return true;
    }
}
