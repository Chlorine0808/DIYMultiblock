package chlorine.diymultiblock.client.nei;

import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.json.ItemJson;
import codechicken.lib.gui.GuiDraw;
import codechicken.nei.guihook.GuiContainerManager;

/** Small drawing helpers for the NEI recipe page: scaled items, the globe and tiny text. */
public final class NeiIcons {

    private static final ResourceLocation GLOBE = new ResourceLocation(Reference.MOD_ID, "textures/gui/nei/globe.png");
    private static final Map<String, ItemStack> RESOLVED = new HashMap<>();
    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);
    private static final long START_YAW = 45;

    private NeiIcons() {}

    /** {@code modid:name[:meta]} as an item, or null when nothing has that name. Cached. */
    public static ItemStack stack(String spec) {
        if (spec == null) return null;
        if (RESOLVED.containsKey(spec)) return RESOLVED.get(spec);
        ItemStack stack = null;
        try {
            ItemJson json = new ItemJson();
            json.name = spec;
            stack = ItemJson.resolveItemStack(json);
        } catch (RuntimeException ignored) {}
        RESOLVED.put(spec, stack);
        return stack;
    }

    /** Draws an item {@code size} pixels square with its top-left at (x, y). */
    public static void drawItem(ItemStack stack, int x, int y, int size) {
        if (stack == null) return;
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, 0);
        float scale = size / 16f;
        GL11.glScalef(scale, scale, 1);
        ItemStack one = stack.copy();
        one.stackSize = 1;
        GuiContainerManager.drawItem(0, 0, one);
        GL11.glPopMatrix();
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glColor4f(1, 1, 1, 1);
    }

    public static void drawGlobe(int x, int y, int size) {
        Minecraft.getMinecraft().renderEngine.bindTexture(GLOBE);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glEnable(GL11.GL_BLEND);
        Gui.func_146110_a(x, y, 0, 0, size, size, size, size);
        GL11.glDisable(GL11.GL_BLEND);
    }

    /** Badge-sized text whose bottom-right corner sits at (right, bottom), as a stack size does (NR-6). */
    public static void drawCornerText(String text, int right, int bottom, int color) {
        float scale = NeiBadgeScale.BADGE;
        int x = right - Math.round(width(text) * scale);
        int y = bottom - Math.round(Minecraft.getMinecraft().fontRenderer.FONT_HEIGHT * scale);
        drawScaledText(text, x, y, scale, color);
    }

    /** Badge text, at most {@link NeiBadgeScale#BADGE} and kept inside {@code room} pixels of width. */
    public static void drawFittedText(String text, int x, int y, int room, int color) {
        drawScaledText(text, x, y, NeiBadgeScale.fitted(width(text), room), color);
    }

    private static void drawScaledText(String text, int x, int y, float scale, int color) {
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, 300);
        GL11.glScalef(scale, scale, 1);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GuiDraw.drawString(text, 0, 0, color, true);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glPopMatrix();
    }

    /** Text cut to fit {@code width} pixels, with an ellipsis when it was cut. */
    public static String fit(String text, int width) {
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        if (font.getStringWidth(text) <= width) return text;
        String ellipsis = "...";
        return font.trimStringToWidth(text, width - font.getStringWidth(ellipsis)) + ellipsis;
    }

    /**
     * The angle a page opened at {@code openedAt} has turned its 3D picture to: the same start on every opening
     * (NR-10).
     */
    public static float turningYaw(long openedAt) {
        return (START_YAW + (System.currentTimeMillis() - openedAt) / 40L) % 360L;
    }

    public static int width(String text) {
        return Minecraft.getMinecraft().fontRenderer.getStringWidth(text);
    }

    /** Where (0, 0) of the current GL translation sits on screen, in GUI pixels. */
    public static int[] screenOrigin() {
        MATRIX.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, MATRIX);
        return new int[] { Math.round(MATRIX.get(12)), Math.round(MATRIX.get(13)) };
    }

    /** A dashed frame around a slot, for a catalyst (N6). */
    public static void drawDashedFrame(int x, int y, int w, int h, int color) {
        for (int i = 0; i < w; i += 4) {
            GuiDraw.drawRect(x + i, y, Math.min(2, w - i), 1, color);
            GuiDraw.drawRect(x + i, y + h - 1, Math.min(2, w - i), 1, color);
        }
        for (int i = 0; i < h; i += 4) {
            GuiDraw.drawRect(x, y + i, 1, Math.min(2, h - i), color);
            GuiDraw.drawRect(x + w - 1, y + i, 1, Math.min(2, h - i), color);
        }
    }
}
