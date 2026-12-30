package chlorine.diymultiblock.client.icons;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.google.gson.JsonObject;

import chlorine.diymultiblock.common.dump.DumpFormat;
import chlorine.diymultiblock.common.dump.DumpWriter;
import chlorine.diymultiblock.common.dump.IconAtlas;
import chlorine.diymultiblock.common.dump.IconJob;
import chlorine.diymultiblock.common.dump.ItemBlockDump;
import chlorine.diymultiblock.common.dump.RegistryDump;
import chlorine.diymultiblock.util.LangHelpers;
import chlorine.diymultiblock.util.Logger;
import chlorine.diymultiblock.util.ShownPath;
import cpw.mods.fml.client.FMLClientHandler;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Renders every item stack's inventory icon, and the icons of fluids, gases and aspects, into icons.png,
 * a few dozen per client tick.
 * Registers itself on the FML bus only while a dump runs.
 */
@SideOnly(Side.CLIENT)
public final class IconDumper {

    private static IconDumper running;

    private final Minecraft mc = Minecraft.getMinecraft();
    private final List<IconTarget> targets;
    private final IconJob job;
    private final BufferedImage atlas;
    private final Framebuffer buffer;
    private final RenderItem renderItem = new RenderItem();
    private final ByteBuffer pixels = BufferUtils.createByteBuffer(IconAtlas.SIZE * IconAtlas.SIZE * 4);

    private IconDumper(List<IconTarget> targets) {
        this.targets = targets;
        this.job = new IconJob(targets.size());
        this.atlas = new BufferedImage(
            IconAtlas.COLUMNS * IconAtlas.SIZE,
            Math.max(1, IconAtlas.rows(targets.size())) * IconAtlas.SIZE,
            BufferedImage.TYPE_INT_ARGB);
        this.buffer = new Framebuffer(IconAtlas.SIZE, IconAtlas.SIZE, true);
    }

    /** Must be called on the client thread. */
    public static void start() {
        if (running != null) {
            say("command.diymultiblock.dump_icons_busy");
            return;
        }
        if (!OpenGlHelper.isFramebufferEnabled()) {
            say("command.diymultiblock.dump_icons_no_fbo");
            return;
        }
        List<IconTarget> targets = new ArrayList<>();
        for (Map.Entry<String, ItemStack> e : ItemBlockDump.allStacks()) {
            final ItemStack stack = e.getValue();
            targets.add(new IconTarget(IconAtlas.id(e.getKey(), stack.getItemDamage()), () -> running.drawItem(stack)));
        }
        targets.addAll(FlatIcons.all());
        running = new IconDumper(targets);
        say("command.diymultiblock.dump_icons_start", running.job.total());
        FMLCommonHandler.instance()
            .bus()
            .register(running);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        try {
            renderBatch();
            int milestone = job.pollMilestone();
            if (milestone >= 0) {
                say("command.diymultiblock.dump_icons_progress", milestone, job.processed(), job.total());
            }
            if (job.finished()) finish();
        } catch (Throwable t) {
            Logger.error("Icon dump aborted", t);
            String io = ShownPath.ioNote(t, ShownPath.of(RegistryDump.dumpDir()));
            say("command.diymultiblock.dump_icons_error", io != null ? io : String.valueOf(t));
            stop();
        }
    }

    private void renderBatch() {
        long started = System.nanoTime();
        for (int done = 0; job.wantsMore(done, System.nanoTime() - started); done++) {
            IconTarget target = targets.get(job.processed());
            String id = target.id;
            try {
                int[] argb = renderOne(target.draw);
                // Nothing drawn is no icon; a blank cell would hide that from the editor.
                if (blank(argb)) throw new IllegalStateException("drew nothing");
                int cell = job.success(id);
                atlas.setRGB(
                    IconAtlas.x(cell),
                    IconAtlas.y(cell),
                    IconAtlas.SIZE,
                    IconAtlas.SIZE,
                    argb,
                    0,
                    IconAtlas.SIZE);
            } catch (Throwable t) {
                Logger.warn("Icon dump skipped " + id + ": " + t);
                job.fail(id);
            }
        }
    }

    /** Draws one icon into the off-screen buffer and reads it back as straight-alpha ARGB. */
    private int[] renderOne(Runnable draw) {
        buffer.bindFramebuffer(true);
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPushMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        try {
            GL11.glClearColor(0f, 0f, 0f, 0f);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glLoadIdentity();
            // 16 GUI pixels over 32 buffer pixels: scale 2.
            GL11.glOrtho(0.0, 16.0, 16.0, 0.0, 1000.0, 3000.0);
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glLoadIdentity();
            GL11.glTranslatef(0f, 0f, -2000f);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            OpenGlHelper
                .glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
            RenderHelper.enableGUIStandardItemLighting();
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            draw.run();
            GL11.glFlush();
            pixels.clear();
            GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
            GL11.glReadPixels(0, 0, IconAtlas.SIZE, IconAtlas.SIZE, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
            return toArgb(pixels);
        } finally {
            RenderHelper.disableStandardItemLighting();
            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
            mc.getFramebuffer()
                .bindFramebuffer(true);
        }
    }

    private void drawItem(ItemStack stack) {
        FontRenderer font = stack.getItem()
            .getFontRenderer(stack);
        if (font == null) font = mc.fontRenderer;
        renderItem.renderItemAndEffectIntoGUI(font, mc.getTextureManager(), stack, 0, 0);
    }

    private static boolean blank(int[] argb) {
        for (int p : argb) if ((p >>> 24) != 0) return false;
        return true;
    }

    /** Flips GL's bottom-up rows and undoes the alpha premultiplication of the blend. */
    private static int[] toArgb(ByteBuffer rgba) {
        int size = IconAtlas.SIZE;
        int[] argb = new int[size * size];
        for (int row = 0; row < size; row++) {
            int dstRow = size - 1 - row;
            for (int col = 0; col < size; col++) {
                int at = (row * size + col) * 4;
                int r = rgba.get(at) & 0xFF;
                int g = rgba.get(at + 1) & 0xFF;
                int b = rgba.get(at + 2) & 0xFF;
                int a = rgba.get(at + 3) & 0xFF;
                if (a > 0 && a < 255) {
                    r = Math.min(255, r * 255 / a);
                    g = Math.min(255, g * 255 / a);
                    b = Math.min(255, b * 255 / a);
                }
                argb[dstRow * size + col] = (a << 24) | (r << 16) | (g << 8) | b;
            }
        }
        return argb;
    }

    /**
     * Writes icons.png on its own thread: encoding the atlas took 2.5 seconds for 11,831 icons
     * (measured 2026-12-07) and froze the game while the client thread did it.
     */
    private void finish() {
        stopRendering();
        File dir = RegistryDump.dumpDir();
        BufferedImage used = atlas
            .getSubimage(0, 0, atlas.getWidth(), Math.max(1, IconAtlas.rows(job.rendered())) * IconAtlas.SIZE);
        JsonObject json = job.toJson(DumpFormat.timestamp(new Date()));
        String shownDir = ShownPath.of(dir);
        Thread writer = new Thread(() -> {
            try {
                if (!dir.isDirectory() && !dir.mkdirs())
                    throw new java.io.IOException("cannot create " + dir.getName());
                ImageIO.write(used, "png", new File(dir, "icons.png"));
                DumpWriter.write(dir, "icons.json", json);
                onClientThread(
                    () -> say("command.diymultiblock.dump_icons_done", job.rendered(), job.failed(), shownDir));
            } catch (Throwable t) {
                Logger.error("Icon dump could not be written", t);
                String io = ShownPath.ioNote(t, shownDir);
                onClientThread(
                    () -> say("command.diymultiblock.dump_icons_error", io != null ? io : String.valueOf(t)));
            } finally {
                onClientThread(() -> running = null);
            }
        }, "DIY Multiblock icon writer");
        writer.start();
    }

    private void stop() {
        stopRendering();
        running = null;
    }

    private void stopRendering() {
        FMLCommonHandler.instance()
            .bus()
            .unregister(this);
        buffer.deleteFramebuffer();
        mc.getFramebuffer()
            .bindFramebuffer(true);
    }

    private static void onClientThread(Runnable task) {
        Minecraft.getMinecraft()
            .func_152344_a(task);
    }

    private static void say(String key, Object... params) {
        Minecraft mc = FMLClientHandler.instance()
            .getClient();
        if (mc.thePlayer != null) {
            mc.thePlayer.addChatMessage(new ChatComponentText(LangHelpers.localize(key, params)));
        }
    }
}
