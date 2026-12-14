package chlorine.diymultiblock.common.configcheck;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

/**
 * A Windows client and a Linux server hold the same pack with different line ends, and some editors add a BOM.
 * Neither may count as a difference. The bytes are never decoded: a file read in the wrong charset once turned
 * Japanese into mojibake (MS932), so two files that differ only in encoding do count as different.
 */
class ContentHashTest {

    private static byte[] utf8(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    @Test
    void aBomDoesNotChangeTheHash() {
        byte[] plain = utf8("{\"a\": 1}\n");
        byte[] bom = new byte[plain.length + 3];
        bom[0] = (byte) 0xEF;
        bom[1] = (byte) 0xBB;
        bom[2] = (byte) 0xBF;
        System.arraycopy(plain, 0, bom, 3, plain.length);
        assertEquals(ContentHash.of(plain), ContentHash.of(bom));
    }

    @Test
    void crlfAndLfHashAlike() {
        assertEquals(ContentHash.of(utf8("{\n  \"a\": 1\n}\n")), ContentHash.of(utf8("{\r\n  \"a\": 1\r\n}\r\n")));
    }

    @Test
    void aLoneCrIsContentNotALineEnd() {
        assertNotEquals(ContentHash.of(utf8("a\rb")), ContentHash.of(utf8("a\nb")));
    }

    @Test
    void aBomInsideTheFileIsContent() {
        byte[] inner = utf8("a﻿b");
        assertNotEquals(ContentHash.of(utf8("ab")), ContentHash.of(inner));
    }

    @Test
    void theSameTextInAnotherEncodingDiffers() {
        String text = "{\"name\": \"機械\"}";
        assertNotEquals(ContentHash.of(utf8(text)), ContentHash.of(text.getBytes(Charset.forName("MS932"))));
    }

    @Test
    void differentContentDiffers() {
        assertNotEquals(ContentHash.of(utf8("{\"a\": 1}")), ContentHash.of(utf8("{\"a\": 2}")));
    }
}
