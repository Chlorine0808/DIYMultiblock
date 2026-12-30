package chlorine.diymultiblock.common.tile.container;

import net.minecraft.item.ItemStack;

import com.cleanroommc.modularui.utils.MouseData;
import com.cleanroommc.modularui.value.sync.FluidSlotSyncHandler;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;

import chlorine.diymultiblock.core.fluid.SmartTank;

/** A tank slot whose cursor clicks move the contents of one container, by the rules of {@link TankClick}. */
public final class ContainerClickFluidSlot extends FluidSlotSyncHandler {

    private final SmartTank tank;

    public ContainerClickFluidSlot(SmartTank tank) {
        super(tank);
        this.tank = tank;
    }

    @Override
    protected void tryClickContainer(MouseData mouseData) {
        PanelSyncManager sync = getSyncManager();
        ItemStack held = sync.getCursorItem();
        if (held == null || held.stackSize <= 0) return;
        TankClick.Result result = TankClick.apply(held, tank);
        if (result == null) return;
        if (held.stackSize == 1) {
            sync.setCursorItem(result.product);
            return;
        }
        ItemStack rest = held.copy();
        rest.stackSize--;
        sync.setCursorItem(rest);
        addItemToPlayerInventory(sync.getPlayer(), result.product);
    }
}
