package chlorine.diymultiblock.selftest;

import java.io.File;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.server.MinecraftServer;

import chlorine.diymultiblock.selftest.judge.ScenarioResult;
import chlorine.diymultiblock.selftest.report.Annotations;
import chlorine.diymultiblock.selftest.report.ReportHtml;
import chlorine.diymultiblock.selftest.report.RunInfo;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Advances the RunSchedule once per server tick; when done it writes the report and stops the server. Unless
 * -Pselftest.realtime is given it also drives the ticks, without the wait between them.
 */
public final class SelfTestTicker {

    private final MinecraftServer server;
    private final RunSchedule schedule;
    private final Annotations annotations;
    private final File reportDir;
    private final String startedAt, branch, commit;
    private final List<String> notes;
    private final boolean realTime = RunPace.realTime();
    private final TickLoop loop = new TickLoop(TickLoop.REAL);
    private long startedNanos;
    private boolean started, finished, multiplayer;

    SelfTestTicker(MinecraftServer server, RunSchedule schedule, Annotations annotations, File reportDir,
        String startedAt, String branch, String commit, List<String> notes) {
        this.server = server;
        this.schedule = schedule;
        this.annotations = annotations;
        this.reportDir = reportDir;
        this.startedAt = startedAt;
        this.branch = branch;
        this.commit = commit;
        this.notes = new ArrayList<>(notes);
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (finished || e.phase != TickEvent.Phase.END) return;
        // The tick that starts the loop is left alone, so every scenario step is in a tick of the loop's.
        if (!realTime && !loop.isActive()) return;
        if (!started) {
            started = true;
            startedNanos = System.nanoTime();
        }
        boolean more = false;
        try {
            more = schedule.tick();
        } catch (Throwable t) {
            // RunSchedule contains driver exceptions; reaching here is a bug in the schedule itself.
            SelfTest.LOG.error("selftest schedule crashed", t);
            notes.add("schedule crashed: " + t);
        } finally {
            if (!more) finish();
        }
    }

    /**
     * Takes over from MinecraftServer.run() for the rest of the run. Last of the END listeners, so the outer tick has
     * nothing left to do by then. The multiplayer check keeps to the clock: a real client is on the other side.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void driveTicks(TickEvent.ServerTickEvent e) {
        if (realTime || e.phase != TickEvent.Phase.END) return;
        loop.run(server::isServerRunning, () -> multiplayer || RealTimeHold.AUTO_RELOAD.holds(), server::tick);
    }

    private void finish() {
        finished = true;
        String pace = RunPace.describe(realTime, schedule.elapsed(), (System.nanoTime() - startedNanos) / 1_000_000L);
        notes.add(pace);
        server.logInfo("SELFTEST PACE " + pace);
        List<ScenarioResult> results;
        try {
            results = new ArrayList<>(schedule.results());
        } catch (Throwable t) {
            SelfTest.LOG.error("selftest results could not be read", t);
            writeError(reportDir, "results could not be read", t);
            server.initiateShutdown();
            return;
        }
        if (MultiplayerStage.requested()) {
            multiplayer = true;
            try {
                new MultiplayerStage(server, reportDir, notes, more -> {
                    results.addAll(more);
                    report(results);
                }).begin();
                return;
            } catch (Throwable t) {
                // Report the scenarios anyway; the missing MP section shows the client was never asked in.
                SelfTest.LOG.error("multiplayer check could not start", t);
                notes.add("multiplayer check could not start: " + t);
            }
        }
        report(results);
    }

    /** Writes the report and stops the server. */
    private void report(List<ScenarioResult> results) {
        try {
            int pass = 0, fail = 0, visual = 0;
            for (ScenarioResult r : results) {
                switch (r.verdict) {
                    case PASS:
                        pass++;
                        break;
                    case VISUAL:
                        visual++;
                        break;
                    default:
                        fail++;
                }
            }
            notes.add(
                "WARN+ log lines captured: " + LogCapture.lines()
                    .size());
            try {
                RunInfo info = new RunInfo(
                    startedAt,
                    branch,
                    commit,
                    schedule.elapsed(),
                    schedule.deadlineHit(),
                    notes);
                String html = ReportHtml.render(results, annotations, info);
                reportDir.mkdirs();
                File index = new File(reportDir, "index.html");
                Files.write(index.toPath(), html.getBytes(StandardCharsets.UTF_8));
                SelfTest.LOG.info("selftest report: {}", index.getAbsolutePath());
            } catch (Throwable t) {
                SelfTest.LOG.error("selftest report could not be written", t);
                writeError(reportDir, "report could not be written", t);
            }
            // Through the server's logger so the line lands in logs/latest.log, not only fml-server-latest.log.
            server.logInfo("SELFTEST DONE pass=" + pass + " fail=" + fail + " visual=" + visual);
        } catch (Throwable t) {
            SelfTest.LOG.error("selftest finish failed", t);
            writeError(reportDir, "finish failed", t);
        } finally {
            server.initiateShutdown();
        }
    }

    /** Best effort: leaves report-error.txt with the stack trace; never throws. */
    static void writeError(File reportDir, String what, Throwable t) {
        try {
            StringWriter sw = new StringWriter();
            sw.append(what)
                .append('\n');
            t.printStackTrace(new PrintWriter(sw));
            reportDir.mkdirs();
            Files.write(
                new File(reportDir, "report-error.txt").toPath(),
                sw.toString()
                    .getBytes(StandardCharsets.UTF_8));
        } catch (Throwable ignored) {
            // Nothing left to report to; the caller still shuts the server down.
        }
    }
}
