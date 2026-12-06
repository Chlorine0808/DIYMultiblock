package chlorine.diymultiblock.api.structure.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.modular.PortColor;

/**
 * Reading {@code variables}, {@code periodic} and {@code redstoneOutputs} from a structure
 * definition. See the machine-variables spec §3.3, §3.6 and §4.3.
 */
@DisplayName("構造 JSON の機械ロジック")
public class MachineLogicTest {

    private final List<String> warnings = new ArrayList<>();

    private MachineLogic read(String json) {
        JsonObject obj = new JsonParser().parse(json)
            .getAsJsonObject();
        return MachineLogic.fromJson(obj, warnings::add);
    }

    @Test
    @DisplayName("何も書かなければ NONE")
    public void nothingWrittenIsNone() {
        assertSame(MachineLogic.NONE, read("{}"));
        assertTrue(warnings.isEmpty());
    }

    @Test
    @DisplayName("variables は名前と数値の初期値")
    public void readsVariables() {
        MachineLogic logic = read("{ \"variables\": { \"heat\": 0, \"stage\": 1.5 } }");
        assertEquals(
            0.0,
            logic.getVariables()
                .get("heat"));
        assertEquals(
            1.5,
            logic.getVariables()
                .get("stage"));
    }

    @Test
    @DisplayName("不正な名前と数値でない初期値は捨てて警告する")
    public void dropsBadDeclarations() {
        MachineLogic logic = read("{ \"variables\": { \"Heat\": 0, \"x\": \"tier\", \"ok\": 2 } }");
        assertEquals(
            1,
            logic.getVariables()
                .size());
        assertEquals(2, warnings.size());
    }

    @Test
    @DisplayName("periodic は interval（既定 20，最小 2）と代入の並び")
    public void readsPeriodic() {
        MachineLogic logic = read(
            "{ \"periodic\": [ { \"actions\": \"var('heat') -= 1\" },"
                + " { \"interval\": 1, \"actions\": [\"var('a') = 1\", \"var('b') = 2\"] } ] }");
        assertEquals(
            2,
            logic.getPeriodic()
                .size());
        assertEquals(
            20,
            logic.getPeriodic()
                .get(0)
                .getInterval());
        assertEquals(
            1,
            logic.getPeriodic()
                .get(0)
                .getActions()
                .size());
        assertEquals(
            2,
            logic.getPeriodic()
                .get(1)
                .getInterval());
        assertEquals(
            2,
            logic.getPeriodic()
                .get(1)
                .getActions()
                .size());
        assertEquals(1, warnings.size(), "interval 1 is raised to 2 with a warning");
    }

    @Test
    @DisplayName("var() への代入でない行は捨てて警告する")
    public void rejectsNonVariableActions() {
        MachineLogic logic = read(
            "{ \"periodic\": [ { \"actions\": [\"tier + 1\", \"nbt('x') = 1\", \"var('a') = 1\"] } ] }");
        assertEquals(
            1,
            logic.getPeriodic()
                .get(0)
                .getActions()
                .size());
        assertEquals(2, warnings.size());
    }

    @Test
    @DisplayName("redstoneOutputs は signal・index・color・strong")
    public void readsRedstoneOutputs() {
        MachineLogic logic = read(
            "{ \"redstoneOutputs\": [ { \"signal\": \"15\", \"index\": 1 },"
                + " { \"signal\": \"var('heat')\", \"color\": \"red\", \"strong\": true }, { \"signal\": 3 } ] }");
        List<RedstoneOutputRule> rules = logic.getRedstoneOutputs();
        assertEquals(3, rules.size());
        assertEquals(
            Integer.valueOf(1),
            rules.get(0)
                .getIndex());
        assertNull(
            rules.get(0)
                .getColor());
        assertFalse(
            rules.get(0)
                .isStrong());
        assertEquals(
            PortColor.RED,
            rules.get(1)
                .getColor());
        assertTrue(
            rules.get(1)
                .isStrong());
        assertEquals(
            3,
            rules.get(2)
                .getSignal()
                .evaluateDouble(null));
    }

    @Test
    @DisplayName("signal の無い行・知らない色は捨てて警告する")
    public void dropsBadRules() {
        MachineLogic logic = read(
            "{ \"redstoneOutputs\": [ { \"index\": 1 }, { \"signal\": 1, \"color\": \"teal\" } ] }");
        assertTrue(
            logic.getRedstoneOutputs()
                .isEmpty());
        assertEquals(2, warnings.size());
    }

    @Test
    @DisplayName("構造の読み込みと書き出しを通っても残る")
    public void survivesStructureReadAndSerialize() {
        JsonObject structure = new JsonParser()
            .parse(
                "{ \"name\": \"t\", \"layers\": [ [\"Q\"] ], \"variables\": { \"heat\": 4 },"
                    + " \"redstoneOutputs\": [ { \"signal\": \"var('heat')\" } ] }")
            .getAsJsonObject();
        IStructureEntry entry = chlorine.diymultiblock.api.structure.io.StructureJsonReader.readEntry(structure);
        assertEquals(
            4.0,
            entry.getMachineLogic()
                .getVariables()
                .get("heat"));

        JsonObject written = entry.serialize();
        assertEquals(structure.get("variables"), written.get("variables"));
        assertEquals(structure.get("redstoneOutputs"), written.get("redstoneOutputs"));
    }

    @Test
    @DisplayName("書き出すと元の 3 キーが戻る")
    public void writesBackWhatWasRead() {
        String source = "{ \"variables\": { \"heat\": 0 }, \"periodic\": [ { \"actions\": \"var('heat') -= 1\" } ],"
            + " \"redstoneOutputs\": [ { \"signal\": \"var('heat')\" } ] }";
        JsonObject out = new JsonObject();
        read(source).writeTo(out);
        assertEquals(new JsonParser().parse(source), out);
    }
}
