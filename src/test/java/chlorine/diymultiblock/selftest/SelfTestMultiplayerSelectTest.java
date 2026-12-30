package chlorine.diymultiblock.selftest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.selftest.scenario.Scenario;
import chlorine.diymultiblock.selftest.scenario.ScenarioParser;

// A survival build that runs short makes StructureLib send its error particle to the builder. The
// selftest builder is a fake player with no connection, so the send throws inside FML's channel, and
// on a multiplayer run FML then drops the real client that is logged in. Such scenarios are marked
// singleplayerOnly and left out of the multiplayer run, which says so in its notes.
@DisplayName("マルチの通しでは singleplayerOnly のシナリオを外す")
class SelfTestMultiplayerSelectTest {

    private static List<Scenario> parse(String json) {
        return new ScenarioParser(Set.of("formed")).parseFile("t.json", new StringReader(json));
    }

    private static String scen(String id, String extra) {
        return "{\"id\":\"" + id + "\",\"source\":\"src\",\"expect\":[{\"kind\":\"formed\"}]" + extra + "}";
    }

    private static final String TWO = "[" + scen("keep", "") + "," + scen("short", ",\"singleplayerOnly\":true") + "]";

    private static List<String> ids(List<Scenario> list) {
        return list.stream()
            .map(s -> s.id)
            .collect(Collectors.toList());
    }

    @Test
    @DisplayName("マルチでは外して，外したことを注記に書く")
    void dropsThemOnAMultiplayerRun() {
        List<String> notes = new ArrayList<>();
        List<Scenario> out = SelfTest.forMultiplayer(parse(TWO), true, notes);
        assertEquals(List.of("keep"), ids(out));
        assertEquals(1, notes.size());
        assertTrue(
            notes.get(0)
                .contains("short"));
    }

    @Test
    @DisplayName("シングルでは全部残し，何も書かない")
    void keepsThemOnASingleplayerRun() {
        List<String> notes = new ArrayList<>();
        List<Scenario> out = SelfTest.forMultiplayer(parse(TWO), false, notes);
        assertEquals(List.of("keep", "short"), ids(out));
        assertTrue(notes.isEmpty());
    }
}
