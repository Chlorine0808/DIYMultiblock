package chlorine.diymultiblock.common.dump;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.google.gson.JsonObject;

/** Reads items.json and blocks.json rows from the live registries. */
public final class ItemBlockDump {

    private ItemBlockDump() {}

    static DumpCollector items(DumpCollector out) {
        for (Object key : Item.itemRegistry.getKeys()) {
            final String id = String.valueOf(key);
            final Item item = (Item) Item.itemRegistry.getObject(id);
            if (item == null) continue;
            out.attemptAll(id, () -> itemRows(id, item, out));
        }
        return out;
    }

    /** Every stack items.json lists, paired with its registry name, in registry order. */
    public static List<Map.Entry<String, ItemStack>> allStacks() {
        List<Map.Entry<String, ItemStack>> all = new ArrayList<>();
        for (Object key : Item.itemRegistry.getKeys()) {
            final String id = String.valueOf(key);
            final Item item = (Item) Item.itemRegistry.getObject(id);
            if (item == null) continue;
            for (ItemStack stack : subtypes(item)) {
                all.add(new AbstractMap.SimpleEntry<>(id, stack));
            }
        }
        return all;
    }

    private static List<JsonObject> itemRows(String id, Item item, DumpCollector out) {
        List<JsonObject> rows = new ArrayList<>();
        for (ItemStack stack : subtypes(item)) {
            try {
                rows.add(DumpFormat.itemRow(id, stack.getItemDamage(), stack.getDisplayName(), DumpFormat.modOf(id)));
            } catch (Throwable t) {
                out.fail(id + "@" + stack.getItemDamage(), t);
            }
        }
        return rows;
    }

    /** The creative-tab variants of an item, or the plain meta-0 stack when it lists none. */
    static List<ItemStack> subtypes(Item item) {
        List<ItemStack> stacks = new ArrayList<>();
        try {
            item.getSubItems(item, (CreativeTabs) item.getCreativeTab(), stacks);
        } catch (Throwable ignored) {
            stacks.clear();
        }
        stacks.removeIf(s -> s == null || s.getItem() == null);
        if (stacks.isEmpty()) stacks.add(new ItemStack(item, 1, 0));
        return stacks;
    }

    static DumpCollector blocks(DumpCollector out) {
        for (Object key : Block.blockRegistry.getKeys()) {
            final String id = String.valueOf(key);
            final Block block = (Block) Block.blockRegistry.getObject(id);
            if (block == null) continue;
            out.attempt(id, () -> blockRow(id, block));
        }
        return out;
    }

    private static JsonObject blockRow(String id, Block block) {
        Item item = Item.getItemFromBlock(block);
        List<Integer> metas = new ArrayList<>();
        String name = block.getLocalizedName();
        if (item != null) {
            List<ItemStack> stacks = subtypes(item);
            for (ItemStack stack : stacks) {
                metas.add(stack.getItemDamage());
            }
            name = stacks.get(0)
                .getDisplayName();
        }
        return DumpFormat.blockRow(id, metas, name, DumpFormat.modOf(id));
    }
}
