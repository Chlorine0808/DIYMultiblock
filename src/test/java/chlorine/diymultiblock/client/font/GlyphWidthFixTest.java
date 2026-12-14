package chlorine.diymultiblock.client.font;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * FontRenderer.renderUnicodeChar reads a glyph's start column as {@code glyphWidth[c] >>> 4} on a
 * signed byte. A glyph starting at column 8 or later - the full-width "（" is one, 0x9c - turns that
 * into about 2^28, the pen jumps far to the left and nothing after the glyph is drawn (CL1, CL2).
 * The fix moves such starts to column 7, which is blank for these glyphs, so the byte stays positive.
 */
@DisplayName("左端が 8 列目以降のグリフで描画が止まらない")
class GlyphWidthFixTest {

    @Test
    @DisplayName("全角の括弧（0x9c）は左端を 7 列目にし，右端はそのまま")
    void fullWidthParenthesisStartsAtColumnSeven() {
        byte[] widths = new byte[0x10000];
        widths[0xFF08] = (byte) 0x9c;

        int fixed = GlyphWidthFix.fix(widths);

        assertEquals(1, fixed);
        assertEquals(0x7c, widths[0xFF08]);
        assertEquals(12, widths[0xFF08] & 15);
    }

    @Test
    @DisplayName("左端が 7 列目までのグリフと空のグリフは変えない")
    void glyphsStartingBeforeColumnEightAreLeftAlone() {
        byte[] widths = new byte[0x10000];
        widths['ア'] = 0x0f;
        widths[0xFF1A] = 0x78;

        int fixed = GlyphWidthFix.fix(widths);

        assertEquals(0, fixed);
        assertEquals(0x0f, widths['ア']);
        assertEquals(0x78, widths[0xFF1A]);
        assertEquals(0, widths['a']);
    }
}
