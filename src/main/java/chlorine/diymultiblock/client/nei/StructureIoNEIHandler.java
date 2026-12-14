package chlorine.diymultiblock.client.nei;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import chlorine.diymultiblock.client.nei.base.RecipeHandlerBase;
import chlorine.diymultiblock.client.nei.modular.layout.LayoutPartStructure;
import chlorine.diymultiblock.structure.BlockResolver;
import chlorine.diymultiblock.structure.pattern.StructurePattern;
import chlorine.diymultiblock.structure.pattern.StructurePatternLoader;
import chlorine.diymultiblock.util.Mods;
import codechicken.lib.gui.GuiDraw;
import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.TemplateRecipeHandler;

/** One page per structure IO pattern: a turning 3D picture and the blocks it uses (N11). */
public class StructureIoNEIHandler extends RecipeHandlerBase {

    public static final int HEIGHT = 150;
    private static final int PICTURE_TOP = 12;
    private static final int PICTURE_HEIGHT = 96;
    private static final int MAX_BLOCK_SLOTS = 9;

    @Override
    public TemplateRecipeHandler newInstance() {
        return new StructureIoNEIHandler();
    }

    @Override
    public String getRecipeID() {
        return NEIHandlerIds.structureIo();
    }

    @Override
    public String getHandlerId() {
        return getRecipeID();
    }

    @Override
    public String getOverlayIdentifier() {
        return getRecipeID();
    }

    @Override
    public String getRecipeName() {
        return StatCollector.translateToLocal("diymultiblock.nei.structure_io.title");
    }

    @Override
    public String getGuiTexture() {
        return "blockrenderer6343:textures/void.png";
    }

    @Override
    public void loadTransferRects() {}

    @Override
    public int getRecipeHeight(int recipe) {
        return HEIGHT;
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results) {
        if (!outputId.equals(getRecipeID())) return;
        if (results.length > 0 && results[0] instanceof String name) {
            if (StructurePatternLoader.getInstance()
                .get(name) != null) arecipes.add(new CachedPattern(name));
            return;
        }
        List<String> names = new ArrayList<>(
            StructurePatternLoader.getInstance()
                .getNames());
        Collections.sort(names);
        for (String name : names) arecipes.add(new CachedPattern(name));
    }

    @Override
    public void loadCraftingRecipes(ItemStack result) {}

    @Override
    public void loadUsageRecipes(ItemStack ingredient) {}

    @Override
    public void drawBackground(int recipe) {
        CachedPattern pattern = (CachedPattern) arecipes.get(recipe);
        GuiDraw.drawRect(2, PICTURE_TOP, 162, PICTURE_HEIGHT, 0xFF2B2B33);
        boolean drawn = false;
        if (Mods.BlockRenderer6343.isLoaded()) {
            int[] origin = NeiIcons.screenOrigin();
            float yaw = NeiIcons.turningYaw(pattern.openedAt);
            drawn = NeiStructurePicture
                .draw(pattern.name, origin[0] + 2, origin[1] + PICTURE_TOP, 162, PICTURE_HEIGHT, yaw);
        }
        if (!drawn) {
            GuiDraw.drawStringC(
                StatCollector.translateToLocal(noPictureKey(pattern)),
                83,
                PICTURE_TOP + PICTURE_HEIGHT / 2 - 4,
                0xAAAAAA,
                false);
        }
        for (PositionedStack stack : pattern.blocks) drawItemSlot(stack.relx - 1, stack.rely - 1);
    }

    /** Why there is no picture: the mod is missing, or the pattern places nothing but air (NR-18). */
    private static String noPictureKey(CachedPattern pattern) {
        if (!Mods.BlockRenderer6343.isLoaded()) return "diymultiblock.nei.structure_io.no_picture";
        return pattern.cleared > 0 ? "diymultiblock.nei.structure_io.only_air" : "diymultiblock.nei.structure_io.empty";
    }

    @Override
    public void drawForeground(int recipe) {
        CachedPattern pattern = (CachedPattern) arecipes.get(recipe);
        GuiDraw.drawString(NeiIcons.fit(LayoutPartStructure.shownName(pattern.name), 160), 2, 2, 0x222222, false);
        GuiDraw.drawString(pattern.summary, 2, PICTURE_TOP + PICTURE_HEIGHT + 2, 0x444444, false);
    }

    public class CachedPattern extends CachedBaseRecipe {

        final String name;
        final String summary;
        final int cleared;
        final long openedAt = System.currentTimeMillis();
        final List<PositionedStack> blocks = new ArrayList<>();

        CachedPattern(String name) {
            this.name = name;
            StructurePattern pattern = StructurePatternLoader.getInstance()
                .get(name);
            List<StructurePattern.PreviewBlock> cells = pattern.previewBlocks();
            int[] min = { Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE };
            int[] max = { Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE };
            Map<String, Integer> counts = new LinkedHashMap<>();
            for (StructurePattern.PreviewBlock cell : cells) {
                min[0] = Math.min(min[0], cell.x);
                min[1] = Math.min(min[1], cell.y);
                min[2] = Math.min(min[2], cell.z);
                max[0] = Math.max(max[0], cell.x);
                max[1] = Math.max(max[1], cell.y);
                max[2] = Math.max(max[2], cell.z);
                counts.merge(cell.blockId, 1, Integer::sum);
            }
            this.cleared = pattern.clearedCells();
            this.summary = cells.isEmpty()
                ? cleared > 0
                    ? StatCollector.translateToLocalFormatted("diymultiblock.nei.structure_io.summary_air", cleared)
                    : ""
                : StatCollector.translateToLocalFormatted(
                    "diymultiblock.nei.structure_io.summary",
                    max[0] - min[0] + 1,
                    max[1] - min[1] + 1,
                    max[2] - min[2] + 1,
                    cells.size());
            int x = 2;
            for (Map.Entry<String, Integer> count : counts.entrySet()) {
                if (blocks.size() >= MAX_BLOCK_SLOTS) break;
                BlockResolver.ResolvedBlock resolved = BlockResolver.resolve(count.getKey());
                Item item = resolved == null || resolved.block == null ? null : Item.getItemFromBlock(resolved.block);
                if (item == null) continue;
                ItemStack stack = new ItemStack(item, count.getValue(), Math.max(0, resolved.meta));
                blocks.add(new PositionedStack(stack, x + 1, HEIGHT - 20));
                x += 18;
            }
        }

        @Override
        public List<PositionedStack> getIngredients() {
            return blocks;
        }

        @Override
        public PositionedStack getResult() {
            return null;
        }
    }
}
