package chlorine.diymultiblock.common.configcheck;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/** How the client's config list differs from the server's. */
public final class ConfigDiff {

    public enum Kind {
        SERVER_ONLY,
        CLIENT_ONLY,
        DIFFERENT
    }

    public static final class Entry {

        public final Kind kind;
        public final String path;

        Entry(Kind kind, String path) {
            this.kind = kind;
            this.path = path;
        }
    }

    private final List<String> serverOnly = new ArrayList<>(), clientOnly = new ArrayList<>(),
        different = new ArrayList<>();

    private ConfigDiff() {}

    public static ConfigDiff between(Map<String, Long> server, Map<String, Long> client) {
        ConfigDiff d = new ConfigDiff();
        TreeSet<String> paths = new TreeSet<>(server.keySet());
        paths.addAll(client.keySet());
        for (String p : paths) {
            Long s = server.get(p), c = client.get(p);
            if (c == null) d.serverOnly.add(p);
            else if (s == null) d.clientOnly.add(p);
            else if (!s.equals(c)) d.different.add(p);
        }
        return d;
    }

    public boolean isEmpty() {
        return size() == 0;
    }

    public int size() {
        return serverOnly.size() + clientOnly.size() + different.size();
    }

    public List<String> onlyOnServer() {
        return Collections.unmodifiableList(serverOnly);
    }

    public List<String> onlyOnClient() {
        return Collections.unmodifiableList(clientOnly);
    }

    public List<String> differs() {
        return Collections.unmodifiableList(different);
    }

    /** Server only, then client only, then different; each sorted by path. */
    public List<Entry> entries() {
        List<Entry> out = new ArrayList<>(size());
        for (String p : serverOnly) out.add(new Entry(Kind.SERVER_ONLY, p));
        for (String p : clientOnly) out.add(new Entry(Kind.CLIENT_ONLY, p));
        for (String p : different) out.add(new Entry(Kind.DIFFERENT, p));
        return out;
    }
}
