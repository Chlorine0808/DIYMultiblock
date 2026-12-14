package chlorine.diymultiblock.selftest.judge;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import chlorine.diymultiblock.selftest.scenario.Expectation;
import chlorine.diymultiblock.selftest.scenario.InputSpec;
import chlorine.diymultiblock.selftest.scenario.Region;
import chlorine.diymultiblock.selftest.scenario.Scenario;
import chlorine.diymultiblock.selftest.scenario.Step;

/** Judges the multiplayer client check from the facts the client and the server each wrote down. */
public final class MultiplayerJudge {

    public static final String SECTION = "MP";
    public static final String LOGIN = "sMP-login", SYNC = "sMP-sync", LANG = "sMP-lang", REFUSE = "sMP-refuse";
    public static final String CODEC_LINE = "FMLIndexedMessageCodec exception caught";
    /** What the old manual check (A2) searched the log for after a multiplayer session. */
    public static final List<String> PACKET_ERROR_MARKS = Collections.unmodifiableList(
        Arrays.asList(CODEC_LINE, "Failed to process packet", "Missing codec", "IllegalStateException"));

    // Fact keys; both sides write the value keys, each from its own copy of the tile entity.
    public static final String JOINED = "joined", LEFT = "left", TIMED_OUT = "timedOut", DISCONNECTED = "disconnected";
    public static final String LANGUAGE = "language", CODEC_EXCEPTIONS = "codecExceptions";
    public static final String PACKET_ERRORS = "packetErrors", PACKET_ERROR_FIRST = "packetErrors.first";
    public static final String RUN_PROGRESS = "run.progress", RUN_MAX_PROGRESS = "run.maxProgress";
    public static final String ENERGY_STORED = "energy.stored", ENERGY_MAX = "energy.max";
    public static final String FLUID_NAME = "fluid.name", FLUID_AMOUNT = "fluid.amount";
    public static final String COND_WIRE = "cond.wire", COND_TEXT = "cond.text";
    public static final String NOTICE_KEY = "notice.key", NOTICE_TEXT = "notice.text";
    public static final String LOAD_ERRORS = "loadErrors";
    // The second login: the server names a file the client lacks, and the client must refuse it.
    public static final String REFUSE_REASON = "refuse.reason", REFUSE_LOGGED_IN = "refuse.loggedIn";
    public static final String REFUSE_PATH = "selftest/refuse-me.json", NOT_REFUSED = "(not refused)";

    /** The language the client switches to; the dedicated server translates in en_US. */
    public static final String CLIENT_LANGUAGE = "ja_JP";
    public static final String NOTICE_LANG_KEY = "chat.diymultiblock.load_errors";

    private static final String MISSING = "(missing)";
    private static final String SOURCE = "run/future_roadmap.md 判定（2026-12-09）E1・E2, U1〜U6; run/post_split_issues.md P19・P20";

    private MultiplayerJudge() {}

    /**
     * serverLines are the WARN+ lines of the whole server run; stageLines only those logged while the client was
     * asked in, since a scenario may log an IllegalStateException on purpose.
     */
    public static List<ScenarioResult> judge(Map<String, String> client, Map<String, String> server,
        List<String> serverLines, List<String> stageLines) {
        Scenario login = scenario(LOGIN, "A client logs in, stays connected and leaves without a packet error");
        Scenario sync = scenario(
            SYNC,
            "The machine and port GUIs show the server's progress, energy and tank through ModularUI sync values");
        Scenario lang = scenario(
            LANG,
            "Condition text and the load error notice reach the client as keys and read in the client's language");
        Scenario refuse = scenario(
            REFUSE,
            "A client whose config differs from the server's is refused at login and told which file, in its language");
        List<ScenarioResult> out = new ArrayList<>();
        if (client.isEmpty()) {
            String why = "the client wrote no facts"
                + ("true".equals(server.get(TIMED_OUT)) ? "; the server timed out waiting for it" : "")
                + ("true".equals(server.get(JOINED)) ? "" : "; no client logged in");
            for (Scenario s : new Scenario[] { login, sync, lang, refuse }) {
                out.add(ScenarioResult.failed(s, why, Collections.emptyMap()));
            }
            return out;
        }
        out.add(ScenarioResult.of(login, loginChecks(client, server, serverLines, stageLines), Collections.emptyMap()));
        out.add(ScenarioResult.of(sync, syncChecks(client, server), Collections.emptyMap()));
        out.add(ScenarioResult.of(lang, langChecks(client, server), Collections.emptyMap()));
        out.add(ScenarioResult.of(refuse, refuseChecks(client, server), Collections.emptyMap()));
        return out;
    }

    private static List<CheckResult> loginChecks(Map<String, String> client, Map<String, String> server,
        List<String> serverLines, List<String> stageLines) {
        List<CheckResult> checks = new ArrayList<>();
        checks.add(
            new CheckResult(
                "joined",
                "true".equals(client.get(JOINED)) && "true".equals(server.get(JOINED)),
                "both sides see the login",
                "client " + client.get(JOINED) + ", server " + server.get(JOINED)));
        checks.add(
            new CheckResult(
                "disconnected",
                client.get(DISCONNECTED) == null && "true".equals(server.get(LEFT)),
                "no disconnect but the client's own, then the server sees it leave",
                (client.get(DISCONNECTED) == null ? "none" : client.get(DISCONNECTED)) + "; server saw it leave: "
                    + server.get(LEFT)));
        int serverCodec = countCodecExceptions(serverLines);
        checks.add(
            new CheckResult(
                "serverCodecExceptions",
                serverCodec == 0,
                "0 \"" + CODEC_LINE + "\"",
                Integer.toString(serverCodec)));
        String clientCodec = client.get(CODEC_EXCEPTIONS);
        checks.add(
            new CheckResult(
                "clientCodecExceptions",
                "0".equals(clientCodec),
                "0 \"" + CODEC_LINE + "\"",
                clientCodec == null ? MISSING : clientCodec));
        List<String> serverErrors = packetErrorLines(stageLines);
        checks.add(
            new CheckResult(
                "serverPacketErrors",
                serverErrors.isEmpty(),
                "no line with " + PACKET_ERROR_MARKS + " while the client was in",
                serverErrors.isEmpty() ? "0" : serverErrors.size() + ": " + serverErrors.get(0)));
        String clientErrors = client.get(PACKET_ERRORS);
        checks.add(
            new CheckResult(
                "clientPacketErrors",
                "0".equals(clientErrors),
                "no line with " + PACKET_ERROR_MARKS + " after connecting",
                clientErrors == null ? MISSING
                    : clientErrors
                        + (client.get(PACKET_ERROR_FIRST) == null ? "" : ": " + client.get(PACKET_ERROR_FIRST))));
        return checks;
    }

    private static List<CheckResult> syncChecks(Map<String, String> client, Map<String, String> server) {
        List<CheckResult> checks = new ArrayList<>();
        checks.add(equal("maxProgress", client, server, RUN_MAX_PROGRESS));
        checks.add(progress(client.get(RUN_PROGRESS), server.get(RUN_MAX_PROGRESS)));
        checks.add(equal("energyStored", client, server, ENERGY_STORED));
        checks.add(equal("energyMax", client, server, ENERGY_MAX));
        checks.add(equal("fluidName", client, server, FLUID_NAME));
        checks.add(equal("fluidAmount", client, server, FLUID_AMOUNT));
        return checks;
    }

    /** Progress moves every tick, so the client's reading only has to have started and stay within the maximum. */
    private static CheckResult progress(String clientValue, String serverMax) {
        String expected = "1.." + serverMax;
        if (clientValue == null) return new CheckResult("progress", false, expected, MISSING);
        long p = parse(clientValue), max = parse(serverMax);
        return new CheckResult("progress", p > 0 && p <= max, expected, clientValue);
    }

    private static List<CheckResult> langChecks(Map<String, String> client, Map<String, String> server) {
        List<CheckResult> checks = new ArrayList<>();
        String language = client.get(LANGUAGE);
        checks.add(same("clientLanguage", CLIENT_LANGUAGE, language, CLIENT_LANGUAGE.equals(language)));
        checks.add(equal("conditionWire", client, server, COND_WIRE));
        String text = client.get(COND_TEXT);
        String serverText = server.get(COND_TEXT);
        checks.add(
            new CheckResult(
                "conditionTextDiffersFromServer",
                text != null && !text.equals(serverText),
                "not the server's \"" + serverText + "\"",
                text == null ? MISSING : text));
        checks.add(
            new CheckResult(
                "conditionTextInClientLanguage",
                text != null && hasNonAscii(text),
                "text in " + CLIENT_LANGUAGE,
                text == null ? MISSING : text));
        if (parse(server.get(LOAD_ERRORS)) > 0) {
            String key = client.get(NOTICE_KEY);
            checks.add(same("noticeKey", NOTICE_LANG_KEY, key, NOTICE_LANG_KEY.equals(key)));
            String notice = client.get(NOTICE_TEXT);
            checks.add(
                new CheckResult(
                    "noticeInClientLanguage",
                    notice != null && hasNonAscii(notice),
                    "text in " + CLIENT_LANGUAGE,
                    notice == null ? MISSING : notice));
        } else {
            checks.add(
                new CheckResult(
                    "noticeKey",
                    false,
                    "the server to hold load errors, so the notice is sent",
                    "loadErrors=" + server.get(LOAD_ERRORS)));
        }
        return checks;
    }

    private static List<CheckResult> refuseChecks(Map<String, String> client, Map<String, String> server) {
        List<CheckResult> checks = new ArrayList<>();
        checks.add(
            new CheckResult(
                "serverSawTheSecondLogin",
                "true".equals(server.get(REFUSE_LOGGED_IN)),
                "the server lets the client in, then sends a list naming " + REFUSE_PATH,
                String.valueOf(server.get(REFUSE_LOGGED_IN))));
        String reason = client.get(REFUSE_REASON);
        checks.add(
            new CheckResult(
                "refusedNamingTheFile",
                reason != null && reason.contains(REFUSE_PATH),
                "GuiDisconnected naming " + REFUSE_PATH,
                reason == null ? MISSING : reason));
        checks.add(
            new CheckResult(
                "reasonInClientLanguage",
                reason != null && hasNonAscii(reason),
                "text in " + CLIENT_LANGUAGE,
                reason == null ? MISSING : reason));
        return checks;
    }

    /** The lines that hold one of {@link #PACKET_ERROR_MARKS}. */
    public static List<String> packetErrorLines(List<String> lines) {
        List<String> out = new ArrayList<>();
        for (String line : lines) {
            for (String mark : PACKET_ERROR_MARKS) {
                if (line.contains(mark)) {
                    out.add(line);
                    break;
                }
            }
        }
        return out;
    }

    public static int countCodecExceptions(List<String> lines) {
        int n = 0;
        for (String line : lines) if (line.contains(CODEC_LINE)) n++;
        return n;
    }

    /** True when the text has a character outside ASCII: the Japanese the client is switched to. */
    public static boolean hasNonAscii(String text) {
        for (int i = 0; i < text.length(); i++) if (text.charAt(i) > 0x7f) return true;
        return false;
    }

    private static CheckResult equal(String kind, Map<String, String> client, Map<String, String> server, String key) {
        String c = client.get(key), s = server.get(key);
        return same(kind, s, c, c != null && c.equals(s));
    }

    private static CheckResult same(String kind, String expected, String actual, boolean passed) {
        return new CheckResult(kind, passed, String.valueOf(expected), actual == null ? MISSING : actual);
    }

    private static long parse(String s) {
        if (s == null) return 0;
        try {
            return Long.parseLong(s.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static Scenario scenario(String id, String title) {
        return new Scenario(
            id,
            SECTION,
            title,
            SOURCE,
            0,
            64,
            false,
            false,
            null,
            Collections.<InputSpec>emptyList(),
            Collections.<Step>emptyList(),
            0,
            Collections.<String, Region>emptyMap(),
            Collections.<String, Integer>emptyMap(),
            Collections.<Expectation>emptyList(),
            null);
    }
}
