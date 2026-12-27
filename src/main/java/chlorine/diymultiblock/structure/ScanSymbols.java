package chlorine.diymultiblock.structure;

import java.util.LinkedHashMap;
import java.util.Map;

/** Hands out one symbol per kind of block, for a scan. Never the reserved ones: Q, _ and space. */
final class ScanSymbols {

    private static final String FIRST = "ABCDEFGHIJKLMNOPRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    /**
     * First and last character of the letters used after those: accented Latin, then CJK. StructureLib keeps
     * everything from U+A000 up for its own marks in a shape, so nothing there may be a symbol.
     */
    private static final char[][] MORE = { { 0x00C0, 0x00D6 }, { 0x00D8, 0x00F6 }, { 0x00F8, 0x024F },
        { 0x4E00, 0x9FA5 } };

    private final Map<String, Character> byBlock = new LinkedHashMap<>();

    /** The block's symbol, the same one each time; null when every symbol is taken. */
    Character of(String blockId) {
        Character known = byBlock.get(blockId);
        if (known != null) return known;
        Character next = at(byBlock.size());
        if (next != null) byBlock.put(blockId, next);
        return next;
    }

    private static Character at(int index) {
        if (index < FIRST.length()) return FIRST.charAt(index);
        int left = index - FIRST.length();
        for (char[] range : MORE) {
            int size = range[1] - range[0] + 1;
            if (left < size) return (char) (range[0] + left);
            left -= size;
        }
        return null;
    }
}
