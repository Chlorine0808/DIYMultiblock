package chlorine.diymultiblock.json;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Builds before 992e8671 wrote config JSON in the JVM's default charset, MS932 on a Japanese Windows. Such a
 * tiers.json came out garbled once the readers moved to UTF-8 (MF16), so bytes that are not UTF-8 are read in
 * MS932 instead.
 */
@DisplayName("UTF-8 として読めない設定ファイルは MS932 で読み直す")
class ConfigTextTest {

    @Test
    @DisplayName("UTF-8 はそのまま読む")
    void readsUtf8(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("a.json");
        Files.write(file, "{\"ja_JP\":\"標準的な\"}".getBytes(StandardCharsets.UTF_8));

        assertEquals("{\"ja_JP\":\"標準的な\"}", ConfigText.read(file.toFile()));
    }

    @Test
    @DisplayName("先頭の BOM は外す")
    void dropsBom(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("a.json");
        Files.write(file, "﻿{}".getBytes(StandardCharsets.UTF_8));

        assertEquals("{}", ConfigText.read(file.toFile()));
    }

    @Test
    @DisplayName("古い版が MS932 で書いたファイルも化けずに読む")
    void readsOldMs932(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("tiers.json");
        Files.write(file, "{\"ja_JP\":\"標準的な\"}".getBytes(Charset.forName("MS932")));

        assertEquals("{\"ja_JP\":\"標準的な\"}", ConfigText.read(file.toFile()));
    }
}
