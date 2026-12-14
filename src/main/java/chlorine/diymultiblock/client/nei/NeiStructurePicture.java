package chlorine.diymultiblock.client.nei;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

import blockrenderer6343.client.renderer.ImmediateWorldSceneRenderer;
import blockrenderer6343.client.world.TrackedDummyWorld;
import chlorine.diymultiblock.structure.BlockResolver;
import chlorine.diymultiblock.structure.pattern.StructurePattern;
import chlorine.diymultiblock.structure.pattern.StructurePatternLoader;

/**
 * A structure IO pattern drawn in 3D from above at an angle (N11), with BlockRenderer6343's
 * scene renderer. Only touch this class when that mod is loaded.
 */
public final class NeiStructurePicture {

    private static final Map<String, ImmediateWorldSceneRenderer> SCENES = new HashMap<>();

    private NeiStructurePicture() {}

    /** Forgets the built scenes, so a reload draws the new patterns. */
    public static void clear() {
        SCENES.clear();
    }

    /**
     * Draws the pattern into a screen rectangle given in GUI pixels.
     *
     * @return false when there is nothing to draw, so the caller can fall back to an icon
     */
    public static boolean draw(String patternName, int screenX, int screenY, int width, int height, float yawDegrees) {
        ImmediateWorldSceneRenderer scene = SCENES.computeIfAbsent(patternName, NeiStructurePicture::build);
        if (scene == null) return false;

        TrackedDummyWorld world = scene.world;
        Vector3f size = world.getSize();
        Vector3f min = world.getMinPos();
        Vector3f center = new Vector3f(min.x + size.x / 2, min.y + size.y / 2, min.z + size.z / 2);
        float span = Math.max(size.x, Math.max(size.y, size.z));
        scene.setCameraLookAt(center, Math.max(3, span * 1.9), Math.toRadians(yawDegrees), Math.toRadians(32));
        scene.render(screenX, screenY, width, height, -1, -1);
        GL11.glColor4f(1, 1, 1, 1);
        return true;
    }

    private static ImmediateWorldSceneRenderer build(String patternName) {
        StructurePattern pattern = StructurePatternLoader.getInstance()
            .get(patternName);
        if (pattern == null) return null;
        List<StructurePattern.PreviewBlock> blocks = pattern.previewBlocks();
        TrackedDummyWorld world = new TrackedDummyWorld();
        int placed = 0;
        for (StructurePattern.PreviewBlock block : blocks) {
            BlockResolver.ResolvedBlock resolved = BlockResolver.resolve(block.blockId);
            if (resolved == null || resolved.block == null || resolved.isAir) continue;
            // Lifted clear of y = 0: a cell under the anchor has a negative offset
            world.setBlock(block.x, block.y + 64, block.z, resolved.block, Math.max(0, resolved.meta), 0);
            placed++;
        }
        if (placed == 0) return null;
        ImmediateWorldSceneRenderer scene = new ImmediateWorldSceneRenderer(world);
        scene.setRenderAllBlocks();
        return scene;
    }
}
