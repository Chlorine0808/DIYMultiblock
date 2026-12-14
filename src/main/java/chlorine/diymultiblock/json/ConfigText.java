package chlorine.diymultiblock.json;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** Reads a config file as UTF-8, or in MS932 when its bytes are not UTF-8 (files written by older builds). */
public final class ConfigText {

    private ConfigText() {}

    public static String read(File file) throws IOException {
        byte[] bytes = Files.readAllBytes(file.toPath());
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString();
        } catch (CharacterCodingException e) {
            text = new String(bytes, legacyCharset());
        }
        return text.startsWith("﻿") ? text.substring(1) : text;
    }

    public static Reader reader(File file) throws IOException {
        return new StringReader(read(file));
    }

    private static Charset legacyCharset() {
        return Charset.isSupported("MS932") ? Charset.forName("MS932") : Charset.defaultCharset();
    }
}
