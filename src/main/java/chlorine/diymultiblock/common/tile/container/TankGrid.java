package chlorine.diymultiblock.common.tile.container;

import java.util.function.IntFunction;

import net.minecraft.client.Minecraft;

import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.drawable.GuiDraw;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.value.sync.FluidSlotSyncHandler;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.widgets.slot.FluidSlot;

/**
 * The tanks of a multi port, six to a row right of the container slots. On an output port an empty-handed click picks
 * the tank containers fill from, and that tank is framed.
 */
public final class TankGrid {

    public static final int COLUMNS = 6;
    public static final int LEFT = 56;
    public static final int TOP = 16;
    public static final int SIZE = 18;
    private static final int SELECTED_COLOR = 0xFFFFD700;

    private TankGrid() {}

    public static int x(int index) {
        return LEFT + index % COLUMNS * SIZE;
    }

    public static int y(int index) {
        return TOP + index / COLUMNS * SIZE;
    }

    /** {@code selected} is null on an input port. */
    public static void addFluidTanks(ModularPanel panel, int count, IntFunction<FluidSlotSyncHandler> handlers,
        IntSyncValue selected) {
        // The slots write the pick from the client, so the grid opts the value in.
        if (selected != null) selected.allowC2S();
        for (int i = 0; i < count; i++) {
            panel.child(
                new SelectableFluidSlot(i, selected).syncHandler(handlers.apply(i))
                    .pos(x(i), y(i)));
        }
    }

    /** Whether the player's cursor holds nothing, so a click picks instead of pouring. */
    static boolean emptyHanded() {
        return Minecraft.getMinecraft().thePlayer.inventory.getItemStack() == null;
    }

    static void frame(int x, int y, int width, int height) {
        GuiDraw.drawBorderInsideLTRB(x, y, x + width, y + height, SELECTED_COLOR);
    }

    private static final class SelectableFluidSlot extends FluidSlot {

        private final int index;
        private final IntSyncValue selected;

        SelectableFluidSlot(int index, IntSyncValue selected) {
            this.index = index;
            this.selected = selected;
        }

        @Override
        public Interactable.Result onMousePressed(int mouseButton) {
            if (selected != null && emptyHanded()) {
                selected.setValue(index);
                return Interactable.Result.SUCCESS;
            }
            return super.onMousePressed(mouseButton);
        }

        @Override
        public void drawOverlay(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme) {
            super.drawOverlay(context, widgetTheme);
            if (selected != null && selected.getIntValue() == index) {
                frame(0, 0, getArea().width, getArea().height);
            }
        }
    }
}
