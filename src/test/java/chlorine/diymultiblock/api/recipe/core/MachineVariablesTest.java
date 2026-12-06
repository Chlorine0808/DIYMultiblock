package chlorine.diymultiblock.api.recipe.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Per-machine variables: declaration, lifetime and the once-only error report.
 * See docs/superpowers/specs/2026-11-11-machine-variables-design.md §3.3-§3.5.
 */
@DisplayName("機械ごとの変数")
public class MachineVariablesTest {

    private final List<String> errors = new ArrayList<>();
    private final MachineVariables vars = new MachineVariables(errors::add);

    private static Map<String, Double> declare(Object... pairs) {
        Map<String, Double> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put((String) pairs[i], ((Number) pairs[i + 1]).doubleValue());
        }
        return map;
    }

    @Test
    @DisplayName("宣言した変数は初期値で始まる")
    public void startsAtInitialValue() {
        vars.reconcile(declare("heat", 5, "stage", 1));
        assertEquals(5, vars.get("heat"));
        assertEquals(1, vars.get("stage"));
        assertTrue(errors.isEmpty());
    }

    @Test
    @DisplayName("reconcile は既存の値を保ち，増えた名前に初期値を入れ，消えた名前を捨てる")
    public void reconcileKeepsAddsAndDrops() {
        vars.reconcile(declare("heat", 0, "old", 3));
        vars.set("heat", 42);

        vars.reconcile(declare("heat", 0, "fresh", 7));

        assertEquals(42, vars.get("heat"));
        assertEquals(7, vars.get("fresh"));
        assertFalse(vars.isDeclared("old"));
    }

    @Test
    @DisplayName("clear で全部消える．組み直すと初期値に戻る")
    public void clearThenReconcileRestartsFromInitial() {
        vars.reconcile(declare("heat", 1));
        vars.set("heat", 99);
        vars.clear();
        assertFalse(vars.isDeclared("heat"));

        vars.reconcile(declare("heat", 1));
        assertEquals(1, vars.get("heat"));
    }

    @Test
    @DisplayName("未宣言の名前は読むと 0，代入は捨てる．報告は名前ごとに 1 回")
    public void undeclaredReadsZeroAndDropsWritesReportingOnce() {
        vars.reconcile(declare("heat", 0));

        assertEquals(0, vars.get("haet"));
        assertEquals(0, vars.get("haet"));
        vars.set("haet", 5);
        assertFalse(vars.isDeclared("haet"));
        assertEquals(1, errors.size());

        vars.get("other");
        assertEquals(2, errors.size());
    }

    @Test
    @DisplayName("NaN と無限大は代入せず元の値を保つ")
    public void nonFiniteWritesAreDropped() {
        vars.reconcile(declare("heat", 3));
        vars.set("heat", Double.NaN);
        vars.set("heat", Double.POSITIVE_INFINITY);
        assertEquals(3, vars.get("heat"));
        assertEquals(1, errors.size());
    }

    @Test
    @DisplayName("resetReports の後はもう一度報告する")
    public void resetReportsRearms() {
        vars.get("nope");
        vars.resetReports();
        vars.get("nope");
        assertEquals(2, errors.size());
    }

    @Test
    @DisplayName("NBT を往復しても値が残る")
    public void survivesNbtRoundTrip() {
        vars.reconcile(declare("heat", 0, "stage", 1));
        vars.set("heat", 12.5);

        NBTTagCompound nbt = new NBTTagCompound();
        vars.writeToNBT(nbt);

        MachineVariables loaded = new MachineVariables(errors::add);
        loaded.readFromNBT(nbt);
        assertEquals(12.5, loaded.get("heat"));
        assertEquals(1, loaded.get("stage"));
    }

    @Test
    @DisplayName("名前の綴りの規則")
    public void nameRule() {
        assertTrue(MachineVariables.isValidName("heat"));
        assertTrue(MachineVariables.isValidName("stage_2"));
        assertFalse(MachineVariables.isValidName("Heat"));
        assertFalse(MachineVariables.isValidName("2heat"));
        assertFalse(MachineVariables.isValidName("net:heat"));
        assertFalse(MachineVariables.isValidName("a.b"));
        assertFalse(MachineVariables.isValidName(""));
    }
}
