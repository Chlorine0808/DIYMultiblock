package chlorine.diymultiblock.structure;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;

import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.core.IStructureLayer;
import chlorine.diymultiblock.api.structure.core.ISymbolMapping;
import chlorine.diymultiblock.api.structure.core.TieredBlockMapping;

/**
 * The form a blueprint builds (C6): a tier per component (1 is the lowest), a count per repeatable
 * layer and a tier per side-structure component (0 builds none). Kept in the blueprint's NBT.
 */
public final class BuildSettings {

    public static final String NBT_KEY = "build";

    /** What each choice can be for one structure. */
    public static final class Ranges {

        /** Component to its number of tiers. */
        public final Map<String, Integer> tiers = new LinkedHashMap<>();
        /** Layer to {min, max}. */
        public final Map<String, int[]> repeats = new LinkedHashMap<>();
        /** Side-structure component to its highest value. */
        public final Map<String, Integer> sides = new LinkedHashMap<>();
    }

    private final Map<String, Integer> tiers = new LinkedHashMap<>();
    private final Map<String, Integer> repeats = new LinkedHashMap<>();
    private final Map<String, Integer> sides = new LinkedHashMap<>();

    private BuildSettings() {}

    public static BuildSettings fromNbt(NBTTagCompound tag) {
        BuildSettings s = new BuildSettings();
        if (tag != null) {
            read(tag.getCompoundTag("tiers"), s.tiers);
            read(tag.getCompoundTag("repeats"), s.repeats);
            read(tag.getCompoundTag("sides"), s.sides);
        }
        return s;
    }

    public NBTTagCompound toNbt() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("tiers", write(tiers));
        tag.setTag("repeats", write(repeats));
        tag.setTag("sides", write(sides));
        return tag;
    }

    public static Ranges ranges(IStructureEntry entry) {
        Ranges r = new Ranges();
        for (ISymbolMapping mapping : entry.getMappings()
            .values()) {
            if (mapping instanceof TieredBlockMapping tiered) {
                int n = BlockResolver.orderByTier(tiered.getTiers())
                    .size();
                r.tiers.merge(tiered.getComponentName(), n, Math::max);
            }
        }
        List<IStructureLayer> layers = entry.getLayers();
        int i = StructureSlices.repeatIndex(layers);
        if (i >= 0) {
            IStructureLayer layer = layers.get(i);
            r.repeats.put(
                layerLabel(layer, i),
                new int[] { layer.getRepeat()
                    .getMin(),
                    layer.getRepeat()
                        .getMax() });
        }
        r.sides.putAll(StructurePreviewPlan.sideMaxima(entry));
        return r;
    }

    /** A copy holding a value for every choice the structure has, each inside its range. */
    public BuildSettings clampTo(IStructureEntry entry) {
        Ranges r = ranges(entry);
        BuildSettings out = new BuildSettings();
        r.tiers.forEach((k, max) -> out.tiers.put(k, clamp(tiers.getOrDefault(k, 1), 1, max)));
        r.repeats.forEach((k, mm) -> out.repeats.put(k, clamp(repeats.getOrDefault(k, mm[0]), mm[0], mm[1])));
        r.sides.forEach((k, max) -> out.sides.put(k, clamp(sides.getOrDefault(k, 0), 0, max)));
        return out;
    }

    /** The slider values {@link StructurePreviewPlan} builds from. */
    public Map<String, Integer> planValues(IStructureEntry entry) {
        Map<String, Integer> out = new LinkedHashMap<>();
        String repeatChannel = StructurePreviewPlan.repeatChannel(entry);
        if (repeatChannel != null) {
            int i = StructureSlices.repeatIndex(entry.getLayers());
            out.put(
                repeatChannel,
                repeat(
                    layerLabel(
                        entry.getLayers()
                            .get(i),
                        i)));
        }
        sides.forEach((k, v) -> out.put(StructurePreviewPlan.componentChannel(entry, k), v));
        return out;
    }

    /** The chosen tier, 1 for the lowest; 0 when nothing is chosen. */
    public int tier(String component) {
        return tiers.getOrDefault(component, 0);
    }

    public int repeat(String layer) {
        return repeats.getOrDefault(layer, 0);
    }

    public int side(String component) {
        return sides.getOrDefault(component, 0);
    }

    public void setTier(String component, int tier) {
        tiers.put(component, tier);
    }

    public void setRepeat(String layer, int count) {
        repeats.put(layer, count);
    }

    public void setSide(String component, int tier) {
        sides.put(component, tier);
    }

    /** The name a layer goes by in the settings; an unnamed layer by its index. */
    public static String layerLabel(IStructureLayer layer, int index) {
        String name = layer.getName();
        return name != null && !name.isEmpty() ? name : "layer " + index;
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private static void read(NBTTagCompound tag, Map<String, Integer> into) {
        for (Object key : tag.func_150296_c()) {
            into.put((String) key, tag.getInteger((String) key));
        }
    }

    private static NBTTagCompound write(Map<String, Integer> from) {
        NBTTagCompound tag = new NBTTagCompound();
        from.forEach(tag::setInteger);
        return tag;
    }
}
