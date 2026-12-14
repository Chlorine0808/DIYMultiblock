package chlorine.diymultiblock.selftest.judge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/**
 * The multiplayer check runs a server and a client in two JVMs; each writes down what it saw and the server judges
 * both. These tests pin the judging: which differences between the two sides fail which check.
 */
class MultiplayerJudgeTest {

    private static final String WIRE = "{\"k\":\"diymultiblock.condition.block\",\"a\":[{\"i\":\"minecraft:stone\"}]}";

    private static Map<String, String> server() {
        Map<String, String> m = new HashMap<>();
        m.put(MultiplayerJudge.JOINED, "true");
        m.put(MultiplayerJudge.LEFT, "true");
        m.put(MultiplayerJudge.RUN_PROGRESS, "150");
        m.put(MultiplayerJudge.RUN_MAX_PROGRESS, "200");
        m.put(MultiplayerJudge.ENERGY_STORED, "12345");
        m.put(MultiplayerJudge.ENERGY_MAX, "100000");
        m.put(MultiplayerJudge.FLUID_NAME, "water");
        m.put(MultiplayerJudge.FLUID_AMOUNT, "1234");
        m.put(MultiplayerJudge.COND_WIRE, WIRE);
        m.put(MultiplayerJudge.COND_TEXT, "Requires block: Stone");
        m.put(MultiplayerJudge.LOAD_ERRORS, "3");
        m.put(MultiplayerJudge.REFUSE_LOGGED_IN, "true");
        return m;
    }

    private static Map<String, String> client() {
        Map<String, String> m = new HashMap<>();
        m.put(MultiplayerJudge.JOINED, "true");
        m.put(MultiplayerJudge.LANGUAGE, "ja_JP");
        m.put(MultiplayerJudge.CODEC_EXCEPTIONS, "0");
        m.put(MultiplayerJudge.PACKET_ERRORS, "0");
        m.put(MultiplayerJudge.RUN_PROGRESS, "40");
        m.put(MultiplayerJudge.RUN_MAX_PROGRESS, "200");
        m.put(MultiplayerJudge.ENERGY_STORED, "12345");
        m.put(MultiplayerJudge.ENERGY_MAX, "100000");
        m.put(MultiplayerJudge.FLUID_NAME, "water");
        m.put(MultiplayerJudge.FLUID_AMOUNT, "1234");
        m.put(MultiplayerJudge.COND_WIRE, WIRE);
        m.put(MultiplayerJudge.COND_TEXT, "必要なブロック: 石");
        m.put(MultiplayerJudge.NOTICE_KEY, "chat.diymultiblock.load_errors");
        m.put(MultiplayerJudge.NOTICE_TEXT, "DIY Multiblock!: 3 件のエラー [一覧]");
        m.put(
            MultiplayerJudge.REFUSE_REASON,
            "[DIY Multiblock!] config/diymultiblock の内容がサーバーと一致しません。\n\nサーバーにだけある: " + MultiplayerJudge.REFUSE_PATH);
        return m;
    }

    private static List<ScenarioResult> judge(Map<String, String> client, Map<String, String> server,
        String... serverLines) {
        return MultiplayerJudge.judge(client, server, Arrays.asList(serverLines), Collections.<String>emptyList());
    }

    private static List<ScenarioResult> judgeStage(Map<String, String> client, Map<String, String> server,
        String... stageLines) {
        return MultiplayerJudge.judge(client, server, Arrays.asList(stageLines), Arrays.asList(stageLines));
    }

    private static ScenarioResult byId(List<ScenarioResult> results, String id) {
        for (ScenarioResult r : results) if (r.id.equals(id)) return r;
        throw new AssertionError("no result " + id);
    }

    private static List<String> failedKinds(ScenarioResult r) {
        List<String> out = new ArrayList<>();
        for (CheckResult c : r.checks) if (!c.passed) out.add(c.kind);
        return out;
    }

    @Test
    void bothSidesAgreeingPassesEveryCheck() {
        List<ScenarioResult> results = judge(client(), server());
        assertEquals(4, results.size());
        for (ScenarioResult r : results) {
            assertEquals(Verdict.PASS, r.verdict, r.id + " " + failedKinds(r));
            assertEquals(MultiplayerJudge.SECTION, r.section);
        }
    }

    @Test
    void aCodecExceptionOnTheServerFailsTheLogin() {
        ScenarioResult login = byId(
            judge(client(), server(), "[ERROR] [FML] FMLIndexedMessageCodec exception caught | java.lang.NPE"),
            MultiplayerJudge.LOGIN);
        assertEquals(Collections.singletonList("serverCodecExceptions"), failedKinds(login));
    }

    @Test
    void aCodecExceptionOnTheClientFailsTheLogin() {
        Map<String, String> c = client();
        c.put(MultiplayerJudge.CODEC_EXCEPTIONS, "2");
        assertEquals(
            Collections.singletonList("clientCodecExceptions"),
            failedKinds(byId(judge(c, server()), MultiplayerJudge.LOGIN)));
    }

    @Test
    void aPacketErrorWhileTheClientWasInFailsTheLogin() {
        ScenarioResult login = byId(
            judgeStage(client(), server(), "[ERROR] [MUI] Failed to process packet | java.lang.IllegalStateException"),
            MultiplayerJudge.LOGIN);
        assertEquals(Collections.singletonList("serverPacketErrors"), failedKinds(login));
    }

    @Test
    void anIllegalStateExceptionFromTheScenariosBeforeTheClientIsNotCounted() {
        ScenarioResult login = byId(
            judge(client(), server(), "[WARN] [DIYMultiblock] selftest: java.lang.IllegalStateException: no ticket"),
            MultiplayerJudge.LOGIN);
        assertEquals(Verdict.PASS, login.verdict);
    }

    @Test
    void aPacketErrorOnTheClientFailsTheLoginWithItsFirstLine() {
        Map<String, String> c = client();
        c.put(MultiplayerJudge.PACKET_ERRORS, "1");
        c.put(MultiplayerJudge.PACKET_ERROR_FIRST, "[ERROR] Missing codec for PacketX");
        ScenarioResult login = byId(judge(c, server()), MultiplayerJudge.LOGIN);
        assertEquals(Collections.singletonList("clientPacketErrors"), failedKinds(login));
        for (CheckResult r : login.checks) if (!r.passed) assertTrue(r.actual.contains("Missing codec"), r.actual);
    }

    @Test
    void anUnplannedDisconnectFailsTheLogin() {
        Map<String, String> c = client();
        c.put(MultiplayerJudge.DISCONNECTED, "GuiDisconnected: Timed out");
        ScenarioResult login = byId(judge(c, server()), MultiplayerJudge.LOGIN);
        assertEquals(Collections.singletonList("disconnected"), failedKinds(login));
    }

    @Test
    void aValueTheClientDidNotGetFailsTheSync() {
        Map<String, String> c = client();
        c.put(MultiplayerJudge.ENERGY_STORED, "0");
        c.put(MultiplayerJudge.FLUID_AMOUNT, "0");
        assertEquals(
            Arrays.asList("energyStored", "fluidAmount"),
            failedKinds(byId(judge(c, server()), MultiplayerJudge.SYNC)));
    }

    @Test
    void progressIsAMovingValueSoItOnlyHasToBeStartedAndWithinTheServersMaximum() {
        Map<String, String> c = client();
        c.put(MultiplayerJudge.RUN_PROGRESS, "0");
        assertEquals(
            Collections.singletonList("progress"),
            failedKinds(byId(judge(c, server()), MultiplayerJudge.SYNC)));
        c.put(MultiplayerJudge.RUN_PROGRESS, "201");
        assertEquals(
            Collections.singletonList("progress"),
            failedKinds(byId(judge(c, server()), MultiplayerJudge.SYNC)));
        c.put(MultiplayerJudge.RUN_PROGRESS, "200");
        assertEquals(Verdict.PASS, byId(judge(c, server()), MultiplayerJudge.SYNC).verdict);
    }

    @Test
    void aGuiThatNeverOpenedFailsWithTheMissingValueShown() {
        Map<String, String> c = client();
        c.remove(MultiplayerJudge.FLUID_NAME);
        c.remove(MultiplayerJudge.FLUID_AMOUNT);
        ScenarioResult sync = byId(judge(c, server()), MultiplayerJudge.SYNC);
        assertEquals(Arrays.asList("fluidName", "fluidAmount"), failedKinds(sync));
        for (CheckResult r : sync.checks) if (!r.passed) assertEquals("(missing)", r.actual);
    }

    @Test
    void conditionTextTranslatedByTheServerFailsTheLanguageCheck() {
        Map<String, String> c = client();
        c.put(MultiplayerJudge.COND_TEXT, "Requires block: Stone");
        assertEquals(
            Arrays.asList("conditionTextDiffersFromServer", "conditionTextInClientLanguage"),
            failedKinds(byId(judge(c, server()), MultiplayerJudge.LANG)));
    }

    @Test
    void aNoticeInTheServersLanguageFailsTheLanguageCheck() {
        Map<String, String> c = client();
        c.put(MultiplayerJudge.NOTICE_TEXT, "DIY Multiblock!: 3 load errors [list]");
        assertEquals(
            Collections.singletonList("noticeInClientLanguage"),
            failedKinds(byId(judge(c, server()), MultiplayerJudge.LANG)));
    }

    @Test
    void aClientStillInTheServersLanguageCannotTellTheSidesApart() {
        Map<String, String> c = client();
        c.put(MultiplayerJudge.LANGUAGE, "en_US");
        assertTrue(failedKinds(byId(judge(c, server()), MultiplayerJudge.LANG)).contains("clientLanguage"));
    }

    @Test
    void noClientFactsFailsEverythingWithOneReason() {
        Map<String, String> s = server();
        s.put(MultiplayerJudge.JOINED, "false");
        s.put(MultiplayerJudge.TIMED_OUT, "true");
        List<ScenarioResult> results = judge(Collections.<String, String>emptyMap(), s);
        assertEquals(4, results.size());
        for (ScenarioResult r : results) {
            assertEquals(Verdict.FAIL, r.verdict);
            assertNotNull(r.error);
            assertTrue(r.error.contains("timed out"), r.error);
        }
    }

    @Test
    void aClientThatGotInDespiteTheExtraEntryFailsTheRefusal() {
        Map<String, String> c = client();
        c.put(MultiplayerJudge.REFUSE_REASON, MultiplayerJudge.NOT_REFUSED);
        assertEquals(
            Arrays.asList("refusedNamingTheFile", "reasonInClientLanguage"),
            failedKinds(byId(judge(c, server()), MultiplayerJudge.REFUSE)));
    }

    @Test
    void aRefusalForAnotherReasonDoesNotCount() {
        Map<String, String> c = client();
        c.put(MultiplayerJudge.REFUSE_REASON, "接続がタイムアウトしました");
        assertEquals(
            Collections.singletonList("refusedNamingTheFile"),
            failedKinds(byId(judge(c, server()), MultiplayerJudge.REFUSE)));
    }

    @Test
    void theRefusalNeedsTheServerToHaveLetTheSecondLoginIn() {
        Map<String, String> s = server();
        s.remove(MultiplayerJudge.REFUSE_LOGGED_IN);
        assertEquals(
            Collections.singletonList("serverSawTheSecondLogin"),
            failedKinds(byId(judge(client(), s), MultiplayerJudge.REFUSE)));
    }

    @Test
    void countsOnlyTheCodecLine() {
        assertEquals(
            1,
            MultiplayerJudge.countCodecExceptions(
                Arrays.asList(
                    "[ERROR] [FML] FMLIndexedMessageCodec exception caught | x",
                    "[WARN] [DIYMultiblock] something else")));
        assertFalse(MultiplayerJudge.hasNonAscii("Requires block: Stone"));
        assertTrue(MultiplayerJudge.hasNonAscii("必要なブロック: 石"));
    }
}
