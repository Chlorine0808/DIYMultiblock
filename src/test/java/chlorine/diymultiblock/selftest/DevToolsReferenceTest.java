package chlorine.diymultiblock.selftest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.DIYMultiblock;

/** The released jar has no dev tools, so a class that names one outside a DEV_TOOLS check would crash there. */
@DisplayName("配布 jar に入れない開発用クラスへの参照")
class DevToolsReferenceTest {

    private static final String ROOT = "chlorine/diymultiblock/";
    private static final String[] LEFT_OUT = { ROOT + "selftest/", ROOT + "client/selftest/",
        ROOT + "client/nei/NeiShots" };

    @Test
    @DisplayName("DevTools を呼ぶのは DEV_TOOLS を見る 2 クラスだけ")
    void onlyTheGuardedCallersNameThem() throws Exception {
        Path classes = Paths.get(
            DIYMultiblock.class.getProtectionDomain()
                .getCodeSource()
                .getLocation()
                .toURI());
        assertTrue(Files.isDirectory(classes), classes + " is not a class folder");

        TreeSet<String> callers = new TreeSet<>();
        try (Stream<Path> files = Files.walk(classes)) {
            List<Path> all = files.filter(
                f -> f.toString()
                    .endsWith(".class"))
                .collect(Collectors.toList());
            for (Path file : all) {
                String name = classes.relativize(file)
                    .toString()
                    .replace('\\', '/')
                    // The multi-release copies of a class count as the class.
                    .replaceFirst("^META-INF/versions/\\d+/", "");
                if (!leftOut(name) && namesOne(file)) callers.add(name);
            }
        }
        assertEquals("[" + ROOT + "DIYMultiblock.class, " + ROOT + "MachineryModule.class]", callers.toString());
    }

    private static boolean leftOut(String name) {
        for (String prefix : LEFT_OUT) if (name.startsWith(prefix)) return true;
        return false;
    }

    /** Class names stand in the constant pool as plain text. */
    private static boolean namesOne(Path file) throws IOException {
        String bytes = new String(Files.readAllBytes(file), StandardCharsets.ISO_8859_1);
        for (String prefix : LEFT_OUT) if (bytes.contains(prefix)) return true;
        return false;
    }
}
