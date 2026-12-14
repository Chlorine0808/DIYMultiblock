package chlorine.diymultiblock.common.tile.container;

import java.util.function.Predicate;

import net.minecraft.item.ItemStack;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.slot.ItemSlot;
import com.cleanroommc.modularui.widgets.slot.ModularSlot;
import com.cleanroommc.modularui.widgets.slot.SlotGroup;

import chlorine.diymultiblock.client.gui.handler.ItemStackHandlerBase;

/** The in slot above the out slot, on the left of a fluid or gas port's GUI. */
public final class ContainerSlotWidgets {

    private static final String IN_GROUP = "container_in";
    private static final String OUT_GROUP = "container_out";

    private ContainerSlotWidgets() {}

    public static void add(ModularPanel panel, PanelSyncManager syncManager, ItemStackHandlerBase items,
        Predicate<ItemStack> accepts) {
        panel.child(
            new ItemSlot().slot(
                new ModularSlot(items, ContainerSlots.IN).filter(accepts)
                    .slotGroup(IN_GROUP))
                .pos(30, 18)
                .tooltip(t -> t.addLine(IKey.lang("gui.machinery.container_slot.in"))));
        panel.child(
            IKey.str("↓")
                .asWidget()
                .pos(36, 37));
        panel.child(
            new ItemSlot().slot(
                new ModularSlot(items, ContainerSlots.OUT).accessibility(false, true)
                    .slotGroup(OUT_GROUP))
                .pos(30, 47)
                .tooltip(t -> t.addLine(IKey.lang("gui.machinery.container_slot.out"))));
        syncManager.registerSlotGroup(new SlotGroup(IN_GROUP, 1, 100, true));
        syncManager.registerSlotGroup(new SlotGroup(OUT_GROUP, 1, 99, false));
    }
}
