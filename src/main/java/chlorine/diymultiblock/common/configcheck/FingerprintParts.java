package chlorine.diymultiblock.common.configcheck;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Splits a config list into packet-sized parts and puts them back together on the client. */
public final class FingerprintParts {

    /** Under the 32767 bytes a 1.7.10 custom payload can hold, leaving room for the channel and header. */
    public static final int PART_BYTES = 30000;

    private FingerprintParts() {}

    /** Bytes the entries take on the wire: a varint length (at most 3 bytes), the UTF-8 path and the hash. */
    static int bytes(Map<String, Long> entries) {
        int n = 0;
        for (String path : entries.keySet()) n += entryBytes(path);
        return n;
    }

    private static int entryBytes(String path) {
        return 3 + path.getBytes(StandardCharsets.UTF_8).length + 8;
    }

    /** At least one part, so an empty list is still sent and compared. */
    public static List<Map<String, Long>> split(Map<String, Long> all, int budget) {
        List<Map<String, Long>> parts = new ArrayList<>();
        Map<String, Long> part = new TreeMap<>();
        int used = 0;
        for (Map.Entry<String, Long> e : all.entrySet()) {
            int size = entryBytes(e.getKey());
            if (!part.isEmpty() && used + size > budget) {
                parts.add(part);
                part = new TreeMap<>();
                used = 0;
            }
            part.put(e.getKey(), e.getValue());
            used += size;
        }
        parts.add(part);
        return parts;
    }

    /** Collects the parts of one send; a first part starts a new send and drops what was left of the last. */
    public static final class Assembler {

        private int session = -1, expected;
        private Map<String, Long> collected = new TreeMap<>();

        /** The whole list once the last part of the current send arrives, else null. */
        public Map<String, Long> accept(int session, int index, int count, Map<String, Long> entries) {
            if (index == 0) {
                this.session = session;
                expected = 0;
                collected = new TreeMap<>();
            }
            if (session != this.session || index != expected) return null;
            collected.putAll(entries);
            expected++;
            if (expected < count) return null;
            this.session = -1;
            return collected;
        }
    }
}
