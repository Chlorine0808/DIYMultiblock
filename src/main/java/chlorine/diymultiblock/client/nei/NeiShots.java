package chlorine.diymultiblock.client.nei;

import java.awt.Point;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;

import org.lwjgl.input.Mouse;

import codechicken.nei.recipe.GuiCraftingRecipe;
import codechicken.nei.recipe.GuiRecipe;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Dev tool for check 32: with {@code -Ddiymultiblock.neiShots=<dir>} the client opens a world, walks the
 * NEI pages of the check data, saves a screenshot of each and the tooltips of every spot, then quits.
 */
public final class NeiShots {

    public static final String PROPERTY = "diymultiblock.neiShots";
    private static final String WORLD = "dmb-neishots";

    private interface Step {

        void run(Minecraft mc);
    }

    private final File dir = new File(System.getProperty(PROPERTY, "."));
    private final List<Step> steps = new ArrayList<>();
    private final List<String> log = new ArrayList<>();
    private boolean launched;
    private int ticksInWorld;
    private int wait;
    private int next;
    private String pendingShot;

    public static boolean enabled() {
        return System.getProperty(PROPERTY) != null;
    }

    public NeiShots() {
        open(NEIHandlerIds.recipe("CheckNeiAlloy"));
        shotAndProbe("01_alloy");
        click(0, "tierUp");
        click(0, "tierUp");
        shotAndProbe("02_alloy_tier_up");
        open(NEIHandlerIds.recipe("CheckNeiCrusher"));
        shotAndProbe("03_crusher");
        open(NEIHandlerIds.recipe("CheckNeiAltar"));
        steps.add(mc -> wait = 40);
        shotAndProbe("04_altar");
        steps.add(mc -> GuiCraftingRecipe.openRecipeGui(NEIHandlerIds.structureIo(), "check_nei_crystal_spire"));
        steps.add(mc -> wait = 40);
        shot("05_structure_io_spire");
        open(NEIHandlerIds.structureIo());
        shot("06_structure_io_all");
        open(NEIHandlerIds.recipe("CheckNeiAlloy"));
        click(0, "machine0");
        steps.add(mc -> wait = 40);
        shot("07_machine_page");
        steps.add(mc -> GuiCraftingRecipe.openRecipeGui("item", new ItemStack(Items.iron_ingot)));
        steps.add(mc -> wait = 20);
        shot("08_iron_ingot");
    }

    private void open(String id) {
        steps.add(mc -> GuiCraftingRecipe.openRecipeGui(id));
        steps.add(mc -> wait = 20);
    }

    private void shot(String name) {
        // Park the cursor over the empty left side so no tooltip covers the page
        steps.add(mc -> parkMouse(10, mc.displayHeight * 35 / 100));
        steps.add(mc -> wait = 3);
        steps.add(mc -> pendingShot = name);
        steps.add(mc -> wait = 5);
    }

    /** An unfocused window ignores setCursorPosition, so the position NEI reads is written directly. */
    private static void parkMouse(int x, int y) {
        Mouse.setCursorPosition(x, y);
        for (String name : new String[] { "x", "y", "absolute_x", "absolute_y" }) {
            try {
                Field field = Mouse.class.getDeclaredField(name);
                field.setAccessible(true);
                field.setInt(null, name.endsWith("x") ? x : y);
            } catch (ReflectiveOperationException ignored) {
                // An LWJGL without the field keeps the real cursor
            }
        }
    }

    private void shotAndProbe(String name) {
        shot(name);
        steps.add(mc -> probe(mc, name));
    }

    private void click(int recipe, String spot) {
        steps.add(mc -> {
            ModularRecipeNEIHandler.CachedModularRecipe cached = cached(mc, recipe);
            if (cached == null) return;
            Point at = cached.page.probePoints()
                .get(spot);
            if (at == null) {
                log.add("! no spot " + spot);
                return;
            }
            ModularRecipeNEIHandler handler = (ModularRecipeNEIHandler) ((GuiRecipe<?>) mc.currentScreen).getHandler();
            handler.follow(cached.page, cached.page.click(at, 0));
        });
        steps.add(mc -> wait = 10);
    }

    private static ModularRecipeNEIHandler.CachedModularRecipe cached(Minecraft mc, int recipe) {
        if (!(mc.currentScreen instanceof GuiRecipe<?>gui)) return null;
        if (!(gui.getHandler() instanceof ModularRecipeNEIHandler handler)) return null;
        if (recipe >= handler.arecipes.size()) return null;
        return (ModularRecipeNEIHandler.CachedModularRecipe) handler.arecipes.get(recipe);
    }

    /** Writes what each spot's tooltip says, with and without Shift for item slots. */
    private void probe(Minecraft mc, String name) {
        log.add("== " + name);
        if (!(mc.currentScreen instanceof GuiRecipe<?>gui) || !(gui.getHandler() instanceof ModularRecipeNEIHandler)) {
            log.add("! not a recipe page: " + mc.currentScreen);
            return;
        }
        log.add(
            "page shows " + gui.getRecipeIndices()
                + " of "
                + ((ModularRecipeNEIHandler) gui.getHandler()).arecipes.size());
        for (int recipe : gui.getRecipeIndices()) {
            ModularRecipeNEIHandler.CachedModularRecipe cached = cached(mc, recipe);
            if (cached == null) continue;
            log.add("-- recipe " + recipe + " (height " + cached.page.getHeight() + ")");
            for (Map.Entry<String, Point> spot : cached.page.probePoints()
                .entrySet()) {
                List<String> tip = new ArrayList<>();
                cached.page.tooltip(spot.getValue(), tip);
                ItemStack stack = cached.page.stackAt(spot.getValue());
                if (stack != null) {
                    tip.add("[item " + stack.stackSize + "x " + stack.getDisplayName() + "]");
                    cached.page.itemTooltip(spot.getValue(), stack, tip);
                    List<String> shifted = new ArrayList<>();
                    NeiNbtTooltip.add(stack, shifted, true);
                    for (String line : shifted) tip.add("[shift] " + line);
                }
                StringBuilder text = new StringBuilder(spot.getKey()).append(":");
                for (String line : tip) text.append(" | ")
                    .append(EnumChatFormatting.getTextWithoutFormattingCodes(line));
                log.add(text.toString());
            }
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) {
            if (!launched && mc.currentScreen instanceof GuiMainMenu) {
                launched = true;
                boolean exists = new File(mc.mcDataDir, "saves/" + WORLD).exists();
                WorldSettings settings = exists ? null
                    : new WorldSettings(0L, WorldSettings.GameType.CREATIVE, false, false, WorldType.FLAT);
                mc.launchIntegratedServer(WORLD, WORLD, settings);
            }
            return;
        }
        if (ticksInWorld++ < 100 || pendingShot != null) return;
        if (wait > 0) {
            wait--;
            return;
        }
        if (next < steps.size()) {
            steps.get(next++)
                .run(mc);
            return;
        }
        try {
            Files.createDirectories(dir.toPath());
            Files.write(new File(dir, "tooltips.txt").toPath(), log, StandardCharsets.UTF_8);
        } catch (IOException e) {
            e.printStackTrace();
        }
        mc.shutdown();
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || pendingShot == null) return;
        Minecraft mc = Minecraft.getMinecraft();
        // saveScreenshot writes into <dir>/screenshots but does not make that folder
        new File(dir, "screenshots").mkdirs();
        ScreenShotHelper
            .saveScreenshot(dir, pendingShot + ".png", mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
        pendingShot = null;
    }
}
