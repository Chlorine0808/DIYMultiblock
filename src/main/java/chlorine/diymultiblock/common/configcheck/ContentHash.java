package chlorine.diymultiblock.common.configcheck;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** A short hash of a config file's bytes that ignores a leading UTF-8 BOM and CRLF line ends. */
public final class ContentHash {

    private ContentHash() {}

    public static long of(byte[] bytes) {
        return digest(normalize(bytes));
    }

    public static long ofText(String text) {
        return digest(text.getBytes(StandardCharsets.UTF_8));
    }

    static byte[] normalize(byte[] bytes) {
        int start = bytes.length >= 3 && (bytes[0] & 0xFF) == 0xEF
            && (bytes[1] & 0xFF) == 0xBB
            && (bytes[2] & 0xFF) == 0xBF ? 3 : 0;
        ByteArrayOutputStream out = new ByteArrayOutputStream(bytes.length - start);
        for (int i = start; i < bytes.length; i++) {
            if (bytes[i] == '\r' && i + 1 < bytes.length && bytes[i + 1] == '\n') continue;
            out.write(bytes[i]);
        }
        return out.toByteArray();
    }

    /** The first 8 bytes of SHA-256: enough to tell edits apart, and small enough to send hundreds of. */
    private static long digest(byte[] bytes) {
        try {
            byte[] sha = MessageDigest.getInstance("SHA-256")
                .digest(bytes);
            long h = 0;
            for (int i = 0; i < 8; i++) h = (h << 8) | (sha[i] & 0xFF);
            return h;
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is missing from this JVM", e);
        }
    }
}
