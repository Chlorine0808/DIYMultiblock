package chlorine.diymultiblock.common.tile.container;

import java.util.function.IntFunction;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.drawable.GuiDraw;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.value.sync.StringSyncValue;
import com.cleanroommc.modularui.widgets.ButtonWidget;

import chlorine.diymultiblock.core.gas.SmartGasTank;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasRegistry;

/**
 * A multi gas port's tanks as bars in {@link TankGrid}'s layout, with the gas and amounts in the tooltip. On an output
 * port a click picks the tank items fill from. Kept apart from TankGrid so fluid ports never load Mekanism classes.
 */
public final class GasTankGrid {

    private static final int GAS_COLOR = 0xFFC8E6F0;

    private GasTankGrid() {}

    /** {@code selected} is null on an input port. */
    public static void add(ModularPanel panel, PanelSyncManager syncManager, int count, IntFunction<SmartGasTank> tanks,
        IntSyncValue selected) {
        // The buttons write the pick from the client, so the grid opts the value in.
        if (selected != null) selected.allowC2S();
        for (int i = 0; i < count; i++) {
            final int index = i;
            SmartGasTank tank = tanks.apply(i);
            // The registry name, not the localized one: the client looks the gas up by it.
            StringSyncValue name = new StringSyncValue(
                () -> tank.getGas() == null ? ""
                    : tank.getGas()
                        .getGas()
                        .getName());
            IntSyncValue stored = new IntSyncValue(tank::getStored);
            IntSyncValue capacity = new IntSyncValue(tank::getMaxGas);
            syncManager.syncValue("gasName" + i, name);
            syncManager.syncValue("gasStored" + i, stored);
            syncManager.syncValue("gasCapacity" + i, capacity);
            panel.child(
                new ButtonWidget<>().size(TankGrid.SIZE)
                    .pos(TankGrid.x(i), TankGrid.y(i))
                    .overlay((context, x, y, width, height, theme) -> {
                        int max = Math.max(1, capacity.getIntValue());
                        int filled = (int) ((long) (height - 2) * stored.getIntValue() / max);
                        if (filled > 0) GuiDraw.drawRect(x + 1, y + height - 1 - filled, width - 2, filled, GAS_COLOR);
                        if (selected != null && selected.getIntValue() == index) TankGrid.frame(x, y, width, height);
                    })
                    .tooltipAutoUpdate(true)
                    .tooltipDynamic(t -> {
                        Gas gas = GasRegistry.getGas(name.getStringValue());
                        t.addLine(IKey.str(gas == null ? "-" : gas.getLocalizedName()));
                        t.addLine(IKey.str(stored.getIntValue() + " / " + capacity.getIntValue() + " mB"));
                    })
                    .onMousePressed(button -> {
                        if (selected == null) return false;
                        selected.setValue(index);
                        return true;
                    }));
        }
    }
}
