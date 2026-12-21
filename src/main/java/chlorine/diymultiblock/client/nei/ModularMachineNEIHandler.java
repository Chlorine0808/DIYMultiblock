package chlorine.diymultiblock.client.nei;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.structurelib.alignment.constructable.IConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;

import blockrenderer6343.client.utils.ConstructableData;
import blockrenderer6343.integration.nei.MultiblockHandler;
import chlorine.diymultiblock.api.modular.IMachineController;
import chlorine.diymultiblock.api.structure.core.BlockMapping;
import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.core.ISymbolMapping;
import chlorine.diymultiblock.api.structure.core.TierStructureRef;
import chlorine.diymultiblock.common.init.MachineryBlocks;
import chlorine.diymultiblock.common.item.ItemMachineBlueprint;
import chlorine.diymultiblock.structure.CustomStructureRegistry;
import chlorine.diymultiblock.structure.StructureManager;
import chlorine.diymultiblock.structure.StructurePreviewPlan;
import codechicken.lib.gui.GuiDraw;
import codechicken.nei.recipe.TemplateRecipeHandler;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectSet;
import it.unimi.dsi.fastutil.objects.ObjectSets;

/**
 * NEI handler for a single ModularMachine structure preview.
 * Each structure gets its own handler instance and tab in NEI.
 * Only shows on Usage lookup (not Recipe lookup for controller).
 * TODO: Fix blueprints appear briefly in left tab
 * The loadTransferRects implementation might need adjustment for proper NEI
 * integration.
 */
public class ModularMachineNEIHandler extends MultiblockHandler {

    // Each handler has its own GuiHandler instance to avoid state conflicts
    private final ModularMachineGuiHandler guiHandler;

    // Static map to track instances for cross-handler communication
    private static final Map<String, ModularMachineNEIHandler> INSTANCES = new HashMap<>();

    // The specific structure this handler displays
    private final String structureName;
    private final CustomStructureConstructable constructable;

    // Cached set of blocks used in this structure (for Usage lookup)
    private Set<Block> componentBlocks;

    /**
     * Create a handler for a specific structure.
     */
    public ModularMachineNEIHandler(String structureName) {
        super(new ModularMachineGuiHandler());
        this.guiHandler = (ModularMachineGuiHandler) super.getGuiHandler();
        this.structureName = structureName;

        IStructureDefinition<IMachineController> def = CustomStructureRegistry.getDefinition(structureName);
        IStructureEntry entry = StructureManager.getInstance()
            .getCustomStructure(structureName);
        int[] offset = CustomStructureRegistry
            .displayOffset(structureName, entry != null ? entry.getControllerOffset() : null, new int[] { 0, 0, 0 });

        this.constructable = new CustomStructureConstructable(structureName, def, offset);
        this.guiHandler.setCurrentStructure(this.constructable);
        if (entry != null) registerSliders(constructable, entry);

        // Component blocks will be lazily initialized on first access
        this.componentBlocks = null;

        INSTANCES.put(structureName, this);
    }

    /**
     * Gives the page a blueprint-tier slider sized to the tiered blocks and one slider per
     * StructurePreviewPlan channel (repeat count, side-structure tiers).
     */
    private static void registerSliders(CustomStructureConstructable constructable, IStructureEntry entry) {
        ConstructableData data = new ConstructableData();
        int blockTiers = StructurePreviewPlan.maxBlockTier(entry);
        if (blockTiers > 1) data.setMaxTier(blockTiers, Collections.emptySet());
        for (Map.Entry<String, Integer> channel : StructurePreviewPlan.channels(entry)
            .entrySet()) {
            data.setMaxTier(channel.getValue(), Collections.singleton(channel.getKey()));
        }
        if (!data.hasData()) return;
        Object2ObjectMap<IConstructable, ConstructableData> map = new Object2ObjectOpenHashMap<>();
        map.put(constructable, data);
        ConstructableData.addConstructableData(map);
    }

    public static ModularMachineNEIHandler getInstance(String structureName) {
        return INSTANCES.get(structureName);
    }

    /** Drops the handlers of structures a reload took away, so their old pages stop answering. */
    static void retainOnly(Set<String> structureNames) {
        INSTANCES.keySet()
            .retainAll(structureNames);
    }

    public CustomStructureConstructable getConstructable() {
        return constructable;
    }

    /**
     * Private constructor for newInstance().
     */
    private ModularMachineNEIHandler(String structureName, ModularMachineGuiHandler guiHandler,
        CustomStructureConstructable constructable, Set<Block> componentBlocks) {
        super(guiHandler);
        this.guiHandler = guiHandler;
        this.structureName = structureName;
        this.constructable = constructable;
        this.componentBlocks = componentBlocks;
        this.guiHandler.setCurrentStructure(this.constructable);
    }

    /**
     * Build the set of blocks used in this structure.
     */
    private Set<Block> buildComponentBlockSet() {
        Set<Block> blocks = new HashSet<>();
        IStructureEntry entry = StructureManager.getInstance()
            .getCustomStructure(structureName);
        if (entry != null && entry.getMappings() != null) {
            for (ISymbolMapping value : entry.getMappings()
                .values()) {
                extractBlocksFromMapping(value, blocks);
            }
        }
        // Side structures have no page of their own, so their blocks lead here.
        if (entry != null && entry.getTierStructures() != null) {
            for (TierStructureRef ref : entry.getTierStructures()) {
                IStructureEntry side = StructureManager.getInstance()
                    .getCustomStructure(ref.getStructureName());
                if (side == null || side.getMappings() == null) continue;
                for (ISymbolMapping value : side.getMappings()
                    .values()) {
                    extractBlocksFromMapping(value, blocks);
                }
            }
        }
        // Always include the controller block
        blocks.add(MachineryBlocks.MACHINE_CONTROLLER.getBlock());
        return blocks;
    }

    /**
     * Get component blocks with lazy initialization.
     */
    private Set<Block> getComponentBlocks() {
        if (componentBlocks == null) {
            componentBlocks = buildComponentBlockSet();
        }
        return componentBlocks;
    }

    /**
     * Extract block IDs from a mapping value.
     */
    private void extractBlocksFromMapping(ISymbolMapping value, Set<Block> blocks) {
        if (value instanceof BlockMapping mapping) {
            // Single block
            if (mapping.getBlockId() != null) {
                addBlockFromId(mapping.getBlockId(), blocks);
            }
            // Multiple blocks
            if (mapping.getBlockIds() != null) {
                for (String entryId : mapping.getBlockIds()) {
                    if (entryId != null) {
                        addBlockFromId(entryId, blocks);
                    }
                }
            }
        }
    }

    /**
     * Parse a block ID string and add the block to the set.
     */
    private void addBlockFromId(String blockId, Set<Block> blocks) {
        if (blockId == null || blockId.isEmpty()) return;

        // Remove meta suffix (:* or :0 etc)
        String cleanId = blockId;
        int lastColon = blockId.lastIndexOf(':');
        if (lastColon > 0) {
            String suffix = blockId.substring(lastColon + 1);
            if (suffix.equals("*") || suffix.matches("\\d+")) {
                cleanId = blockId.substring(0, lastColon);
            }
        }

        Block block = Block.getBlockFromName(cleanId);
        if (block != null) {
            blocks.add(block);
        }
    }

    @Override
    public @NotNull ModularMachineGuiHandler getGuiHandler() {
        return guiHandler;
    }

    @Override
    public @NotNull ItemStack getConstructableStack(IConstructable multiblock) {
        return new ItemStack(MachineryBlocks.MACHINE_CONTROLLER.getBlock());
    }

    /**
     * Override loadCraftingRecipes to NOT respond to any Recipe lookups.
     * Structure preview should only show on Usage (U key)
     */
    @Override
    public void loadCraftingRecipes(ItemStack result) {
        // Do nothing - structure preview only shows on Usage (U key)
        // Recipe lookup (R key) should not show structure preview
    }

    /**
     * Override loadUsageRecipes to respond to controller, blueprints, and component
     * blocks.
     */
    @Override
    public void loadUsageRecipes(ItemStack ingredient) {
        if (ingredient == null || ingredient.getItem() == null) {
            return;
        }

        // A structure removed by a reload keeps its handler in NEI, which cannot unregister one.
        if (!INSTANCES.containsKey(structureName)) return;
        ObjectSet<IConstructable> multiblocks = tryLoadingMultiblocks(ingredient);
        if (!multiblocks.isEmpty()) {
            // Call parent's loadUsageRecipes which properly sets lastStack
            super.loadUsageRecipes(ingredient);
        }
    }

    /** Answers to its own id too, so a recipe's machine icon opens this page alone. */
    @Override
    public void loadUsageRecipes(String inputId, Object... ingredients) {
        if (getOverlayIdentifier().equals(inputId)) {
            loadUsageRecipes(NeiRecipePage.blueprint(structureName));
            return;
        }
        super.loadUsageRecipes(inputId, ingredients);
    }

    @Override
    protected @NotNull ObjectSet<IConstructable> tryLoadingMultiblocks(ItemStack candidate) {
        if (candidate == null || candidate.getItem() == null) {
            return ObjectSets.emptySet();
        }

        // Check if it's the Machine Controller block
        Item controllerItem = Item.getItemFromBlock(MachineryBlocks.MACHINE_CONTROLLER.getBlock());
        if (candidate.getItem() == controllerItem) {
            ObjectSet<IConstructable> result = new ObjectOpenHashSet<>();
            result.add(constructable);
            return result;
        }

        // Check if it's a Blueprint item matching this structure
        if (candidate.getItem() instanceof ItemMachineBlueprint) {
            String blueprintStructure = ItemMachineBlueprint.getStructureName(candidate);
            if (structureName.equals(blueprintStructure)) {
                ObjectSet<IConstructable> result = new ObjectOpenHashSet<>();
                result.add(constructable);
                return result;
            }
        }

        // Check if it's a component block of this structure
        if (candidate.getItem() instanceof ItemBlock) {
            Block block = ((ItemBlock) candidate.getItem()).field_150939_a;
            if (getComponentBlocks().contains(block)) {
                ObjectSet<IConstructable> result = new ObjectOpenHashSet<>();
                result.add(constructable);
                return result;
            }
        }

        return ObjectSets.emptySet();
    }

    @Override
    public void drawBackground(int recipe) {
        guiHandler.setCurrentStructure(constructable);
        if (guiHandler.getLastRenderingController() != constructable) {
            oldRecipe = -1;
        }
        super.drawBackground(recipe);
    }

    /** Room for the title between NEI's page arrows. */
    private static final int TITLE_WIDTH = 130;

    /** Width the lines wrap at, clear of the candidate slots on the right. */
    private static final int LINE_WIDTH = 145;

    /** The repeat range and the side-structure tiers, written over the top of the preview. */
    @Override
    public void drawExtras(int recipe) {
        super.drawExtras(recipe);
        IStructureEntry entry = StructureManager.getInstance()
            .getCustomStructure(structureName);
        if (entry == null) return;
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        int y = 2;
        for (String line : StructurePreviewPlan.lines(entry)) {
            for (Object wrapped : font.listFormattedStringToWidth(line, LINE_WIDTH)) {
                GuiDraw.drawString((String) wrapped, 2, y, 0xFFFFFF, true);
                y += font.FONT_HEIGHT;
            }
        }
    }

    @Override
    public TemplateRecipeHandler newInstance() {
        // NEI keeps the handler it was first given; after a reload the newest one holds the definition.
        ModularMachineNEIHandler latest = INSTANCES.getOrDefault(structureName, this);
        return new ModularMachineNEIHandler(
            structureName,
            new ModularMachineGuiHandler(),
            latest.constructable,
            latest.getComponentBlocks());
    }

    /** The display name, cut to fit between the page arrows, so the page says which machine it shows (MR1). */
    @Override
    public String getRecipeName() {
        return NeiIcons.fit(getRecipeTabName(), TITLE_WIDTH);
    }

    @Override
    public String getRecipeTabName() {
        IStructureEntry entry = StructureManager.getInstance()
            .getCustomStructure(structureName);
        return entry != null && entry.getDisplayName() != null ? entry.getDisplayName() : structureName;
    }

    @Override
    public String getHandlerId() {
        return getOverlayIdentifier();
    }

    /**
     * Override to use structure name as the unique handler ID.
     * This is critical for catalyst registration.
     */
    @Override
    public String getOverlayIdentifier() {
        return NEIHandlerIds.structure(structureName);
    }

    @Override
    public String getGuiTexture() {
        return "blockrenderer6343:textures/void.png";
    }

    public String getStructureName() {
        return structureName;
    }

    /**
     * Required for NEI catalyst registration to work.
     */
    @Override
    public void loadTransferRects() {
        // This method is required for NEI to properly link catalysts to this handler.
        // We don't need transfer rectangles for structure preview, but the method must
        // exist.
    }
}
