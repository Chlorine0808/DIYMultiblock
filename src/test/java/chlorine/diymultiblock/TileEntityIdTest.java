package chlorine.diymultiblock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TileEntity の ID が modid を持ち、重ならないことの検証。
 *
 * TE の ID には modid が付かず、全 mod で 1 つの名前空間を共有する。以前はクラス名から
 * TEItemInputPortTileEntity のような ID を作っていて、分離前の OmoshiroiKamo の machinery と
 * 同じ ID になりえた。両方を入れると登録が衝突するので、ID は diymultiblock:item_input の形にする。
 * 登録は各ブロックに散っているので、ソースの登録呼び出しがすべて同じ組み立て方を通ることを見る。
 */
@DisplayName("TileEntity の ID")
public class TileEntityIdTest {

    private static final Path SOURCE_ROOT = Paths.get("src/main/java");
    private static final Pattern REGISTER = Pattern.compile("registerTileEntity\\w*\\(([^;]*)\\);", Pattern.DOTALL);

    @Test
    @DisplayName("ID は modid と登録名を : でつなぐ")
    public void testIDの形() {
        assertEquals("diymultiblock:item_input", Reference.tileEntityId("item_input"));
    }

    @Test
    @DisplayName("TE の登録はすべて Reference.tileEntityId を通る")
    public void test登録はすべて組み立て方を通る() throws IOException {
        List<String> offenders = new ArrayList<>();
        for (Path file : javaFiles()) {
            Matcher m = REGISTER.matcher(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
            while (m.find()) {
                String args = m.group(1);
                if (args.trim()
                    .isEmpty()) continue; // the overridable registerTileEntity() hook itself
                if (!args.contains("tileEntityId(")) offenders.add(SOURCE_ROOT.relativize(file) + ": " + args.trim());
            }
        }
        assertTrue(offenders.isEmpty(), () -> "modid の無い TE の ID: " + offenders);
    }

    @Test
    @DisplayName("旧名の別名を登録しない")
    public void test別名を登録しない() throws IOException {
        List<String> offenders = javaFiles().stream()
            .filter(f -> read(f).contains("registerTileEntityWithAlternatives"))
            .map(
                f -> SOURCE_ROOT.relativize(f)
                    .toString())
            .collect(Collectors.toList());
        assertTrue(offenders.isEmpty(), () -> "旧 ID の別名が残っている: " + offenders);
    }

    @Test
    @DisplayName("TE を持つブロックの登録名は重ならない")
    public void test登録名が重ならない() {
        Set<String> seen = new HashSet<>();
        for (RegistryNames block : RegistryNames.values()) {
            assertTrue(seen.add(Reference.tileEntityId(block.name)), "重なった TE の ID: " + block.name);
        }
    }

    private static List<Path> javaFiles() throws IOException {
        try (Stream<Path> paths = Files.walk(SOURCE_ROOT)) {
            return paths.filter(
                p -> p.toString()
                    .endsWith(".java"))
                .collect(Collectors.toList());
        }
    }

    private static String read(Path file) {
        try {
            return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
