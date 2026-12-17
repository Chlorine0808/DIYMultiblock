package chlorine.diymultiblock.structure;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.structure.core.IStructureLayer;
import chlorine.diymultiblock.api.structure.core.LayerGroup;
import chlorine.diymultiblock.api.structure.core.LayerRepeat;
import chlorine.diymultiblock.api.structure.core.StructureLayer;

/**
 * 繰り返し層（`layers[].repeat`）を回数ごとの形に展開する規則の検証。
 *
 * 形成の判定は回数ごとに登録した shape を大きい回数から試す（設計書 §2）。
 * その shape の作り方・試す順・piece 名・ロード時に断る形を、World なしでここに縛る。
 */
@DisplayName("繰り返し層の展開")
public class StructureSlicesTest {

    private static StructureLayer layer(String name, LayerRepeat repeat, String... rows) {
        return new StructureLayer(name, Arrays.asList(rows), repeat);
    }

    private static final List<IStructureLayer> TOWER = Arrays.asList(
        layer("base", null, "PQ", "PP"),
        layer("body", new LayerRepeat(1, 3), "PP", "P_"),
        layer("cap", null, "CC", "CC"));

    @Test
    @DisplayName("繰り返し層の無い構造には繰り返し層が無い")
    public void test無し() {
        List<IStructureLayer> plain = Arrays.asList(layer("a", null, "PQ"), layer("b", null, "PP"));
        assertTrue(
            StructureSlices.slices(plain)
                .isEmpty());
    }

    @Test
    @DisplayName("繰り返し層の位置と範囲を返す")
    public void test位置() {
        assertEquals(
            1,
            StructureSlices.slices(TOWER)
                .get(0).from);
        LayerRepeat r = StructureSlices.slices(TOWER)
            .get(0).repeat;
        assertEquals(1, r.getMin());
        assertEquals(3, r.getMax());
    }

    @Test
    @DisplayName("回数 n の形は繰り返し層を n 回続けて並べる")
    public void test展開() {
        String[][] shape = StructureSlices.expand(TOWER, 3);

        assertEquals(5, shape.length);
        assertArrayEquals(new String[] { "PQ", "PP" }, shape[0]);
        for (int i = 1; i <= 3; i++) assertArrayEquals(new String[] { "PP", "P_" }, shape[i], "層 " + i);
        assertArrayEquals(new String[] { "CC", "CC" }, shape[4]);
    }

    @Test
    @DisplayName("繰り返し層の無い構造の展開は今の形そのもの")
    public void test展開しない() {
        List<IStructureLayer> plain = Arrays.asList(layer("a", null, "PQ"), layer("b", null, "PP"));
        String[][] shape = StructureSlices.expand(plain, 7);

        assertEquals(2, shape.length);
        assertArrayEquals(new String[] { "PQ" }, shape[0]);
        assertArrayEquals(new String[] { "PP" }, shape[1]);
    }

    @Test
    @DisplayName("大きい回数から試す")
    public void test試す順() {
        assertArrayEquals(
            new int[] { 3, 2, 1 },
            firsts(StructureSlices.combinationsToTry(single(new LayerRepeat(1, 3)))));
        assertArrayEquals(new int[] { 4 }, firsts(StructureSlices.combinationsToTry(single(new LayerRepeat(4, 4)))));
    }

    @Test
    @DisplayName("最初に合った回数で止まり，それより小さい回数は試さない")
    public void test最初に合った回数() {
        List<Integer> tried = new java.util.ArrayList<>();
        int[] formed = StructureSlices.firstMatch(single(new LayerRepeat(1, 5)), c -> {
            tried.add(c[0]);
            return c[0] <= 3;
        });

        assertArrayEquals(new int[] { 3 }, formed);
        assertEquals(Arrays.asList(5, 4, 3), tried);
    }

    @Test
    @DisplayName("どの回数も合わなければ -1")
    public void testどれも合わない() {
        assertNull(StructureSlices.firstMatch(single(new LayerRepeat(2, 4)), c -> false));
    }

    @Test
    @DisplayName("0 回で合えば 0 を返し，合わないときの -1 と区別できる")
    public void test0回で合う() {
        assertArrayEquals(new int[] { 0 }, StructureSlices.firstMatch(single(new LayerRepeat(0, 2)), c -> c[0] == 0));
    }

    @Test
    @DisplayName("0 回の形は繰り返し層を抜き，コントローラは残る")
    public void test0回の展開() {
        String[][] shape = StructureSlices.expand(TOWER, 0);

        assertEquals(2, shape.length);
        assertArrayEquals(new String[] { "PQ", "PP" }, shape[0]);
        assertArrayEquals(new String[] { "CC", "CC" }, shape[1]);
        StructureShape.findControllerOffset(StructureShape.process(shape, null));
    }

    @Test
    @DisplayName("説明の 1 行は層の名前と回数の範囲")
    public void test説明() {
        assertEquals("Repeats: body x1-3", StructureSlices.describe(TOWER));
    }

    @Test
    @DisplayName("名前の無い層は番号で書き，繰り返しが無ければ説明は無い")
    public void test説明名前なし() {
        List<IStructureLayer> unnamed = Arrays
            .asList(layer(null, null, "QP"), layer(null, new LayerRepeat(2, 6), "PP"));
        assertEquals("Repeats: layer 1 x2-6", StructureSlices.describe(unnamed));
        assertNull(StructureSlices.describe(Arrays.asList(layer("a", null, "QP"))));
    }

    @Test
    @DisplayName("回数ごとの piece 名は構造名と回数から作る")
    public void testPiece名() {
        assertEquals("tower#3", StructureSlices.pieceName("tower", 3));
    }

    @Test
    @DisplayName("繰り返し層の前にコントローラがあれば，回数で位置は変わらない")
    public void test前のコントローラ() {
        int[] two = StructureShape.findControllerOffset(StructureShape.process(StructureSlices.expand(TOWER, 2), null));
        int[] three = StructureShape
            .findControllerOffset(StructureShape.process(StructureSlices.expand(TOWER, 3), null));
        assertArrayEquals(two, three);
    }

    @Test
    @DisplayName("繰り返し層の後ろにコントローラがあれば，回数の分だけ層の位置がずれる")
    public void test後ろのコントローラ() {
        List<IStructureLayer> hanging = Arrays
            .asList(layer("top", null, "PP"), layer("body", new LayerRepeat(1, 4), "PP"), layer("base", null, "QP"));
        int[] two = StructureShape
            .findControllerOffset(StructureShape.process(StructureSlices.expand(hanging, 2), null));
        int[] four = StructureShape
            .findControllerOffset(StructureShape.process(StructureSlices.expand(hanging, 4), null));
        assertEquals(two[1] + 2, four[1]);
    }

    @Test
    @DisplayName("正しい構造には問題が無い")
    public void test問題なし() {
        assertTrue(
            StructureSlices.problems(TOWER)
                .isEmpty());
    }

    private static final LayerGroup COIL = new LayerGroup("coil", new LayerRepeat(0, 2));

    // base, body x1-3, coil (2 layers) x0-2, cap
    private static final List<IStructureLayer> TWO = Arrays.asList(
        layer("base", null, "PQ"),
        layer("body", new LayerRepeat(1, 3), "PP"),
        new StructureLayer(null, Arrays.asList("CC"), null, COIL),
        new StructureLayer(null, Arrays.asList("C_"), null, COIL),
        layer("cap", null, "GG"));

    @Test
    @DisplayName("繰り返しの層とセットを並びの順にスライスとして取り出す")
    public void testスライス() {
        List<StructureSlices.Slice> slices = StructureSlices.slices(TWO);

        assertEquals(2, slices.size());
        assertEquals("body", slices.get(0).name);
        assertEquals(1, slices.get(0).from);
        assertEquals(2, slices.get(0).to);
        assertEquals("coil", slices.get(1).name);
        assertEquals(2, slices.get(1).from);
        assertEquals(4, slices.get(1).to);
        assertTrue(
            StructureSlices.problems(TWO)
                .isEmpty());
    }

    @Test
    @DisplayName("セットは中の層をまとめて回数だけ並べる")
    public void testセットの展開() {
        String[][] shape = StructureSlices.expand(TWO, 1, 2);

        assertEquals(7, shape.length);
        assertArrayEquals(new String[] { "PP" }, shape[1]);
        assertArrayEquals(new String[] { "CC" }, shape[2]);
        assertArrayEquals(new String[] { "C_" }, shape[3]);
        assertArrayEquals(new String[] { "CC" }, shape[4]);
        assertArrayEquals(new String[] { "C_" }, shape[5]);
        assertArrayEquals(new String[] { "GG" }, shape[6]);
    }

    @Test
    @DisplayName("回数を省いたスライスは min で立つ")
    public void test回数の省略() {
        assertEquals(3, StructureSlices.expand(TWO, 1).length);
    }

    @Test
    @DisplayName("前のスライスから貪欲に，それぞれ max から試す")
    public void test組の試す順() {
        List<String> tried = new java.util.ArrayList<>();
        int[] formed = StructureSlices.firstMatch(StructureSlices.slices(TWO), c -> {
            tried.add(c[0] + "," + c[1]);
            return c[0] <= 2 && c[1] <= 1;
        });

        assertArrayEquals(new int[] { 2, 1 }, formed);
        assertEquals(Arrays.asList("3,2", "3,1", "3,0", "2,2", "2,1"), tried);
        assertEquals(9, StructureSlices.combinations(StructureSlices.slices(TWO)));
    }

    @Test
    @DisplayName("組の piece 名は回数を # でつなぐ")
    public void test組のPiece名() {
        assertEquals("tower#2#0", StructureSlices.pieceName("tower", 2, 0));
    }

    @Test
    @DisplayName("説明の 1 行はスライスを並べる")
    public void test複数の説明() {
        assertEquals("Repeats: body x1-3, coil x0-2", StructureSlices.describe(TWO));
    }

    @Test
    @DisplayName("同じ名前のスライスが 2 つあると断る")
    public void test名前の重複() {
        List<IStructureLayer> dup = Arrays.asList(
            layer("a", new LayerRepeat(1, 2), "PP"),
            layer("q", null, "QP"),
            layer("a", new LayerRepeat(1, 2), "PP"));
        List<StructureSlices.Problem> problems = StructureSlices.problems(dup);
        assertEquals(1, problems.size());
        assertEquals("layers[2].repeat", problems.get(0).key);
    }

    @Test
    @DisplayName("repeat の無いセット・入れ子のセット・中で repeat を持つ層・Q を含むセットを断る")
    public void testセットの問題() {
        LayerGroup noRepeat = new LayerGroup("s", null);
        assertEquals(1, setProblems(new StructureLayer(null, Arrays.asList("PP"), null, noRepeat)).size());

        LayerGroup nested = new LayerGroup("s", new LayerRepeat(1, 2));
        nested.markNested();
        assertEquals(1, setProblems(new StructureLayer(null, Arrays.asList("PP"), null, nested)).size());

        LayerGroup inner = new LayerGroup("s", new LayerRepeat(1, 2));
        List<StructureSlices.Problem> own = setProblems(
            new StructureLayer(null, Arrays.asList("PP"), new LayerRepeat(1, 2), inner));
        assertEquals(1, own.size());
        assertEquals("layers[1].repeat", own.get(0).key);

        LayerGroup withQ = new LayerGroup("s", new LayerRepeat(1, 2));
        List<IStructureLayer> q = Arrays
            .asList(layer("base", null, "PP"), new StructureLayer(null, Arrays.asList("QP"), null, withQ));
        assertEquals(
            1,
            StructureSlices.problems(q)
                .size());
    }

    @Test
    @DisplayName("隣り合う繰り返しが同じ形に読めると警告する")
    public void test読み方が複数() {
        List<IStructureLayer> same = Arrays.asList(
            layer("base", null, "PQ"),
            layer("a", new LayerRepeat(1, 2), "PP"),
            layer("b", new LayerRepeat(1, 2), "PP"));
        assertEquals(
            1,
            StructureSlices.notes(same)
                .size());
        assertTrue(
            StructureSlices.notes(TWO)
                .isEmpty());
    }

    /** A single repeat is checked count by count just the same, so it warns past the same limit. */
    @Test
    @DisplayName("繰り返しが 1 つでも，1,024 通りを超えたら警告する")
    public void test一つの繰り返しの通り数() {
        assertTrue(
            StructureSlices.notes(repeats(new LayerRepeat(1, 1024)))
                .isEmpty());
        List<StructureSlices.Problem> notes = StructureSlices.notes(repeats(new LayerRepeat(1, 1025)));
        assertEquals(1, notes.size());
        assertTrue(notes.get(0).message.startsWith("The repeats make 1025 combinations"), notes.get(0).message);
    }

    /** Past the range of int or long the count stays large; wrapped round it would read as few. */
    @Test
    @DisplayName("通り数が桁あふれしても警告する")
    public void test通り数の桁あふれ() {
        LayerRepeat all = new LayerRepeat(0, Integer.MAX_VALUE);
        assertEquals(1L << 31, StructureSlices.combinations(StructureSlices.slices(repeats(all))));
        assertEquals(Long.MAX_VALUE, StructureSlices.combinations(StructureSlices.slices(repeats(all, all, all))));
        assertEquals(
            1,
            StructureSlices.notes(repeats(all, all, all))
                .size());
    }

    private static List<IStructureLayer> repeats(LayerRepeat... repeats) {
        List<IStructureLayer> layers = new java.util.ArrayList<>();
        layers.add(layer("base", null, "PQ"));
        for (LayerRepeat repeat : repeats) layers.add(layer(null, repeat, "PP"));
        return layers;
    }

    private static List<StructureSlices.Problem> setProblems(IStructureLayer member) {
        return StructureSlices.problems(Arrays.asList(layer("q", null, "QP"), member));
    }

    @Test
    @DisplayName("コントローラを含む層は繰り返せない")
    public void testコントローラ入り() {
        List<IStructureLayer> bad = Arrays.asList(layer("a", new LayerRepeat(1, 2), "PQ"), layer("b", null, "PP"));
        List<StructureSlices.Problem> problems = StructureSlices.problems(bad);
        assertEquals(1, problems.size());
        assertEquals("layers[0].repeat", problems.get(0).key);
    }

    @Test
    @DisplayName("範囲の外の min と max を断る")
    public void test範囲() {
        assertTrue(problemsFor(new LayerRepeat(0, 2)).isEmpty(), "min 0");
        assertEquals(1, problemsFor(new LayerRepeat(-1, 2)).size(), "min < 0");
        assertEquals(1, problemsFor(new LayerRepeat(3, 2)).size(), "max < min");
        assertEquals(1, problemsFor(new LayerRepeat(0, 0)).size(), "max 0");
        assertTrue(problemsFor(new LayerRepeat(1, 65)).isEmpty(), "max 65");
        assertTrue(problemsFor(new LayerRepeat(1, 1000)).isEmpty(), "max に上限は無い");
    }

    @Test
    @DisplayName("断った構造からは繰り返し層を取り出さない")
    public void test断った構造() {
        List<IStructureLayer> bad = Arrays.asList(layer("a", new LayerRepeat(1, 2), "PQ"), layer("b", null, "PP"));
        assertTrue(
            StructureSlices.slices(bad)
                .isEmpty());
    }

    @Test
    @DisplayName("tierStructures の副構造に repeat があれば，min 回で判定すると知らせる")
    public void test副構造のrepeat() {
        StructureSlices.Problem note = StructureSlices.sideRepeatNote("tower", TOWER, Collections.singleton("tower"));
        assertEquals("layers[1].repeat", note.key);
        assertTrue(note.message.contains("1"), note.message);
    }

    @Test
    @DisplayName("副構造でないか，repeat が無ければ知らせない")
    public void test副構造でない() {
        assertNull(StructureSlices.sideRepeatNote("tower", TOWER, Collections.emptySet()));
        List<IStructureLayer> plain = Arrays.asList(layer("a", null, "PQ"));
        assertNull(StructureSlices.sideRepeatNote("plain", plain, Collections.singleton("plain")));
    }

    private static List<StructureSlices.Slice> single(LayerRepeat r) {
        return StructureSlices.slices(Arrays.asList(layer("q", null, "QP"), layer("b", r, "PP")));
    }

    private static int[] firsts(List<int[]> combinations) {
        int[] out = new int[combinations.size()];
        for (int i = 0; i < out.length; i++) out[i] = combinations.get(i)[0];
        return out;
    }

    private static List<StructureSlices.Problem> problemsFor(LayerRepeat r) {
        return StructureSlices.problems(Arrays.asList(layer("q", null, "QP"), layer("b", r, "PP")));
    }
}
