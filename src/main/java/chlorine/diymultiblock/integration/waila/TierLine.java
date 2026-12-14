package chlorine.diymultiblock.integration.waila;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;

/** Carries the formed machine's component tiers and repeat counts to the controller's WAILA. */
public final class TierLine {

    private static final String TIERS = "componentTiers";
    private static final String SLICES = "sliceCount";
    private static final String NAMED = "sliceLine";

    private TierLine() {}

    /** @param sliceCounts each repeat's count in slice order; two or more are listed by name */
    public static void write(NBTTagCompound tag, Map<String, Integer> tiers, int sliceCount,
        Map<String, Integer> sliceCounts) {
        if (!tiers.isEmpty()) {
            NBTTagCompound t = new NBTTagCompound();
            for (Map.Entry<String, Integer> e : tiers.entrySet()) t.setInteger(e.getKey(), e.getValue());
            tag.setTag(TIERS, t);
        }
        if (sliceCounts.size() > 1) {
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, Integer> e : sliceCounts.entrySet()) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(e.getKey())
                    .append(" ×")
                    .append(e.getValue());
            }
            tag.setString(NAMED, sb.toString());
        } else if (sliceCount > 0) tag.setInteger(SLICES, sliceCount);
    }

    /** "body ×3, coil ×2" for a structure with several repeats; null otherwise. */
    public static String namedSlices(NBTTagCompound tag) {
        if (tag == null || !tag.hasKey(NAMED)) return null;
        return tag.getString(NAMED);
    }

    /** "booster 2, casing 3", by component name; null when no tier was sent. */
    public static String tiers(NBTTagCompound tag) {
        if (tag == null || !tag.hasKey(TIERS)) return null;
        NBTTagCompound t = tag.getCompoundTag(TIERS);
        List<String> names = new ArrayList<>();
        for (Object key : t.func_150296_c()) names.add((String) key);
        if (names.isEmpty()) return null;
        Collections.sort(names);
        StringBuilder sb = new StringBuilder();
        for (String name : names) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(name)
                .append(' ')
                .append(t.getInteger(name));
        }
        return sb.toString();
    }

    /** The one repeat's formed count; null without a repeat or with several. */
    public static Integer slices(NBTTagCompound tag) {
        if (tag == null || !tag.hasKey(SLICES)) return null;
        return tag.getInteger(SLICES);
    }
}
