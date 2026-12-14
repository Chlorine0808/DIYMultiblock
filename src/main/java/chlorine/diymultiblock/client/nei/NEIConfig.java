package chlorine.diymultiblock.client.nei;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;

import chlorine.diymultiblock.MachineryModule;
import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.api.recipe.core.IModularRecipe;
import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.visitor.StructureValidationVisitor;
import chlorine.diymultiblock.client.nei.base.IRecipeHandlerBase;
import chlorine.diymultiblock.common.init.MachineryBlocks;
import chlorine.diymultiblock.common.recipe.RecipeLoader;
import chlorine.diymultiblock.structure.CustomStructureRegistry;
import chlorine.diymultiblock.structure.StructureManager;
import chlorine.diymultiblock.structure.StructurePreviewPlan;
import chlorine.diymultiblock.util.Logger;
import chlorine.diymultiblock.util.Mods;
import codechicken.nei.ItemList;
import codechicken.nei.api.API;
import codechicken.nei.api.IConfigureNEI;
import codechicken.nei.event.NEIRegisterHandlerInfosEvent;
import codechicken.nei.recipe.GuiRecipeTab;
import codechicken.nei.recipe.HandlerInfo;
import codechicken.nei.recipe.RecipeCatalysts;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * NEI configuration for DIY Multiblock!.
 */
public class NEIConfig implements IConfigureNEI {

    /**
     * Register handler info for Modular Machine NEI tab.
     * This controls the appearance of the recipe tab in NEI.
     */
    @SubscribeEvent
    public void registerHandlerInfo(NEIRegisterHandlerInfosEvent event) {
        // Recipe groups and the structure IO page do not need BlockRenderer6343
        for (String group : MachineryModule.getCachedGroupNames()) {
            event.registerHandlerInfo(recipeGroupInfo(NEIHandlerIds.recipe(group), group));
        }
        event.registerHandlerInfo(structureIoInfo());

        if (!Mods.BlockRenderer6343.isLoaded()) return;

        // Register icon for the generic preview handler
        event.registerHandlerInfo(structureInfo(ModularMachineNEIHandler.class.getName()));

        // Register icons for EACH structure (because they use separate IDs in
        // getOverlayIdentifier)
        for (String structureName : CustomStructureRegistry.getRegisteredNames()) {
            event.registerHandlerInfo(structureInfo(NEIHandlerIds.structure(structureName)));
        }
    }

    private static HandlerInfo structureInfo(String handlerId) {
        return new HandlerInfo.Builder(handlerId, Reference.MOD_NAME, Reference.MOD_ID)
            .setDisplayStack(getStructureLibTrigger())
            .setHeight(168)
            .setWidth(192)
            .setShiftY(6)
            .build();
    }

    /**
     * A recipe group's tab: the icon of the first machine that runs it (N15), several recipes to a
     * page as their heights allow (N13).
     */
    private static HandlerInfo recipeGroupInfo(String handlerId, String group) {
        return new HandlerInfo.Builder(handlerId, Reference.MOD_NAME, Reference.MOD_ID)
            .setDisplayStack(groupIcon(group))
            .setHeight(60)
            .setWidth(166)
            .setMaxRecipesPerPage(16)
            .build();
    }

    private static HandlerInfo structureIoInfo() {
        return new HandlerInfo.Builder(NEIHandlerIds.structureIo(), Reference.MOD_NAME, Reference.MOD_ID)
            .setDisplayStack(new ItemStack(net.minecraft.init.Blocks.brick_block))
            .setHeight(StructureIoNEIHandler.HEIGHT)
            .setWidth(166)
            .build();
    }

    /**
     * The icon of a structure that runs the group (one with its own icon first), else a blueprint, else the controller.
     */
    static ItemStack groupIcon(String group) {
        String first = null;
        for (String structureName : CustomStructureRegistry.getRegisteredNames()) {
            IStructureEntry entry = StructureManager.getInstance()
                .getCustomStructure(structureName);
            if (entry == null || !entry.runsRecipeGroup(group)) continue;
            if (entry.getIcon() != null) return NeiRecipePage.machineIcon(structureName);
            if (first == null) first = structureName;
        }
        if (first != null) return NeiRecipePage.blueprint(first);
        return new ItemStack(MachineryBlocks.MACHINE_CONTROLLER.getBlock());
    }

    @Override
    public void loadConfig() {
        Logger.info("Loading NEIConfig: {}", getName());
        // Structure preview handlers are registered later (after CustomStructureRegistry.registerAll())
        // via registerStructurePreviews() called from DIYMultiblock.postInit()

        // Register Modular Machine Recipes (JSON)
        registerModularMachineryRecipes();
        if (FMLCommonHandler.instance()
            .getEffectiveSide()
            .isClient()) registerHandler(new StructureIoNEIHandler());
    }

    /**
     * Register ModularMachineNEIHandler instances for each known structure.
     * Must be called AFTER CustomStructureRegistry.registerAll() (see DIYMultiblock.postInit).
     *
     * TODO: Enable 'P' button in structure preview (Name is currently null)
     */
    public static void registerStructurePreviews() {
        if (!Mods.BlockRenderer6343.isLoaded()) return;
        if (!FMLCommonHandler.instance()
            .getEffectiveSide()
            .isClient()) return;

        Set<String> pages = structuresWithPages();
        for (String structureName : pages) {
            ModularMachineNEIHandler handler = new ModularMachineNEIHandler(structureName);
            API.registerUsageHandler(handler);
            for (ItemStack catalyst : structureCatalysts(structureName)) {
                API.addRecipeCatalyst(catalyst, handler.getHandlerId());
            }
        }

        Logger.info("NEIConfig: registered {} structure preview handler(s)", pages.size());
    }

    /** The structures that get a preview page of their own: side structures show on their owner's. */
    private static Set<String> structuresWithPages() {
        StructureManager manager = StructureManager.getInstance();
        Set<String> sideStructures = StructureValidationVisitor.sideStructureNames(
            manager.getCustomStructureNames()
                .stream()
                .map(manager::getCustomStructure)
                .filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.toList()));
        Set<String> pages = new LinkedHashSet<>();
        for (String structureName : CustomStructureRegistry.getRegisteredNames()) {
            IStructureEntry entry = manager.getCustomStructure(structureName);
            if (entry != null && !StructurePreviewPlan.hasOwnPage(entry, sideStructures)) continue;
            pages.add(structureName);
        }
        return pages;
    }

    private static List<ItemStack> structureCatalysts(String structureName) {
        List<ItemStack> catalysts = new ArrayList<>();
        catalysts.add(NeiRecipePage.blueprint(structureName));
        catalysts.add(new ItemStack(MachineryBlocks.MACHINE_CONTROLLER.getBlock()));
        return catalysts;
    }

    private static Set<String> registeredModularGroups = new HashSet<>();

    private void registerModularMachineryRecipes() {
        if (FMLCommonHandler.instance()
            .getEffectiveSide()
            .isServer()) return;
        for (String group : groupNames()) {
            if (!registeredModularGroups.add(group)) continue;
            ModularRecipeNEIHandler handler = new ModularRecipeNEIHandler(group);
            registerHandler(handler);
            for (ItemStack catalyst : groupCatalysts(group)) {
                API.addRecipeCatalyst(catalyst, handler.getRecipeID());
            }
        }
    }

    /** The groups scanned before the recipes loaded, then any group only a loaded recipe names. */
    private static List<String> groupNames() {
        List<String> groups = new ArrayList<>(MachineryModule.getCachedGroupNames());
        for (IModularRecipe recipe : RecipeLoader.getInstance()
            .getAllRecipes()) {
            String group = recipe.getRecipeGroup();
            if (!groups.contains(group)) groups.add(group);
        }
        return groups;
    }

    /** The controller, then the blueprint of every structure that runs the group. */
    private static List<ItemStack> groupCatalysts(String group) {
        List<ItemStack> catalysts = new ArrayList<>();
        catalysts.add(new ItemStack(MachineryBlocks.MACHINE_CONTROLLER.getBlock()));
        for (String structureName : CustomStructureRegistry.getRegisteredNames()) {
            IStructureEntry entry = StructureManager.getInstance()
                .getCustomStructure(structureName);
            if (entry != null && entry.runsRecipeGroup(group)) catalysts.add(NeiRecipePage.blueprint(structureName));
        }
        return catalysts;
    }

    /**
     * Brings NEI up to date after /dmb reload. NEI reads its tab icons and catalysts once at
     * start, so each of ours is written over in place; a new group or structure gets its handler.
     */
    public static void reloadModularMachineryRecipes() {
        if (FMLCommonHandler.instance()
            .getEffectiveSide()
            .isServer()) return;
        NeiRecipePage.forgetCaches();
        try {
            refreshRecipeGroups();
            if (Mods.BlockRenderer6343.isLoaded()) refreshStructurePreviews();
            // New structures bring new blueprints into the item list.
            ItemList.loadItems.restart();
        } catch (RuntimeException | LinkageError e) {
            // A different NEI build may lack the fields written above.
            Logger.error("NEIConfig: could not bring NEI up to date after the reload", e);
            EntityPlayer player = Minecraft.getMinecraft().thePlayer;
            if (player != null) player.addChatMessage(
                new ChatComponentTranslation("command.diymultiblock.reload_nei_partial")
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW)));
        }
    }

    private static void refreshRecipeGroups() {
        for (String group : groupNames()) {
            String id = NEIHandlerIds.recipe(group);
            if (registeredModularGroups.add(group)) registerHandler(new ModularRecipeNEIHandler(group));
            GuiRecipeTab.handlerMap.put(id, recipeGroupInfo(id, group));
            RecipeCatalysts.putRecipeCatalysts(id, groupCatalysts(group));
        }
    }

    /** A fresh handler per structure, since each holds the structure definition it was built from. */
    private static void refreshStructurePreviews() {
        Set<String> pages = structuresWithPages();
        ModularMachineNEIHandler.retainOnly(pages);
        for (String structureName : pages) {
            ModularMachineNEIHandler handler = new ModularMachineNEIHandler(structureName);
            // Ignored for a structure NEI already knows; that handler defers to this one.
            API.registerUsageHandler(handler);
            String id = handler.getHandlerId();
            GuiRecipeTab.handlerMap.put(id, structureInfo(id));
            RecipeCatalysts.putRecipeCatalysts(id, structureCatalysts(structureName));
        }
    }

    protected static void registerHandler(IRecipeHandlerBase handler) {
        handler.prepare();
        API.registerRecipeHandler(handler);
        API.registerUsageHandler(handler);
    }

    private static ItemStack getStructureLibTrigger() {
        Item trigger = GameRegistry.findItem("structurelib", "item.structurelib.constructableTrigger");
        if (trigger != null) {
            return new ItemStack(trigger);
        }
        return new ItemStack(MachineryBlocks.MACHINE_CONTROLLER.getBlock());
    }

    @Override
    public String getName() {
        return Reference.MOD_NAME;
    }

    @Override
    public String getVersion() {
        return Reference.VERSION;
    }
}
