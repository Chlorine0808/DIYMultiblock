package chlorine.diymultiblock.api.modular;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

/**
 * A colour a player can put on a port, used to divide one machine's ports into
 * independent groups.
 *
 * <h2>The declaration order is a numbering shared with three other things</h2>
 *
 * <pre>
 * vanilla wool metadata          0 = white ... 15 = black
 * AE2's AEColor.ordinal()        0 = White ... 15 = Black, 16 = Transparent
 * Forge's Block.recolourBlock    the colour argument arrives in that same numbering
 * </pre>
 *
 * Matching it is what makes spray compatibility nearly free: AE2's Color
 * Applicator falls back to {@code blk.recolourBlock(w, x, y, z, side,
 * newColor.ordinal())} when a tile does not implement its own colour interface,
 * so a port only has to read that argument as an index into this enum.
 *
 * <p>
 * {@link #NONE} sits at 16 so it lines up with {@code AEColor.Transparent},
 * which is how the Color Applicator clears a colour. Without that, a painted
 * port could never be unpainted with the same tool.
 *
 * <h2>Dyes are matched by ore dictionary name</h2>
 *
 * Each colour holds its {@code dyeXxx} ore name, so no outside enum order is
 * involved. Getting the pairing wrong swaps colours rather than failing, which is
 * why it is pinned by a test.
 *
 * <h2>Adding or renaming</h2>
 *
 * Neither is available. The name is what a port's NBT holds and the position is
 * the shared numbering, so this enum is fixed at the sixteen dye colours plus
 * "unpainted".
 */
public enum PortColor {

    // spotless:off
    WHITE      (0xF0F0F0, "dyeWhite"),
    ORANGE     (0xEB8844, "dyeOrange"),
    MAGENTA    (0xC354CD, "dyeMagenta"),
    LIGHT_BLUE (0x6689D3, "dyeLightBlue"),
    YELLOW     (0xDECF2A, "dyeYellow"),
    LIME       (0x41CD34, "dyeLime"),
    PINK       (0xD88198, "dyePink"),
    GRAY       (0x434343, "dyeGray"),
    LIGHT_GRAY (0xABABAB, "dyeLightGray"),
    CYAN       (0x287697, "dyeCyan"),
    PURPLE     (0x7B2FBE, "dyePurple"),
    BLUE       (0x253192, "dyeBlue"),
    BROWN      (0x51301A, "dyeBrown"),
    GREEN      (0x3B511A, "dyeGreen"),
    RED        (0xB3312C, "dyeRed"),
    BLACK      (0x1E1B1B, "dyeBlack"),

    /** Not painted. Numbered to match {@code AEColor.Transparent}. */
    NONE       (0xFFFFFF, null);
    // spotless:on

    /**
     * Cached so that reading a colour index does not clone the array. Ports are
     * grouped by colour every tick a machine looks for a recipe.
     */
    private static final PortColor[] VALUES = values();

    private final int rgb;
    private final String dyeOreName;

    PortColor(int rgb, String dyeOreName) {
        this.rgb = rgb;
        this.dyeOreName = dyeOreName;
    }

    /**
     * The colour as {@code 0xRRGGBB}, which is the form {@code colorMultiplier}
     * wants. {@link #NONE} answers white, so an unpainted port renders untinted.
     */
    public int getRgb() {
        return rgb;
    }

    /** Whether this is an actual colour rather than the absence of one. */
    public boolean isColored() {
        return this != NONE;
    }

    /**
     * What a painted port should render as, given what it would have rendered as
     * otherwise.
     *
     * A port's own colour wins over the machine's structure tint. That is the whole
     * point of painting one: the groups have to be tellable apart at a glance, which
     * they would not be if the machine's own colour scheme stayed on top. An unpainted
     * port is unchanged.
     *
     * @param fallback the tint with no colour on the port - structure tint, or the
     *                 configured default
     */
    public int tintOr(int fallback) {
        return isColored() ? rgb : fallback;
    }

    /**
     * The number vanilla wool metadata, {@code AEColor.ordinal()} and
     * {@code recolourBlock}'s colour argument all use for this colour.
     */
    public int toColorIndex() {
        return ordinal();
    }

    /**
     * The colour a wool metadata / {@code AEColor.ordinal()} / {@code
     * recolourBlock} number refers to.
     *
     * Anything outside the range answers {@link #NONE} rather than throwing. The
     * numbers come from other mods, and a port that quietly stays unpainted is a
     * better outcome than a crash inside someone else's item.
     */
    public static PortColor fromColorIndex(int index) {
        if (index < 0 || index >= VALUES.length) return NONE;
        return VALUES[index];
    }

    /**
     * The colour a stored name refers to, or {@link #NONE} for a name that matches
     * nothing.
     *
     * Names are what NBT holds, and NBT crosses builds and gets hand-edited. Falling
     * back beats {@code valueOf}, which throws - and something reading a port's colour
     * is usually deep inside loading a chunk.
     */
    public static PortColor fromName(String name) {
        if (name == null || name.isEmpty()) return NONE;
        for (PortColor color : VALUES) {
            if (color.name()
                .equals(name)) {
                return color;
            }
        }
        return NONE;
    }

    /** The ore dictionary name of the dye for this colour, or null for {@link #NONE}. */
    public String getDyeOreName() {
        return dyeOreName;
    }

    /**
     * The colour a dye item applies, or null if the item is not a dye. An item under
     * several dye names takes the first colour in declaration order.
     */
    public static PortColor fromDyeOreNames(Collection<String> oreNames) {
        for (PortColor color : VALUES) {
            if (color.dyeOreName != null && oreNames.contains(color.dyeOreName)) return color;
        }
        return null;
    }

    /** The colour a dye item applies, or null if the item is not a dye. */
    public static PortColor fromDye(ItemStack stack) {
        if (stack == null || stack.getItem() == null) return null;
        int[] ids = OreDictionary.getOreIDs(stack);
        List<String> names = new ArrayList<>(ids.length);
        for (int id : ids) {
            names.add(OreDictionary.getOreName(id));
        }
        return fromDyeOreNames(names);
    }

    public String getUnlocalizedName() {
        return "gui.port_color." + name();
    }
}
