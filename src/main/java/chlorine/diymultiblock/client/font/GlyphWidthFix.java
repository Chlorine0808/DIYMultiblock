package chlorine.diymultiblock.client.font;

import java.lang.reflect.Field;

import net.minecraft.client.gui.FontRenderer;

import chlorine.diymultiblock.util.Logger;
import cpw.mods.fml.relauncher.ReflectionHelper;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Keeps the unicode font drawing past glyphs whose start column is 8 or more, the full-width "（"
 * among them. FontRenderer reads that column from a signed byte and the pen jumps off the line.
 */
@SideOnly(Side.CLIENT)
public final class GlyphWidthFix {

    /** The last start column a signed byte can hold; columns before a glyph's start are blank. */
    private static final int LAST_SAFE_START = 7;

    private GlyphWidthFix() {}

    /** Moves every start column past {@link #LAST_SAFE_START} back to it; returns how many glyphs changed. */
    public static int fix(byte[] glyphWidth) {
        int fixed = 0;
        for (int c = 0; c < glyphWidth.length; c++) {
            int packed = glyphWidth[c] & 0xFF;
            int start = packed >>> 4;
            if (start <= LAST_SAFE_START) continue;
            int end = packed & 15;
            glyphWidth[c] = (byte) (Math.min(LAST_SAFE_START, end) << 4 | end);
            fixed++;
        }
        return fixed;
    }

    /** Fixes the table this renderer read at construction; it is not read again on resource reloads. */
    public static void apply(FontRenderer renderer) {
        if (renderer == null) return;
        try {
            Field field = ReflectionHelper.findField(FontRenderer.class, "glyphWidth", "field_78287_e");
            int fixed = fix((byte[]) field.get(renderer));
            Logger.info("Fixed {} unicode glyphs that stopped the font from drawing on", fixed);
        } catch (ReflectiveOperationException | RuntimeException e) {
            Logger.warn("Could not fix the unicode glyph widths: {}", e.toString());
        }
    }
}
