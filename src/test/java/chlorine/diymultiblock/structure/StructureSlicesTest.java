package chlorine.diymultiblock.structure;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.structure.core.IStructureLayer;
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
        assertEquals(-1, StructureSlices.repeatIndex(plain));
        assertNull(StructureSlices.repeatOf(plain));
    }

    @Test
    @DisplayName("繰り返し層の位置と範囲を返す")
    public void test位置() {
        assertEquals(1, StructureSlices.repeatIndex(TOWER));
        LayerRepeat r = StructureSlices.repeatOf(TOWER);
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
        assertArrayEquals(new int[] { 3, 2, 1 }, StructureSlices.countsToTry(new LayerRepeat(1, 3)));
        assertArrayEquals(new int[] { 4 }, StructureSlices.countsToTry(new LayerRepeat(4, 4)));
    }

    @Test
    @DisplayName("最初に合った回数で止まり，それより小さい回数は試さない")
    public void test最初に合った回数() {
        List<Integer> tried = new java.util.ArrayList<>();
        int formed = StructureSlices.firstMatch(new LayerRepeat(1, 5), n -> {
            tried.add(n);
            return n <= 3;
        });

        assertEquals(3, formed);
        assertEquals(Arrays.asList(5, 4, 3), tried);
    }

    @Test
    @DisplayName("どの回数も合わなければ -1")
    public void testどれも合わない() {
        assertEquals(-1, StructureSlices.firstMatch(new LayerRepeat(2, 4), n -> false));
    }

    @Test
    @DisplayName("0 回で合えば 0 を返し，合わないときの -1 と区別できる")
    public void test0回で合う() {
        assertEquals(0, StructureSlices.firstMatch(new LayerRepeat(0, 2), n -> n == 0));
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

    @Test
    @DisplayName("繰り返し層が 2 つあると断る")
    public void test2つ() {
        List<IStructureLayer> two = Arrays.asList(
            layer("a", new LayerRepeat(1, 2), "PP"),
            layer("q", null, "QP"),
            layer("b", new LayerRepeat(1, 2), "PP"));
        List<StructureSlices.Problem> problems = StructureSlices.problems(two);
        assertEquals(1, problems.size());
        assertEquals("layers[2].repeat", problems.get(0).key);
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
        assertEquals(1, problemsFor(new LayerRepeat(1, LayerRepeat.MAX_LIMIT + 1)).size(), "max > 上限");
        assertTrue(problemsFor(new LayerRepeat(1, LayerRepeat.MAX_LIMIT)).isEmpty(), "上限ちょうど");
    }

    @Test
    @DisplayName("断った構造からは繰り返し層を取り出さない")
    public void test断った構造() {
        List<IStructureLayer> bad = Arrays.asList(layer("a", new LayerRepeat(1, 2), "PQ"), layer("b", null, "PP"));
        assertNull(StructureSlices.repeatOf(bad));
        assertSame(-1, StructureSlices.repeatIndex(bad));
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

    private static List<StructureSlices.Problem> problemsFor(LayerRepeat r) {
        return StructureSlices.problems(Arrays.asList(layer("q", null, "QP"), layer("b", r, "PP")));
    }
}
