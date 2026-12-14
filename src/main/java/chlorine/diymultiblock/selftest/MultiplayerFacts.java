package chlorine.diymultiblock.selftest;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;

/** The files the selftest server and client of the multiplayer check pass each other in the report folder. */
public final class MultiplayerFacts {

    /** Written by the server once the machines stand: where they are and where the player stands. */
    public static final String READY_FILE = "client-ready.properties";
    /** Written by the client before it leaves: what its GUIs showed. */
    public static final String CLIENT_FILE = "client-facts.properties";

    /**
     * The client's config/diymultiblock in the multiplayer check: a copy of the selftest server's, since the config
     * check refuses a client whose files differ. Set by build.gradle.
     */
    public static final String CONFIG_DIR_PROPERTY = "diymultiblock.selftest.client.configDir";

    /** Ready file keys, each "x,y,z". */
    public static final String RUN = "run", ENERGY = "energy", FLUID = "fluid", COND = "cond", STAND = "stand";

    private MultiplayerFacts() {}

    /** An empty map when the file is missing or unreadable. */
    public static Map<String, String> read(File file) {
        Map<String, String> out = new TreeMap<>();
        if (!file.isFile()) return out;
        Properties p = new Properties();
        try (Reader r = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
            p.load(r);
        } catch (IOException e) {
            return out;
        }
        for (String name : p.stringPropertyNames()) out.put(name, p.getProperty(name));
        return out;
    }

    /** Writes to a temporary file first, so the other side never reads half a file. */
    public static void write(File file, Map<String, String> facts) throws IOException {
        Properties p = new Properties();
        for (Map.Entry<String, String> e : facts.entrySet()) {
            if (e.getValue() != null) p.setProperty(e.getKey(), e.getValue());
        }
        file.getParentFile()
            .mkdirs();
        File tmp = new File(file.getParentFile(), file.getName() + ".tmp");
        try (Writer w = new OutputStreamWriter(new FileOutputStream(tmp), StandardCharsets.UTF_8)) {
            p.store(w, "DIY Multiblock! multiplayer check");
        }
        if (file.exists() && !file.delete()) throw new IOException("could not replace " + file);
        if (!tmp.renameTo(file)) throw new IOException("could not rename " + tmp + " to " + file);
    }

    public static int[] position(String value) {
        if (value == null) return null;
        String[] parts = value.split(",");
        if (parts.length != 3) return null;
        try {
            return new int[] { Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim()),
                Integer.parseInt(parts[2].trim()) };
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static String position(int x, int y, int z) {
        return x + "," + y + "," + z;
    }
}
