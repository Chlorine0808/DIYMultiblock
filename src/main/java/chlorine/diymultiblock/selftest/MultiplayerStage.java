package chlorine.diymultiblock.selftest;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.mojang.authlib.GameProfile;

import chlorine.diymultiblock.api.modular.IPortType;
import chlorine.diymultiblock.api.text.LangText;
import chlorine.diymultiblock.common.command.LoadErrorReport;
import chlorine.diymultiblock.common.configcheck.ConfigCheck;
import chlorine.diymultiblock.common.tile.TEMachineController;
import chlorine.diymultiblock.common.tile.energy.AbstractEnergyIOPortTE;
import chlorine.diymultiblock.common.tile.fluid.AbstractFluidPortTE;
import chlorine.diymultiblock.selftest.judge.MultiplayerJudge;
import chlorine.diymultiblock.selftest.judge.ScenarioResult;
import chlorine.diymultiblock.selftest.scenario.InputSpec;
import chlorine.diymultiblock.selftest.scenario.MachineSpec;
import chlorine.diymultiblock.selftest.scenario.Scenario;
import chlorine.diymultiblock.util.GameTranslator;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * After the scenarios: builds a few machines, waits for one real client to read their GUIs, then judges both sides.
 * Public because the event handlers FML generates cannot reach a package-private class.
 */
public final class MultiplayerStage {

    static final String PROPERTY = "diymultiblock.selftest.client";
    static final String PLAYER_PROPERTY = "diymultiblock.selftest.client.name";

    /** A client with this mod list takes minutes to start; the script starts it only once the ready file exists. */
    static final long WAIT_TICKS = 20L * 60 * 15;
    static final long STAY_TICKS = 20L * 60 * 5;
    /**
     * After the first visit the client logs in again to be refused, then adds that to its facts file; the judging
     * waits this long for it.
     */
    static final long REFUSE_WAIT_TICKS = 20L * 60 * 3;

    // Below what the tier 0 energy input (2048 RF) and fluid input (1000 mB) hold.
    static final int ENERGY = 1357, FLUID = 750;

    private final MinecraftServer server;
    private final File reportDir;
    private final List<String> notes;
    private final Consumer<List<ScenarioResult>> done;
    private final String playerName = System.getProperty(PLAYER_PROPERTY, "Developer");
    private final TestSites sites = new TestSites();

    private TestSites.Site site;
    private MachineRig run, cond;
    private int[] energyCell, fluidCell;
    private long ticks, joinedAt = -1, leftAt = -1;
    private int logins;
    private boolean refuseLoggedIn;
    private int logMark;
    private boolean timedOut, finished;

    MultiplayerStage(MinecraftServer server, File reportDir, List<String> notes, Consumer<List<ScenarioResult>> done) {
        this.server = server;
        this.reportDir = reportDir;
        this.notes = notes;
        this.done = done;
    }

    static boolean requested() {
        return "true".equals(System.getProperty(PROPERTY));
    }

    void begin() throws Exception {
        logMark = LogCapture.size();
        Scenario placeholder = Scenario.invalid("sMP-site", MultiplayerJudge.SECTION, "", "multiplayer site");
        site = sites.allocate(placeholder);
        run = MachineRig.build(site, spec("selftest_probe"));
        run.insert(
            Arrays.asList(
                new InputSpec(InputSpec.Kind.ITEM, "minecraft:snowball", 1),
                new InputSpec(InputSpec.Kind.ENERGY, null, ENERGY)));
        energyCell = run.firstPortCell(true, IPortType.Type.ENERGY);
        if (energyCell == null) throw new IllegalStateException("selftest_probe has no energy input");

        // Inside the cleared box of the first site; its ticket keeps both loaded.
        TestSites.Site condSite = new TestSites.Site(sites, placeholder, site.world, site.x + 6, site.y, site.z);
        cond = MachineRig.build(condSite, spec("selftest_cond_block"));
        cond.insert(Collections.singletonList(new InputSpec(InputSpec.Kind.ITEM, "minecraft:sand", 1)));

        // Between the two machines: the server ignores a click more than 6 blocks (reach 5 + 1) away.
        fluidCell = new int[] { site.x + 3, site.y, site.z };
        site.world.setBlock(fluidCell[0], fluidCell[1], fluidCell[2], MachineRig.block("diymultiblock:fluid_input"));
        TileEntity t = site.world.getTileEntity(fluidCell[0], fluidCell[1], fluidCell[2]);
        if (!(t instanceof AbstractFluidPortTE port)) throw new IllegalStateException("no fluid port at " + t);
        port.fill(ForgeDirection.UNKNOWN, new FluidStack(FluidRegistry.WATER, FLUID), true);

        int[] stand = stand();
        site.world.setBlock(stand[0], stand[1] - 1, stand[2], Blocks.stone);

        // The load error notice goes to operators only.
        server.getConfigurationManager()
            .func_152605_a(new GameProfile(offlineUuid(playerName), playerName));

        Map<String, String> ready = new LinkedHashMap<>();
        TEMachineController c = run.controller();
        ready.put(MultiplayerFacts.RUN, MultiplayerFacts.position(c.xCoord, c.yCoord, c.zCoord));
        TEMachineController k = cond.controller();
        ready.put(MultiplayerFacts.COND, MultiplayerFacts.position(k.xCoord, k.yCoord, k.zCoord));
        ready.put(MultiplayerFacts.ENERGY, MultiplayerFacts.position(energyCell[0], energyCell[1], energyCell[2]));
        ready.put(MultiplayerFacts.FLUID, MultiplayerFacts.position(fluidCell[0], fluidCell[1], fluidCell[2]));
        ready.put(MultiplayerFacts.STAND, MultiplayerFacts.position(stand[0], stand[1], stand[2]));
        MultiplayerFacts.write(new File(reportDir, MultiplayerFacts.READY_FILE), ready);

        FMLCommonHandler.instance()
            .bus()
            .register(this);
        server.logInfo("SELFTEST CLIENT WAITING for " + playerName);
    }

    private int[] stand() {
        return new int[] { site.x + 3, site.y, site.z - 3 };
    }

    private static MachineSpec spec(String structure) {
        return new MachineSpec(
            structure,
            "NORTH",
            "NORMAL",
            "NONE",
            Collections.<String, String>emptyMap(),
            1,
            false,
            Collections.<String, String>emptyMap(),
            Collections.<InputSpec>emptyList(),
            new int[0]);
    }

    /** The UUID an offline-mode server gives the name. */
    static UUID offlineUuid(String name) {
        return UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (finished || !(e.player instanceof EntityPlayerMP player)) return;
        if (++logins > 1) {
            // The refusal probe: the server lets it in, then the client leaves on its own.
            refuseLoggedIn = true;
            notes.add("multiplayer: the client logged in again " + seconds(ticks - leftAt) + " after it left");
            return;
        }
        joinedAt = ticks;
        notes.add(
            "multiplayer: " + player.getCommandSenderName() + " logged in " + seconds(ticks) + " after the wait began");
        if (!server.getConfigurationManager()
            .func_152596_g(player.getGameProfile())) {
            // Another UUID than the offline one (a mod can map the name); the login notice has already gone.
            notes.add("multiplayer: " + player.getGameProfile() + " was not an operator at login");
        }
        player.setGameType(WorldSettings.GameType.CREATIVE);
        int[] s = stand();
        player.playerNetServerHandler.setPlayerLocation(s[0] + 0.5, s[1], s[2] + 0.5, 0, 30);
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (finished || joinedAt < 0) return;
        if (leftAt >= 0) {
            notes.add("multiplayer: the client left again " + seconds(ticks - leftAt) + " after its first visit");
            return;
        }
        leftAt = ticks;
        notes.add("multiplayer: the client left " + seconds(leftAt - joinedAt) + " after it logged in");
        // The next login is sent a list with a file the client lacks.
        ConfigCheck.addToSentListForSelftest(MultiplayerJudge.REFUSE_PATH);
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (finished || e.phase != TickEvent.Phase.END) return;
        ticks++;
        if (joinedAt < 0 && ticks % 20 == 0 && new File(reportDir, MultiplayerFacts.CLIENT_FILE).isFile()) {
            // A client dropped during the handshake never logs in or out, but it still writes its facts.
            notes.add("multiplayer: the client gave up before it logged in");
            finish();
        } else if (joinedAt < 0 && ticks > WAIT_TICKS) {
            timedOut = true;
            notes.add("multiplayer: no client logged in within " + seconds(WAIT_TICKS));
            finish();
        } else if (leftAt >= 0 && ticks % 20 == 0 && clientNotedRefusal()) {
            finish();
        } else if (leftAt >= 0 && ticks - leftAt > REFUSE_WAIT_TICKS) {
            notes.add("multiplayer: the client did not report the refusal within " + seconds(REFUSE_WAIT_TICKS));
            finish();
        } else if (joinedAt >= 0 && leftAt < 0 && ticks - joinedAt > STAY_TICKS) {
            timedOut = true;
            notes.add("multiplayer: the client was still logged in after " + seconds(STAY_TICKS));
            finish();
        }
    }

    private void finish() {
        finished = true;
        ConfigCheck.addToSentListForSelftest(null);
        FMLCommonHandler.instance()
            .bus()
            .unregister(this);
        List<ScenarioResult> results;
        try {
            Map<String, String> client = MultiplayerFacts.read(new File(reportDir, MultiplayerFacts.CLIENT_FILE));
            List<String> lines = LogCapture.lines();
            results = MultiplayerJudge
                .judge(client, serverFacts(), lines, lines.subList(Math.min(logMark, lines.size()), lines.size()));
        } catch (Throwable t) {
            SelfTest.LOG.error("multiplayer check could not be judged", t);
            notes.add("multiplayer check could not be judged: " + t);
            results = Collections.emptyList();
        } finally {
            if (site != null) sites.release(site);
        }
        done.accept(results);
    }

    private Map<String, String> serverFacts() {
        Map<String, String> f = new LinkedHashMap<>();
        f.put(MultiplayerJudge.JOINED, Boolean.toString(joinedAt >= 0));
        f.put(MultiplayerJudge.LEFT, Boolean.toString(leftAt >= 0));
        f.put(MultiplayerJudge.TIMED_OUT, Boolean.toString(timedOut));
        TEMachineController c = run.controller();
        f.put(
            MultiplayerJudge.RUN_PROGRESS,
            Long.toString(
                (long) c.getProcessAgent()
                    .getProgress()));
        f.put(
            MultiplayerJudge.RUN_MAX_PROGRESS,
            Integer.toString(
                c.getProcessAgent()
                    .getMaxProgress()));
        TileEntity e = site.world.getTileEntity(energyCell[0], energyCell[1], energyCell[2]);
        if (e instanceof AbstractEnergyIOPortTE port) {
            f.put(MultiplayerJudge.ENERGY_STORED, Integer.toString(port.getEnergyStored()));
            f.put(MultiplayerJudge.ENERGY_MAX, Integer.toString(port.getMaxEnergyStored()));
        }
        TileEntity t = site.world.getTileEntity(fluidCell[0], fluidCell[1], fluidCell[2]);
        if (t instanceof AbstractFluidPortTE port) {
            FluidStack fluid = port.getTankInfo(ForgeDirection.UNKNOWN)[0].fluid;
            if (fluid != null) {
                f.put(
                    MultiplayerJudge.FLUID_NAME,
                    fluid.getFluid()
                        .getName());
                f.put(MultiplayerJudge.FLUID_AMOUNT, Integer.toString(fluid.amount));
            }
        }
        TEMachineController k = cond.controller();
        f.put(MultiplayerJudge.COND_WIRE, LangText.toWire(k.getLastProcessErrorDetail()));
        f.put(MultiplayerJudge.COND_TEXT, GameTranslator.resolve(k.getLastProcessErrorDetail()));
        f.put(MultiplayerJudge.LOAD_ERRORS, Integer.toString(LoadErrorReport.total()));
        f.put(MultiplayerJudge.REFUSE_LOGGED_IN, Boolean.toString(refuseLoggedIn));
        return f;
    }

    private boolean clientNotedRefusal() {
        return MultiplayerFacts.read(new File(reportDir, MultiplayerFacts.CLIENT_FILE))
            .containsKey(MultiplayerJudge.REFUSE_REASON);
    }

    private static String seconds(long ticks) {
        return (ticks / 20) + " s";
    }
}
