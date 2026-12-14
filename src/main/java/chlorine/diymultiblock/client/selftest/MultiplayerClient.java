package chlorine.diymultiblock.client.selftest;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiDisconnected;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.resources.Language;
import net.minecraft.client.resources.LanguageManager;
import net.minecraft.inventory.Container;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.fluids.FluidStack;

import com.cleanroommc.modularui.screen.ModularContainer;
import com.cleanroommc.modularui.value.sync.FluidSlotSyncHandler;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.value.sync.StringSyncValue;
import com.cleanroommc.modularui.value.sync.SyncHandler;

import chlorine.diymultiblock.api.text.LangText;
import chlorine.diymultiblock.selftest.LogCapture;
import chlorine.diymultiblock.selftest.MultiplayerFacts;
import chlorine.diymultiblock.selftest.judge.MultiplayerJudge;
import chlorine.diymultiblock.util.GameTranslator;
import cpw.mods.fml.client.FMLClientHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * The client half of the multiplayer check: with {@code -Ddiymultiblock.selftest.client.report=<dir>} it switches to
 * Japanese, waits for the selftest server's ready file, logs in, opens the GUIs the file names, writes what they
 * showed, logs in once more to be refused by the config check (the server adds a file to its list) and quits.
 */
public final class MultiplayerClient {

    public static final String PROPERTY = "diymultiblock.selftest.client.report";
    public static final String SERVER_PROPERTY = "diymultiblock.selftest.client.server";

    private static final long WAIT_READY_TICKS = 20L * 60 * 20;
    private static final int CONNECT_ATTEMPTS = 3;
    private static final int SETTLE_AFTER_JOIN = 60, WAIT_OPEN = 400, SETTLE_OPEN = 20, PAUSE = 10, QUIT_AFTER = 40;
    /** Seen once: the server thread stalled 43 s right after a fresh login, before it moved the player. */
    private static final int WAIT_STAND = 20 * 60 * 3;
    /** The refused login: joining takes a few seconds, the server's list follows at once. */
    private static final int WAIT_REFUSAL = 20 * 60;

    private enum Phase {
        MENU,
        CONNECTING,
        IN_WORLD,
        LEAVING,
        DONE
    }

    private final File reportDir = new File(System.getProperty(PROPERTY, "."));
    private final String address = System.getProperty(SERVER_PROPERTY, "localhost:25571");
    private final Map<String, String> facts = new LinkedHashMap<>();
    private final List<String[]> targets = new ArrayList<>();
    private Map<String, String> ready;
    private Phase phase = Phase.MENU;
    private String originalLanguage;
    private long tick, phaseStart;
    private int target, step, wait, attempts;
    private boolean atStand;
    /** After the GUIs: log in once more to a server whose list names a file this client lacks. */
    private boolean probing, probed;
    /** Where the captured log stood when the first connection began; startup noise before it is not judged. */
    private int logMark = -1;

    public static boolean enabled() {
        return System.getProperty(PROPERTY) != null;
    }

    @SubscribeEvent
    public void onChat(ClientChatReceivedEvent e) {
        IChatComponent message = e.message;
        if (message instanceof ChatComponentTranslation t && t.getKey()
            .startsWith(MultiplayerJudge.NOTICE_LANG_KEY) && !facts.containsKey(MultiplayerJudge.NOTICE_KEY)) {
            facts.put(MultiplayerJudge.NOTICE_KEY, t.getKey());
            facts.put(MultiplayerJudge.NOTICE_TEXT, message.getUnformattedText());
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || phase == Phase.DONE) return;
        Minecraft mc = Minecraft.getMinecraft();
        tick++;
        try {
            step(mc);
        } catch (Throwable t) {
            // A throw here would stop the game on its crash screen and leave both sides waiting.
            t.printStackTrace();
            facts.put(MultiplayerJudge.DISCONNECTED, "client check crashed: " + t);
            if (phase == Phase.LEAVING) {
                phase = Phase.DONE;
                mc.shutdown();
            } else {
                leave(mc);
            }
        }
    }

    private void step(Minecraft mc) {
        switch (phase) {
            case MENU:
                menu(mc);
                break;
            case CONNECTING:
            case IN_WORLD:
                if (probing) {
                    probe(mc);
                    return;
                }
                if (mc.currentScreen instanceof GuiDisconnected gui) {
                    if (phase == Phase.CONNECTING && ++attempts < CONNECT_ATTEMPTS) {
                        // Seen once: the server never answered the login and the client timed out after 20 s.
                        facts.put("connect.retry." + attempts, reason(gui));
                        enter(Phase.MENU);
                        mc.displayGuiScreen(new GuiMainMenu());
                        return;
                    }
                    facts.put(MultiplayerJudge.DISCONNECTED, "GuiDisconnected: " + reason(gui));
                    leave(mc);
                    return;
                }
                if (phase == Phase.CONNECTING && mc.theWorld != null && mc.thePlayer != null) {
                    facts.put(MultiplayerJudge.JOINED, "true");
                    enter(Phase.IN_WORLD);
                    wait = SETTLE_AFTER_JOIN;
                }
                if (phase == Phase.IN_WORLD) inWorld(mc);
                break;
            case LEAVING:
                if (tick - phaseStart >= QUIT_AFTER) {
                    if (!probed && !probing
                        && "true".equals(facts.get(MultiplayerJudge.JOINED))
                        && !facts.containsKey(MultiplayerJudge.DISCONNECTED)) {
                        probing = true;
                        enter(Phase.MENU);
                        return;
                    }
                    phase = Phase.DONE;
                    // Nothing has saved the options with Japanese in them; put the field back all the same.
                    if (originalLanguage != null) mc.gameSettings.language = originalLanguage;
                    mc.shutdown();
                }
                break;
            default:
        }
    }

    private void menu(Minecraft mc) {
        if (!(mc.currentScreen instanceof GuiMainMenu)) return;
        if (originalLanguage == null) {
            originalLanguage = mc.gameSettings.language;
            switchLanguage(mc, MultiplayerJudge.CLIENT_LANGUAGE);
        }
        if (tick % 20 != 0) return;
        File readyFile = new File(reportDir, MultiplayerFacts.READY_FILE);
        if (readyFile.isFile()) {
            ready = MultiplayerFacts.read(readyFile);
            targets.clear();
            for (String key : new String[] { MultiplayerFacts.RUN, MultiplayerFacts.ENERGY, MultiplayerFacts.FLUID,
                MultiplayerFacts.COND }) {
                targets.add(new String[] { key, ready.get(key) });
            }
            enter(Phase.CONNECTING);
            if (logMark < 0) logMark = LogCapture.size();
            // Through FML, which arms the latch its handshake waits on; a bare GuiConnecting fails with an NPE.
            // setupServerList makes the map connectToServer reads; the multiplayer screen would have made it.
            FMLClientHandler fml = FMLClientHandler.instance();
            fml.setupServerList();
            fml.connectToServer(mc.currentScreen, new ServerData("DMB selftest", address));
        } else if (tick > WAIT_READY_TICKS) {
            facts.put(MultiplayerJudge.DISCONNECTED, "the server never wrote " + readyFile);
            writeFacts(mc);
            phase = Phase.DONE;
            mc.shutdown();
        }
    }

    /** Only the language: a full resource reload would also rebuild every texture. */
    private static void switchLanguage(Minecraft mc, String code) {
        LanguageManager languages = mc.getLanguageManager();
        for (Object o : languages.getLanguages()) {
            Language language = (Language) o;
            if (language.getLanguageCode()
                .equals(code)) languages.setCurrentLanguage(language);
        }
        mc.gameSettings.language = code;
        languages.onResourceManagerReload(mc.getResourceManager());
        mc.fontRenderer.setUnicodeFlag(languages.isCurrentLocaleUnicode() || mc.gameSettings.forceUnicodeFont);
    }

    /** One GUI per target: click it, wait for the server to open it, let the sync values arrive, read, close. */
    private void inWorld(Minecraft mc) {
        if (wait > 0) {
            wait--;
            return;
        }
        if (!atStand) {
            // Click only once the server has moved us next to the machines: that shows it handles our packets.
            int[] s = MultiplayerFacts.position(ready.get(MultiplayerFacts.STAND));
            if (s == null || mc.thePlayer.getDistanceSq(s[0] + 0.5, s[1], s[2] + 0.5) < 9) {
                atStand = true;
                facts.put("stand.reachedAfterTicks", Long.toString(tick - phaseStart));
                wait = SETTLE_OPEN;
            } else if (tick - phaseStart > WAIT_STAND) {
                atStand = true;
                facts.put("stand.reachedAfterTicks", "never");
            }
            return;
        }
        if (target >= targets.size()) {
            writeFacts(mc);
            leave(mc);
            return;
        }
        String[] t = targets.get(target);
        int[] p = MultiplayerFacts.position(t[1]);
        switch (step) {
            case 0:
                if (p == null) {
                    next();
                    return;
                }
                mc.thePlayer.closeScreen();
                mc.playerController.onPlayerRightClick(
                    mc.thePlayer,
                    mc.theWorld,
                    mc.thePlayer.getHeldItem(),
                    p[0],
                    p[1],
                    p[2],
                    1,
                    Vec3.createVectorHelper(p[0] + 0.5, p[1] + 1.0, p[2] + 0.5));
                step = 1;
                phaseStart = tick;
                break;
            case 1:
                if (mc.thePlayer.openContainer instanceof ModularContainer) {
                    step = 2;
                    wait = SETTLE_OPEN;
                } else if (tick - phaseStart > WAIT_OPEN) {
                    facts.put("gui." + t[0], "did not open");
                    next();
                }
                break;
            default:
                read(t[0], mc.thePlayer.openContainer);
                facts.put("gui." + t[0], "opened");
                mc.thePlayer.closeScreen();
                next();
        }
    }

    /** Waits for the server's list to close the connection, and notes what the disconnect screen said. */
    private void probe(Minecraft mc) {
        String reason = null;
        if (mc.currentScreen instanceof GuiDisconnected gui) reason = reason(gui);
        else if (tick - phaseStart > WAIT_REFUSAL)
            reason = MultiplayerJudge.NOT_REFUSED + (mc.theWorld != null ? " (stayed in)" : "");
        if (reason == null) return;
        facts.put(MultiplayerJudge.REFUSE_REASON, reason);
        probing = false;
        probed = true;
        writeFactsFile();
        leave(mc);
    }

    private void next() {
        target++;
        step = 0;
        wait = PAUSE;
    }

    private void read(String what, Container container) {
        if (!(container instanceof ModularContainer modular)) return;
        PanelSyncManager sync = modular.getSyncManager()
            .getMainPSM();
        switch (what) {
            case MultiplayerFacts.RUN:
                putInt(MultiplayerJudge.RUN_PROGRESS, sync.findSyncHandlerNullable("processProgress", 0));
                putInt(MultiplayerJudge.RUN_MAX_PROGRESS, sync.findSyncHandlerNullable("processMaxProgress", 0));
                break;
            case MultiplayerFacts.ENERGY:
                putInt(MultiplayerJudge.ENERGY_STORED, sync.findSyncHandlerNullable("energySyncer", 0));
                putInt(MultiplayerJudge.ENERGY_MAX, sync.findSyncHandlerNullable("maxEnergySyncer", 0));
                break;
            case MultiplayerFacts.FLUID:
                for (SyncHandler<?> h : handlers(sync)) {
                    if (h instanceof FluidSlotSyncHandler fluidSlot) {
                        FluidStack fluid = fluidSlot.getValue();
                        if (fluid == null) continue;
                        facts.put(
                            MultiplayerJudge.FLUID_NAME,
                            fluid.getFluid()
                                .getName());
                        facts.put(MultiplayerJudge.FLUID_AMOUNT, Integer.toString(fluid.amount));
                    }
                }
                break;
            case MultiplayerFacts.COND:
                if (sync.findSyncHandlerNullable("lastErrorText", 0) instanceof StringSyncValue wire) {
                    facts.put(MultiplayerJudge.COND_WIRE, wire.getStringValue());
                    facts.put(
                        MultiplayerJudge.COND_TEXT,
                        GameTranslator.resolve(LangText.fromWire(wire.getStringValue())));
                }
                break;
            default:
        }
    }

    private void putInt(String key, SyncHandler<?> handler) {
        if (handler instanceof IntSyncValue value) facts.put(key, Integer.toString(value.getIntValue()));
    }

    /** The fluid slot registers its sync handler under a generated name, so every handler is looked at. */
    @SuppressWarnings("unchecked")
    private static Iterable<SyncHandler<?>> handlers(PanelSyncManager sync) {
        try {
            Field f = PanelSyncManager.class.getDeclaredField("syncHandlers");
            f.setAccessible(true);
            return ((Map<String, SyncHandler<?>>) f.get(sync)).values();
        } catch (ReflectiveOperationException e) {
            return new ArrayList<>();
        }
    }

    private void writeFacts(Minecraft mc) {
        facts.put(
            MultiplayerJudge.LANGUAGE,
            mc.getLanguageManager()
                .getCurrentLanguage()
                .getLanguageCode());
        List<String> lines = LogCapture.lines();
        facts.put(MultiplayerJudge.CODEC_EXCEPTIONS, Integer.toString(MultiplayerJudge.countCodecExceptions(lines)));
        int from = logMark < 0 ? lines.size() : Math.min(logMark, lines.size());
        List<String> errors = MultiplayerJudge.packetErrorLines(lines.subList(from, lines.size()));
        facts.put(MultiplayerJudge.PACKET_ERRORS, Integer.toString(errors.size()));
        if (!errors.isEmpty()) facts.put(MultiplayerJudge.PACKET_ERROR_FIRST, errors.get(0));
        writeFactsFile();
    }

    private void writeFactsFile() {
        try {
            MultiplayerFacts.write(new File(reportDir, MultiplayerFacts.CLIENT_FILE), facts);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void leave(Minecraft mc) {
        enter(Phase.LEAVING);
        if (mc.theWorld != null) {
            mc.theWorld.sendQuittingDisconnectingPacket();
            mc.loadWorld((WorldClient) null);
        }
        mc.displayGuiScreen(new GuiMainMenu());
        if (!new File(reportDir, MultiplayerFacts.CLIENT_FILE).isFile()) writeFacts(mc);
    }

    private void enter(Phase next) {
        phase = next;
        phaseStart = tick;
    }

    private static String reason(GuiDisconnected gui) {
        for (Field f : GuiDisconnected.class.getDeclaredFields()) {
            if (!IChatComponent.class.isAssignableFrom(f.getType())) continue;
            try {
                f.setAccessible(true);
                Object message = f.get(gui);
                if (message != null) return ((IChatComponent) message).getUnformattedText();
            } catch (ReflectiveOperationException ignored) {
                // The class name alone still says the connection dropped
            }
        }
        return "(no reason)";
    }
}
