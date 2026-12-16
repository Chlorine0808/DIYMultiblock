package chlorine.diymultiblock.common.item;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.common.init.MachineryBlocks;
import chlorine.diymultiblock.structure.BlockResolver;
import chlorine.diymultiblock.structure.BlueprintPlan;
import chlorine.diymultiblock.structure.PlacingItem;
import chlorine.diymultiblock.structure.StructureManager;

/** The blocks a blueprint's chosen form needs, matched against an inventory (C6 P6, P7). */
public final class BlueprintMaterials {

    private BlueprintMaterials() {}

    /** Block id to count; empty for a blank blueprint or an unknown structure. */
    public static Map<String, Integer> required(ItemStack blueprint) {
        String name = ItemMachineBlueprint.getStructureName(blueprint);
        IStructureEntry entry = name == null ? null
            : StructureManager.getInstance()
                .getCustomStructure(name);
        if (entry == null) return Collections.emptyMap();
        String controller = Block.blockRegistry.getNameForObject(MachineryBlocks.MACHINE_CONTROLLER.getBlock());
        return BlueprintPlan.materials(
            entry,
            ItemMachineBlueprint.getBuildSettings(blueprint),
            StructureManager.getInstance()::getCustomStructure,
            controller);
    }

    /** How many of each required block the inventory holds. */
    public static Map<String, Integer> carried(Map<String, Integer> required, IInventory inventory) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (String id : required.keySet()) {
            BlockResolver.ResolvedBlock resolved = BlockResolver.resolve(id);
            if (resolved == null || resolved.block == null) continue;
            Item item = PlacingItem.of(resolved.block);
            int count = 0;
            for (int i = 0; i < inventory.getSizeInventory(); i++) {
                ItemStack s = inventory.getStackInSlot(i);
                if (s != null && s.getItem() == item && (resolved.anyMeta || s.getItemDamage() == resolved.meta)) {
                    count += s.stackSize;
                }
            }
            out.put(id, count);
        }
        return out;
    }

    /** The item a block id shows as; null when it does not resolve. */
    public static ItemStack display(String id) {
        BlockResolver.ResolvedBlock resolved = BlockResolver.resolve(id);
        if (resolved == null || resolved.block == null) return null;
        Item item = PlacingItem.of(resolved.block);
        return item == null ? null : new ItemStack(item, 1, resolved.anyMeta ? 0 : resolved.meta);
    }

    /** "Stone Bricks x12, Glass x4". */
    public static String describe(Map<String, Integer> counts) {
        StringBuilder sb = new StringBuilder();
        counts.forEach((id, n) -> {
            if (sb.length() > 0) sb.append(", ");
            ItemStack shown = display(id);
            sb.append(shown != null ? shown.getDisplayName() : id)
                .append(" x")
                .append(n);
        });
        return sb.toString();
    }
}
