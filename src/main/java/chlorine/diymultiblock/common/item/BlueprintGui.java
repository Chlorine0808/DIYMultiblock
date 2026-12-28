package chlorine.diymultiblock.common.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.factory.PlayerInventoryGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.DoubleValue;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.SliderWidget;

import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.client.gui.blueprint.BlueprintPreview;
import chlorine.diymultiblock.structure.BlueprintPlan;
import chlorine.diymultiblock.structure.BuildSettings;
import chlorine.diymultiblock.structure.StructureManager;
import chlorine.diymultiblock.util.LangHelpers;

/**
 * The blueprint's build GUI (C6): the 3D view on the left, a slider per tier and a ◀ ▶ row per repeat
 * and side structure on the right, and the material list below. Every change writes the blueprint's
 * NBT on both sides, so closing keeps it.
 */
final class BlueprintGui {

    private static final int PREVIEW = 130;
    private static final int RIGHT = PREVIEW + 14;
    private static final int ROW = 13;
    private static final int MATERIAL_LINES = 8;
    private static final int WIDTH = 310;

    private BlueprintGui() {}

    static ModularPanel build(PlayerInventoryGuiData data, PanelSyncManager sync, UISettings settings) {
        ItemStack opened = data.getUsedItemStack();
        String name = ItemMachineBlueprint.getStructureName(opened);
        IStructureEntry entry = StructureManager.getInstance()
            .getCustomStructure(name);
        // Null once the blueprint left its slot. The container syncs its values once more before the check below
        // closes it, so the values read through this too.
        Supplier<ItemStack> held = () -> ItemMachineBlueprint.ifBlueprintOf(data.getUsedItemStack(), name);
        settings.canInteractWith(player -> player == data.getPlayer() && held.get() != null);
        BuildSettings.Ranges ranges = BuildSettings.ranges(entry);

        int rows = ranges.tiers.size() + ranges.repeats.size() + ranges.sides.size();
        int listTop = 18 + rows * ROW + 6;
        int height = Math.max(18 + PREVIEW + 22, listTop + 12 + MATERIAL_LINES * 10 + 6);
        ModularPanel panel = new ModularPanel("machine_blueprint").size(WIDTH, height);
        panel.child(
            IKey.str(opened.getDisplayName())
                .asWidget()
                .pos(7, 6));

        int y = 18;
        for (Map.Entry<String, Integer> e : ranges.tiers.entrySet()) {
            String c = e.getKey();
            IntSyncValue value = value(sync, held, entry, "tier_" + c, s -> s.tier(c), (s, v) -> s.setTier(c, v));
            sliderRow(panel, value, IKey.lang("gui.diymultiblock.blueprint.tier", c), y, 1, e.getValue());
            y += ROW;
        }
        for (Map.Entry<String, int[]> e : ranges.repeats.entrySet()) {
            String l = e.getKey();
            IntSyncValue value = value(sync, held, entry, "repeat_" + l, s -> s.repeat(l), (s, v) -> s.setRepeat(l, v));
            buttonRow(
                panel,
                value,
                IKey.lang("gui.diymultiblock.blueprint.repeat", l),
                y,
                e.getValue()[0],
                e.getValue()[1]);
            y += ROW;
        }
        for (Map.Entry<String, Integer> e : ranges.sides.entrySet()) {
            String c = e.getKey();
            IntSyncValue value = value(sync, held, entry, "side_" + c, s -> s.side(c), (s, v) -> s.setSide(c, v));
            buttonRow(panel, value, IKey.lang("gui.diymultiblock.blueprint.side", c), y, 0, e.getValue());
            y += ROW;
        }

        panel.child(
            IKey.lang("gui.diymultiblock.blueprint.materials")
                .asWidget()
                .pos(RIGHT, listTop));
        MaterialLines lines = new MaterialLines(held, data.getPlayer().inventory);
        for (int i = 0; i < MATERIAL_LINES; i++) {
            int index = i;
            panel.child(
                IKey.dynamic(() -> lines.line(index))
                    .scale(0.8f)
                    .asWidget()
                    .pos(RIGHT, listTop + 12 + i * 10));
        }

        if (data.isClient()) {
            panel.child(
                BlueprintPreview.create(held, PREVIEW, PREVIEW)
                    .pos(7, 18));
        }
        return panel;
    }

    /** One choice synced both ways; the setter clamps, so a stale client value cannot leave the range. */
    private static IntSyncValue value(PanelSyncManager sync, Supplier<ItemStack> held, IStructureEntry entry,
        String key, ToIntFunction<BuildSettings> get, BiConsumer<BuildSettings, Integer> set) {
        IntSyncValue value = new IntSyncValue(() -> get.applyAsInt(settings(held, entry)), v -> {
            BuildSettings s = settings(held, entry);
            set.accept(s, v);
            ItemMachineBlueprint.setBuildSettings(held.get(), s.clampTo(entry));
        });
        value.allowC2S();
        sync.syncValue(key, value);
        return value;
    }

    /** A tier: its name, a slider with a stop per tier and the value (BG1 request). */
    private static void sliderRow(ModularPanel panel, IntSyncValue value, IKey label, int y, int min, int max) {
        panel.child(
            label.asWidget()
                .pos(RIGHT, y + 2));
        panel.child(
            new SliderWidget().size(52, 10)
                .pos(WIDTH - 82, y + 1)
                .bounds(min, max)
                .stopper(1)
                .value(new DoubleValue.Dynamic(value::getIntValue, v -> {
                    int next = fromSlider(v, min, max);
                    if (next != value.getIntValue()) value.setValue(next);
                })));
        panel.child(
            IKey.dynamic(() -> String.valueOf(value.getIntValue()))
                .asWidget()
                .pos(WIDTH - 24, y + 2));
    }

    /** A repeat or side structure: its name, ◀, the value and ▶, which stop at the ends of the range. */
    private static void buttonRow(ModularPanel panel, IntSyncValue value, IKey label, int y, int min, int max) {
        panel.child(
            label.asWidget()
                .pos(RIGHT, y + 2));
        panel.child(
            new ButtonWidget<>().size(12, 12)
                .pos(WIDTH - 50, y)
                .overlay(IKey.str("<"))
                .onMousePressed(b -> step(value, -1, min, max)));
        panel.child(
            IKey.dynamic(() -> String.valueOf(value.getIntValue()))
                .asWidget()
                .pos(WIDTH - 34, y + 2));
        panel.child(
            new ButtonWidget<>().size(12, 12)
                .pos(WIDTH - 19, y)
                .overlay(IKey.str(">"))
                .onMousePressed(b -> step(value, 1, min, max)));
    }

    private static boolean step(IntSyncValue value, int delta, int min, int max) {
        int next = stepped(value.getIntValue(), delta, min, max);
        if (next != value.getIntValue()) value.setValue(next);
        return true;
    }

    /** The value one step from {@code value}, kept inside {@code min..max}. */
    static int stepped(int value, int delta, int min, int max) {
        return Math.max(min, Math.min(max, value + delta));
    }

    /** The whole value nearest a slider position, kept inside {@code min..max}. */
    static int fromSlider(double position, int min, int max) {
        return Math.max(min, Math.min(max, (int) Math.round(position)));
    }

    private static BuildSettings settings(Supplier<ItemStack> held, IStructureEntry entry) {
        return ItemMachineBlueprint.getBuildSettings(held.get())
            .clampTo(entry);
    }

    /** "casing 3, glass 2" style lines for the tooltip; choices left at their defaults are not shown. */
    static List<String> summary(IStructureEntry entry, BuildSettings chosen) {
        BuildSettings s = chosen.clampTo(entry);
        BuildSettings.Ranges ranges = BuildSettings.ranges(entry);
        List<String> out = new ArrayList<>();
        StringBuilder tiers = new StringBuilder();
        for (String c : ranges.tiers.keySet()) {
            if (s.tier(c) <= 1) continue;
            if (tiers.length() > 0) tiers.append(", ");
            tiers.append(c)
                .append(' ')
                .append(s.tier(c));
        }
        if (tiers.length() > 0) out.add(LangHelpers.localize("tooltip.machine_blueprint.tiers", tiers));
        for (Map.Entry<String, int[]> e : ranges.repeats.entrySet()) {
            if (s.repeat(e.getKey()) == e.getValue()[0]) continue;
            out.add(LangHelpers.localize("tooltip.machine_blueprint.repeat", e.getKey(), s.repeat(e.getKey())));
        }
        for (String c : ranges.sides.keySet()) {
            if (s.side(c) == 0) continue;
            out.add(LangHelpers.localize("tooltip.machine_blueprint.side", c, s.side(c)));
        }
        return out;
    }

    /** The material list, worked out again only when the blueprint or the inventory changes. */
    private static final class MaterialLines {

        private final Supplier<ItemStack> held;
        private final IInventory inventory;
        private String shownFor;
        private List<String> lines = new ArrayList<>();

        MaterialLines(Supplier<ItemStack> held, IInventory inventory) {
            this.held = held;
            this.inventory = inventory;
        }

        String line(int i) {
            ItemStack stack = held.get();
            if (stack == null) return "";
            Map<String, Integer> required = BlueprintMaterials.required(stack);
            Map<String, Integer> carried = BlueprintMaterials.carried(required, inventory);
            String key = String.valueOf(stack.getTagCompound()) + carried;
            if (!key.equals(shownFor)) {
                shownFor = key;
                lines = format(required, carried);
            }
            return i < lines.size() ? lines.get(i) : "";
        }

        private static List<String> format(Map<String, Integer> required, Map<String, Integer> carried) {
            Map<String, Integer> missing = BlueprintPlan.missing(required, carried);
            List<String> out = new ArrayList<>();
            int shown = 0;
            for (Map.Entry<String, Integer> e : required.entrySet()) {
                if (shown == MATERIAL_LINES - 1 && required.size() > MATERIAL_LINES) {
                    out.add(LangHelpers.localize("gui.diymultiblock.blueprint.more", required.size() - shown));
                    break;
                }
                ItemStack item = BlueprintMaterials.display(e.getKey());
                String name = item != null ? item.getDisplayName() : e.getKey();
                int have = carried.getOrDefault(e.getKey(), 0);
                EnumChatFormatting colour = missing.containsKey(e.getKey()) ? EnumChatFormatting.RED
                    : EnumChatFormatting.DARK_GREEN;
                out.add(name + " " + colour + have + "/" + e.getValue());
                shown++;
            }
            return out;
        }
    }
}
