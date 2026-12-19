package chlorine.diymultiblock.structure;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.gtnewhorizon.structurelib.structure.IItemSource;
import com.gtnewhorizon.structurelib.structure.IStructureElement.BlocksToPlace;
import com.gtnewhorizon.structurelib.util.ItemStackPredicate;

/**
 * The cells a survival build has yet to fill, found by a walk that places nothing (SH2). While {@link #during} runs,
 * every cell element reports to {@link #add} instead of placing.
 */
public final class OpenCells {

    private static final ThreadLocal<List<List<ItemStack>>> OPEN = new ThreadLocal<>();

    private OpenCells() {}

    /** Whether a counting walk is running on this thread. */
    public static boolean counting() {
        return OPEN.get() != null;
    }

    /** Records a cell that still lacks its block; a cell that names no item is left out. */
    public static void add(BlocksToPlace need) {
        List<List<ItemStack>> open = OPEN.get();
        if (open == null || need == null || need.getStacks() == null) return;
        List<ItemStack> candidates = new ArrayList<>();
        for (ItemStack s : need.getStacks()) if (s != null && s.getItem() != null) candidates.add(s);
        if (!candidates.isEmpty()) open.add(candidates);
    }

    /** Runs {@code walk} and returns the candidates of each open cell it met, in walk order. */
    public static List<List<ItemStack>> during(Runnable walk) {
        List<List<ItemStack>> open = new ArrayList<>();
        OPEN.set(open);
        try {
            walk.run();
        } finally {
            OPEN.remove();
        }
        return open;
    }

    /** What the open cells still need beyond what {@code source} holds, by item and meta. */
    public static Map<ItemStack, Integer> shortfall(List<List<ItemStack>> cells, IItemSource source) {
        Map<String, ItemStack> shown = new HashMap<>();
        List<List<String>> keyed = new ArrayList<>();
        for (List<ItemStack> cell : cells) {
            List<String> keys = new ArrayList<>();
            for (ItemStack s : cell) {
                String key = key(s);
                shown.putIfAbsent(key, s);
                keys.add(key);
            }
            keyed.add(keys);
        }
        Map<String, Integer> left = new HashMap<>();
        Map<String, Integer> missing = BuildShortfall.of(keyed, key -> {
            int n = left.computeIfAbsent(key, k -> available(source, shown.get(k)));
            if (n <= 0) return false;
            left.put(key, n - 1);
            return true;
        });
        if (missing.isEmpty()) return Collections.emptyMap();
        Map<ItemStack, Integer> out = new LinkedHashMap<>();
        missing.forEach((key, n) -> out.put(shown.get(key), n));
        return out;
    }

    /** The most a structure could ask of one item; bounds the dry run of a take. */
    private static final int ENOUGH = 1 << 16;

    private static int available(IItemSource source, ItemStack stack) {
        ItemStack one = stack.copy();
        one.stackSize = 1;
        int n = 0;
        for (int c : source.take(ItemStackPredicate.from(one, ItemStackPredicate.NBTMode.EXACT), true, ENOUGH)
            .values()) n += c;
        return n;
    }

    private static String key(ItemStack s) {
        return Item.itemRegistry.getNameForObject(s.getItem()) + ":" + s.getItemDamage();
    }
}
