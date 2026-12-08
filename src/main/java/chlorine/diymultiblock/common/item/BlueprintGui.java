package chlorine.diymultiblock.common.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.ToIntFunction;

import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.factory.PlayerInventoryGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.ButtonWidget;

import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.client.gui.blueprint.BlueprintPreview;
import chlorine.diymultiblock.structure.BlueprintPlan;
import chlorine.diymultiblock.structure.BuildSettings;
import chlorine.diymultiblock.structure.StructureManager;
import chlorine.diymultiblock.util.LangHelpers;

/**
 * The blueprint's build GUI (C6): the 3D view on the left, a ◀ ▶ row per choice on the right and the
 * material list below. Every click writes the blueprint's NBT on both sides, so closing keeps it.
 */
final class BlueprintGui {

    private static final int PREVIEW = 130;
    private static final int RIGHT = PREVIEW + 14;
    private static final int ROW = 13;
    private static final int MATERIAL_LINES = 8;
    private static final int WIDTH = 310;

    private BlueprintGui() {}

    static ModularPanel build(PlayerInventoryGuiData data, PanelSyncManager sync) {
        ItemStack opened = data.getUsedItemStack();
        IStructureEntry entry = StructureManager.getInstance()
            .getCustomStructure(ItemMachineBlueprint.getStructureName(opened));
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
            row(
                panel,
                sync,
                data,
                entry,
                "tier_" + c,
                IKey.lang("gui.diymultiblock.blueprint.tier", c),
                y,
                s -> s.tier(c),
                (s, v) -> s.setTier(c, v));
            y += ROW;
        }
        for (Map.Entry<String, int[]> e : ranges.repeats.entrySet()) {
            String l = e.getKey();
            row(
                panel,
                sync,
                data,
                entry,
                "repeat_" + l,
                IKey.lang("gui.diymultiblock.blueprint.repeat", l),
                y,
                s -> s.repeat(l),
                (s, v) -> s.setRepeat(l, v));
            y += ROW;
        }
        for (Map.Entry<String, Integer> e : ranges.sides.entrySet()) {
            String c = e.getKey();
            row(
                panel,
                sync,
                data,
                entry,
                "side_" + c,
                IKey.lang("gui.diymultiblock.blueprint.side", c),
                y,
                s -> s.side(c),
                (s, v) -> s.setSide(c, v));
            y += ROW;
        }

        panel.child(
            IKey.lang("gui.diymultiblock.blueprint.materials")
                .asWidget()
                .pos(RIGHT, listTop));
        MaterialLines lines = new MaterialLines(data);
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
                BlueprintPreview.create(data::getUsedItemStack, PREVIEW, PREVIEW)
                    .pos(7, 18));
        }
        return panel;
    }

    /** One choice: its name, ◀, the value and ▶. The setter clamps, so the buttons need not. */
    private static void row(ModularPanel panel, PanelSyncManager sync, PlayerInventoryGuiData data,
        IStructureEntry entry, String key, IKey label, int y, ToIntFunction<BuildSettings> get,
        BiConsumer<BuildSettings, Integer> set) {
        IntSyncValue value = new IntSyncValue(() -> get.applyAsInt(settings(data, entry)), v -> {
            BuildSettings s = settings(data, entry);
            set.accept(s, v);
            ItemMachineBlueprint.setBuildSettings(data.getUsedItemStack(), s.clampTo(entry));
        });
        value.allowC2S();
        sync.syncValue(key, value);

        panel.child(
            label.asWidget()
                .pos(RIGHT, y + 2));
        panel.child(
            new ButtonWidget<>().size(12, 12)
                .pos(WIDTH - 50, y)
                .overlay(IKey.str("<"))
                .onMousePressed(b -> {
                    value.setValue(value.getIntValue() - 1);
                    return true;
                }));
        panel.child(
            IKey.dynamic(() -> String.valueOf(value.getIntValue()))
                .asWidget()
                .pos(WIDTH - 34, y + 2));
        panel.child(
            new ButtonWidget<>().size(12, 12)
                .pos(WIDTH - 19, y)
                .overlay(IKey.str(">"))
                .onMousePressed(b -> {
                    value.setValue(value.getIntValue() + 1);
                    return true;
                }));
    }

    private static BuildSettings settings(PlayerInventoryGuiData data, IStructureEntry entry) {
        return ItemMachineBlueprint.getBuildSettings(data.getUsedItemStack())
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

        private final PlayerInventoryGuiData data;
        private String shownFor;
        private List<String> lines = new ArrayList<>();

        MaterialLines(PlayerInventoryGuiData data) {
            this.data = data;
        }

        String line(int i) {
            ItemStack stack = data.getUsedItemStack();
            Map<String, Integer> required = BlueprintMaterials.required(stack);
            Map<String, Integer> carried = BlueprintMaterials.carried(required, data.getPlayer().inventory);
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
