package chlorine.diymultiblock.api.recipe.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.recipe.context.IRecipeContext;
import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.structure.pattern.StructurePattern;
import chlorine.diymultiblock.structure.pattern.StructurePatternLoader;

/**
 * 出力パターンをどのアンカーに書くかの選び方の検証。
 *
 * ============================================
 * なぜこれが要るのか
 * ============================================
 *
 * 入力側は自分で安全になる — **全セルが一致したときだけ**アンカーとして数えるので、
 * 壁に食い込む位置は勝手に外れる。
 *
 * **出力側にはその自浄作用が無い。** 書き込むだけなので、記号に該当するブロックが複数あると
 * 「最初に見つかったもの」に書く。`SpatialCrafter` のように床の記号が 25 個ある機械では、
 * 隅のアンカーが選ばれた瞬間にパターンが壁を突き抜け、**レシピを走らせている機械自身を
 * 上書きして壊す**。例外も出ないし、壊れるまで誰も気づかない。
 *
 * 選ぶのは作者ではなく実装なので、**実装の側が「機械を壊さない位置」を選ぶ責任を持つ**。
 * 形成判定が記録した位置は `getSymbolCell` が非 null を返すので、それを避けるだけでよい。
 *
 * ============================================
 * なぜ入力側には同じガードを掛けないのか
 * ============================================
 *
 * 入力の `consume` が構造体のブロックを消すのは、**作者がそのブロックをパターンに描いたとき
 * だけ**。壁のガラスを食べたければガラスと書く必要があり、それは事故ではなく意図。
 * 出力側の危険は「アンカーの選択が作者の手を離れている」ことに由来する。
 */
@DisplayName("構造 IO 出力のアンカー選択")
public class StructureOutputAnchorTest {

    @TempDir
    File dir;

    /** アンカーの 1 つ隣（A 方向に -1）へ 1 ブロック書くだけのパターン。 */
    private static final String PATTERN = "{ 'name': 'pair', 'anchor': 'X',"
        + " 'mappings': { 'O': 'minecraft:obsidian' }, 'layers': [ ['OX'] ] }";

    /** A long candidate reaching three cells back, and alternatives drawing it or {@code pair}. */
    private static final String LONG_AND_MIX = "[{ 'name': 'long', 'anchor': 'X',"
        + " 'mappings': { 'O': 'minecraft:obsidian' }, 'layers': [ ['OOOX'] ] },"
        + " { 'name': 'mix', 'alternatives': { 'pair': 1, 'long': 1 } }]";

    @BeforeEach
    public void setUp() {
        try {
            Files.write(
                new File(dir, "pair.json").toPath(),
                PATTERN.replace('\'', '"')
                    .getBytes(StandardCharsets.UTF_8));
            Files.write(
                new File(dir, "mix.json").toPath(),
                LONG_AND_MIX.replace('\'', '"')
                    .getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        StructurePatternLoader.getInstance()
            .loadFrom(dir);
    }

    private static StructureOutput output(int amount) {
        return new StructureOutput('D', "pair", amount, false);
    }

    @Test
    @DisplayName("機械のブロックに重なるアンカーは選ばない")
    public void test機械を壊すアンカーは飛ばす() {
        StubContext context = new StubContext();
        // 先に来るほうが「壊れる」アンカー。順番で通ってしまわないことを見る
        context.anchor(1, 0, 0);
        context.anchor(5, 0, 0);
        context.machineBlockAt(0, 0, 0); // アンカー(1,0,0) の書き込み先

        assertTrue(output(1).checkCapacity(context, 1, null), "安全なアンカーが 1 つあるのに書けないと判定している");
        assertFalse(output(2).checkCapacity(context, 2, null), "壊れるアンカーまで数えている。最初に見つかった位置へ書くと、レシピを走らせている機械自身が消える");
    }

    @Test
    @DisplayName("解決できるアンカーが無ければ書けない")
    public void testアンカーが無ければ断る() {
        assertFalse(output(1).checkCapacity(new StubContext(), 1, null), "記号が 1 つも無いのに開始を許すと、入力だけ消えて何も置かれない");
    }

    private static StructureOutput randomOutput(int amount) {
        StructureOutput output = output(amount);
        output.setPick(StructureOutput.Pick.RANDOM);
        return output;
    }

    private static ConditionContext seeded(long seed) {
        return new ConditionContext(null, 0, 0, 0, null, seed);
    }

    private static StubContext threeAnchors() {
        StubContext context = new StubContext();
        context.anchor(1, 0, 0);
        context.anchor(5, 0, 0);
        context.anchor(9, 0, 0);
        return context;
    }

    @Test
    @DisplayName("pick: random spreads amount 1 over the usable anchors, and repeats per seed")
    public void testRandomPickSpreads() {
        StubContext context = threeAnchors();
        Set<Integer> chosen = new HashSet<>();
        for (long seed = 0; seed < 64; seed++) {
            StructureOutput out = randomOutput(1);
            assertTrue(out.checkCapacity(context, 1, seeded(seed)));
            int first = out.chosenAnchors(context, 1, seeded(seed))
                .get(0)[0];
            int again = out.chosenAnchors(context, 1, seeded(seed))
                .get(0)[0];
            assertEquals(first, again, "the capacity check and the write would disagree on seed " + seed);
            chosen.add(first);
        }
        assertEquals(new HashSet<>(Arrays.asList(1, 5, 9)), chosen);
    }

    @Test
    @DisplayName("pick: first keeps taking the first usable anchor")
    public void testFirstPickUnchanged() {
        StubContext context = threeAnchors();
        for (long seed = 0; seed < 16; seed++) {
            assertEquals(
                1,
                output(1).chosenAnchors(context, 1, seeded(seed))
                    .get(0)[0]);
        }
    }

    @Test
    @DisplayName("pick: random never skips an anchor that would break the machine")
    public void testRandomPickSkipsUnsafe() {
        StubContext context = threeAnchors();
        context.machineBlockAt(4, 0, 0); // the cell anchor (5,0,0) writes
        for (long seed = 0; seed < 64; seed++) {
            int x = randomOutput(1).chosenAnchors(context, 1, seeded(seed))
                .get(0)[0];
            assertTrue(x != 5, "seed " + seed + " chose the anchor that writes into the machine");
        }
    }

    @Test
    @DisplayName("pick: random with more anchors asked than usable refuses to start")
    public void testRandomPickShort() {
        StubContext context = threeAnchors();
        assertTrue(randomOutput(3).checkCapacity(context, 1, seeded(5)));
        assertFalse(randomOutput(4).checkCapacity(context, 1, seeded(5)));
        assertFalse(randomOutput(1).checkCapacity(new StubContext(), 1, seeded(5)));
    }

    @Test
    @DisplayName("pick survives JSON and NBT, and the default is not written")
    public void testPickRoundTrip() {
        JsonObject json = new JsonParser()
            .parse("{\"type\":\"structure\",\"pattern\":\"pair\",\"symbol\":\"D\",\"pick\":\"random\"}")
            .getAsJsonObject();
        StructureOutput read = (StructureOutput) StructureOutput.fromJson(json);
        assertEquals(StructureOutput.Pick.RANDOM, read.getPick());

        JsonObject written = new JsonObject();
        read.write(written);
        assertEquals(
            "random",
            written.get("pick")
                .getAsString());

        NBTTagCompound nbt = new NBTTagCompound();
        read.writeToNBT(nbt);
        StructureOutput back = new StructureOutput();
        back.readFromNBT(nbt);
        assertEquals(StructureOutput.Pick.RANDOM, back.getPick());
        assertEquals(StructureOutput.Pick.RANDOM, ((StructureOutput) read.copy(2)).getPick());

        JsonObject plain = new JsonObject();
        output(1).write(plain);
        assertFalse(plain.has("pick"));
    }

    @Test
    @DisplayName("alternatives: an anchor is usable only when the candidate it draws stays clear of the machine")
    public void testAlternativeFootprint() {
        StubContext context = new StubContext();
        context.anchor(10, 0, 0);
        context.machineBlockAt(7, 0, 0); // only 'long' reaches this far back
        StructureOutput out = new StructureOutput('D', "mix", 1, false);
        StructurePattern mix = StructurePatternLoader.getInstance()
            .get("mix");

        Set<String> seen = new HashSet<>();
        for (long seed = 0; seed < 64; seed++) {
            String drawn = mix.choose(seeded(seed), 10, 0, 0)
                .getName();
            seen.add(drawn);
            assertEquals(
                "pair".equals(drawn),
                out.checkCapacity(context, 1, seeded(seed)),
                "seed " + seed + " drew " + drawn);
        }
        assertEquals(new HashSet<>(Arrays.asList("pair", "long")), seen);
    }

    /**
     * ワールドを持たない最小の文脈。
     *
     * `index` を指定しなければ `getWorld()` は触られないので、`MockWorld` すら要らない
     * （TE を作れないという恒久制約に触れずに、アンカー選択だけを値で確かめられる）。
     *
     * セルと世界座標は 1:1 にしてある。`getSymbolCell` が非 null を返す位置 = 機械の一部。
     */
    private static final class StubContext implements IRecipeContext {

        private final List<ChunkCoordinates> anchors = new ArrayList<>();
        private final Map<String, int[]> tracked = new HashMap<>();

        void anchor(int x, int y, int z) {
            anchors.add(new ChunkCoordinates(x, y, z));
            machineBlockAt(x, y, z); // アンカー自身も構造体の一部
        }

        void machineBlockAt(int x, int y, int z) {
            tracked.put(x + "," + y + "," + z, new int[] { x, y, z });
        }

        @Override
        public List<ChunkCoordinates> getSymbolPositions(char symbol) {
            return symbol == 'D' ? anchors : null;
        }

        @Override
        public int[] getSymbolCell(int x, int y, int z) {
            int[] cell = tracked.get(x + "," + y + "," + z);
            return cell == null ? null : Arrays.copyOf(cell, 3);
        }

        @Override
        public int[] getCellPosition(int a, int b, int c) {
            return new int[] { a, b, c };
        }

        @Override
        public World getWorld() {
            return null;
        }

        @Override
        public ChunkCoordinates getControllerPos() {
            return new ChunkCoordinates(0, 0, 0);
        }

        @Override
        public IStructureEntry getCurrentStructure() {
            return null;
        }

        @Override
        public ForgeDirection getFacing() {
            return ForgeDirection.NORTH;
        }

        @Override
        public ConditionContext getConditionContext() {
            return null;
        }
    }
}
