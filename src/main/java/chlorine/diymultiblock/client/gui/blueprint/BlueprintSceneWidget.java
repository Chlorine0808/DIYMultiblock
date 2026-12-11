package chlorine.diymultiblock.client.gui.blueprint;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.client.MinecraftForgeClient;

import org.jetbrains.annotations.NotNull;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.glu.GLU;

import com.cleanroommc.modularui.api.UpOrDown;
import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.utils.fakeworld.Camera;
import com.cleanroommc.modularui.utils.fakeworld.RenderWorld;
import com.cleanroommc.modularui.widget.Widget;
import com.gtnewhorizon.gtnhlib.blockpos.BlockPos;

/**
 * Draws the blueprint's form straight into the widget's part of the screen: drag to turn, scroll to
 * zoom. ModularUI's SchemaWidget draws through a framebuffer that shows nothing on 1.7.10 (its own
 * javadoc says so), which left the build GUI's 3D view empty (BG1).
 */
final class BlueprintSceneWidget extends Widget<BlueprintSceneWidget> implements Interactable {

    private static final float MIN_PITCH = -1.5f;
    private static final float MAX_PITCH = 1.5f;

    private final ReplaceableSchema schema;
    private final RenderWorld renderWorld;
    private final Camera camera = new Camera();
    private final FloatBuffer modelview = BufferUtils.createFloatBuffer(16);
    private final FloatBuffer projection = BufferUtils.createFloatBuffer(16);
    private final IntBuffer viewport = BufferUtils.createIntBuffer(16);
    private final FloatBuffer corner = BufferUtils.createFloatBuffer(3);
    private float distance = 10;
    private int fittedExtent;
    private float yaw = 0.8f;
    private float pitch = 0.6f;
    private int lastMouseX;
    private int lastMouseY;

    BlueprintSceneWidget(ReplaceableSchema schema) {
        this.schema = schema;
        this.renderWorld = new RenderWorld(schema);
    }

    /**
     * Moves the camera back far enough to see a form this many blocks across. A new value of the same
     * size keeps the player's zoom.
     */
    void fit(int extent) {
        if (extent == fittedExtent) return;
        fittedExtent = extent;
        distance = Math.max(4f, extent * 1.7f + 2f);
    }

    @Override
    public void draw(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme) {
        Vector3d f = schema.getFocus();
        camera.setLookAtAndAngle((float) f.x + 0.5f, (float) f.y + 0.5f, (float) f.z + 0.5f, distance, yaw, pitch);
        int[] window = windowRect(getArea().width, getArea().height);
        if (window == null) return;
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPushMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        try {
            setUp(window);
            renderBlocks();
        } finally {
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    /** The widget's rectangle in window pixels, {left, bottom, width, height}, from the GUI's own transform. */
    private int[] windowRect(int width, int height) {
        modelview.clear();
        projection.clear();
        viewport.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, modelview);
        GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, projection);
        GL11.glGetInteger(GL11.GL_VIEWPORT, viewport);
        float[] a = project(0, 0);
        float[] b = project(width, height);
        int left = Math.round(Math.min(a[0], b[0]));
        int bottom = Math.round(Math.min(a[1], b[1]));
        int w = Math.round(Math.abs(b[0] - a[0]));
        int h = Math.round(Math.abs(b[1] - a[1]));
        return w <= 0 || h <= 0 ? null : new int[] { left, bottom, w, h };
    }

    private float[] project(float x, float y) {
        corner.clear();
        GLU.gluProject(x, y, 0, modelview, projection, viewport, corner);
        return new float[] { corner.get(0), corner.get(1) };
    }

    private void setUp(int[] window) {
        GL11.glViewport(window[0], window[1], window[2], window[3]);
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(window[0], window[1], window[2], window[3]);
        GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);

        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glLoadIdentity();
        GLU.gluPerspective(60f, window[2] / (float) window[3], 0.1f, 1000f);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glLoadIdentity();
        Vector3f eye = camera.getPos();
        Vector3f at = camera.getLookAt();
        GLU.gluLookAt(eye.x, eye.y, eye.z, at.x, at.y, at.z, 0, 1, 0);

        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1f);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glShadeModel(GL11.GL_SMOOTH);
        GL11.glColor4f(1, 1, 1, 1);
        Minecraft mc = Minecraft.getMinecraft();
        mc.entityRenderer.disableLightmap(0);
        mc.getTextureManager()
            .bindTexture(TextureMap.locationBlocksTexture);
    }

    private void renderBlocks() {
        int oldPass = MinecraftForgeClient.getRenderPass();
        RenderBlocks renderer = new RenderBlocks(renderWorld);
        try {
            for (int pass = 0; pass < 2; pass++) {
                if (pass == 0) {
                    GL11.glDisable(GL11.GL_BLEND);
                    GL11.glDepthMask(true);
                } else {
                    GL11.glEnable(GL11.GL_BLEND);
                    GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                    GL11.glDepthMask(false);
                }
                ForgeHooksClient.setRenderPass(pass);
                Tessellator tessellator = Tessellator.instance;
                tessellator.startDrawingQuads();
                tessellator.setTranslation(0, 0, 0);
                int renderPass = pass;
                schema.forEach(pair -> {
                    BlockPos pos = pair.getKey();
                    Block block = pair.getValue()
                        .getBlock();
                    if (!block.canRenderInPass(renderPass)) return;
                    try {
                        renderer.renderBlockByRenderType(block, pos.getX(), pos.getY(), pos.getZ());
                    } catch (RuntimeException e) {
                        // A block whose renderer needs a real world is left out of the picture.
                    }
                });
                tessellator.draw();
            }
        } finally {
            ForgeHooksClient.setRenderPass(oldPass);
        }
    }

    @Override
    public @NotNull Result onMousePressed(int mouseButton) {
        lastMouseX = getContext().getAbsMouseX();
        lastMouseY = getContext().getAbsMouseY();
        return Result.SUCCESS;
    }

    @Override
    public void onMouseDrag(int mouseButton, long timeSinceClick) {
        int x = getContext().getAbsMouseX();
        int y = getContext().getAbsMouseY();
        if (mouseButton == 0) {
            yaw += (x - lastMouseX) * 0.03f;
            pitch = Math.max(MIN_PITCH, Math.min(MAX_PITCH, pitch + (y - lastMouseY) * 0.03f));
        }
        lastMouseX = x;
        lastMouseY = y;
    }

    @Override
    public boolean onMouseScroll(UpOrDown scrollDirection, int amount) {
        float step = Math.max(1f, distance * 0.1f);
        distance = Math.max(2f, Math.min(200f, distance - scrollDirection.modifier * step));
        return true;
    }
}
