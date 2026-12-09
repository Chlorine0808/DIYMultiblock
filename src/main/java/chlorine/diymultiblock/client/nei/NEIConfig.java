package chlorine.diymultiblock.client.nei;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import chlorine.diymultiblock.MachineryModule;
import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.api.recipe.core.IModularRecipe;
import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.visitor.StructureValidationVisitor;
import chlorine.diymultiblock.client.nei.base.IRecipeHandlerBase;
import chlorine.diymultiblock.common.init.MachineryBlocks;
import chlorine.diymultiblock.common.init.MachineryItems;
import chlorine.diymultiblock.common.item.ItemMachineBlueprint;
import chlorine.diymultiblock.common.recipe.RecipeLoader;
import chlorine.diymultiblock.structure.CustomStructureRegistry;
import chlorine.diymultiblock.structure.StructureManager;
import chlorine.diymultiblock.structure.StructurePreviewPlan;
import chlorine.diymultiblock.util.Logger;
import chlorine.diymultiblock.util.Mods;
import codechicken.nei.api.API;
import codechicken.nei.api.IConfigureNEI;
import codechicken.nei.event.NEIRegisterHandlerInfosEvent;
import codechicken.nei.recipe.HandlerInfo;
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
        event.registerHandlerInfo(
            new HandlerInfo.Builder(ModularMachineNEIHandler.class.getName(), Reference.MOD_NAME, Reference.MOD_ID)
                .setDisplayStack(getStructureLibTrigger())
                .setHeight(168)
                .setWidth(192)
                .setShiftY(6)
                .build());

        // Register icons for EACH structure (because they use separate IDs in
        // getOverlayIdentifier)
        for (String structureName : CustomStructureRegistry.getRegisteredNames()) {
            String handlerID = NEIHandlerIds.structure(structureName);
            event.registerHandlerInfo(
                new HandlerInfo.Builder(handlerID, Reference.MOD_NAME, Reference.MOD_ID)
                    .setDisplayStack(getStructureLibTrigger())
                    .setHeight(168)
                    .setWidth(192)
                    .setShiftY(6)
                    .build());
        }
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
            if (entry == null || entry.getRecipeGroup() == null
                || !entry.getRecipeGroup()
                    .contains(group))
                continue;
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
     * TODO: Fix catalyst blueprints appear briefly in left tab then disappear.
     * TODO: Enable 'P' button in structure preview (Name is currently null)
     */
    public static void registerStructurePreviews() {
        if (!Mods.BlockRenderer6343.isLoaded()) return;
        if (!FMLCommonHandler.instance()
            .getEffectiveSide()
            .isClient()) return;

        StructureManager manager = StructureManager.getInstance();
        Set<String> sideStructures = StructureValidationVisitor.sideStructureNames(
            manager.getCustomStructureNames()
                .stream()
                .map(manager::getCustomStructure)
                .filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.toList()));
        for (String structureName : CustomStructureRegistry.getRegisteredNames()) {
            IStructureEntry entry = manager.getCustomStructure(structureName);
            if (entry != null && !StructurePreviewPlan.hasOwnPage(entry, sideStructures)) continue;
            ModularMachineNEIHandler handler = new ModularMachineNEIHandler(structureName);
            API.registerUsageHandler(handler);

            String recipeID = handler.getHandlerId();
            ItemStack blueprint = ItemMachineBlueprint
                .createBlueprint(MachineryItems.MACHINE_BLUEPRINT.getItem(), structureName);
            ItemStack controller = new ItemStack(MachineryBlocks.MACHINE_CONTROLLER.getBlock());

            API.addRecipeCatalyst(blueprint, recipeID);
            API.addRecipeCatalyst(controller, recipeID);
        }

        Logger.info(
            "NEIConfig: registered {} structure preview handler(s)",
            CustomStructureRegistry.getRegisteredNames()
                .size());
    }

    private static Set<String> registeredModularGroups = new HashSet<>();

    private void registerModularMachineryRecipes() {
        if (FMLCommonHandler.instance()
            .getEffectiveSide()
            .isServer()) return;
        List<String> groups = new ArrayList<>(MachineryModule.getCachedGroupNames());

        List<IModularRecipe> allRecipes = RecipeLoader.getInstance()
            .getAllRecipes();
        for (IModularRecipe recipe : allRecipes) {
            String group = recipe.getRecipeGroup();
            if (!groups.contains(group)) {
                groups.add(group);
            }
        }

        for (String group : groups) {
            if (registeredModularGroups.contains(group)) continue;
            registeredModularGroups.add(group);

            ModularRecipeNEIHandler handler = new ModularRecipeNEIHandler(group);
            registerHandler(handler);

            ItemStack catalyst = new ItemStack(MachineryBlocks.MACHINE_CONTROLLER.getBlock());
            API.addRecipeCatalyst(catalyst, handler.getRecipeID());
            for (String structureName : CustomStructureRegistry.getRegisteredNames()) {
                IStructureEntry entry = StructureManager.getInstance()
                    .getCustomStructure(structureName);
                if (entry != null && entry.getRecipeGroup() != null
                    && entry.getRecipeGroup()
                        .contains(group)) {
                    ItemStack blueprint = ItemMachineBlueprint
                        .createBlueprint(MachineryItems.MACHINE_BLUEPRINT.getItem(), structureName);
                    API.addRecipeCatalyst(blueprint, handler.getRecipeID());
                }
            }
        }
    }

    public static void reloadModularMachineryRecipes() {
        if (FMLCommonHandler.instance()
            .getEffectiveSide()
            .isServer()) return;
        NeiRecipePage.forgetCaches();
        if (!Mods.BlockRenderer6343.isLoaded()) return;

        List<String> groups = new ArrayList<>(MachineryModule.getCachedGroupNames());
        List<IModularRecipe> allRecipes = RecipeLoader.getInstance()
            .getAllRecipes();

        for (IModularRecipe recipe : allRecipes) {
            String group = recipe.getRecipeGroup();
            if (!groups.contains(group)) {
                groups.add(group);
            }
        }

        for (String group : groups) {
            if (registeredModularGroups.contains(group)) continue;
            registeredModularGroups.add(group);

            ModularRecipeNEIHandler handler = new ModularRecipeNEIHandler(group);
            registerHandler(handler);

            ItemStack catalyst = new ItemStack(MachineryBlocks.MACHINE_CONTROLLER.getBlock());
            API.addRecipeCatalyst(catalyst, handler.getRecipeID());

            try {
                Class<?> guiRecipeClass = Class.forName("codechicken.nei.recipe.GuiRecipe");
                Method method = guiRecipeClass.getMethod("registerHandlerInfo", HandlerInfo.class);
                method.invoke(null, recipeGroupInfo(handler.getRecipeID(), group));
            } catch (Throwable t) {
                Logger.error("Failed to register handler info for group " + group);
                Logger.info("Maybe incompatible NEI version is used");
            }

            for (String structureName : CustomStructureRegistry.getRegisteredNames()) {
                IStructureEntry entry = StructureManager.getInstance()
                    .getCustomStructure(structureName);
                if (entry != null && entry.getRecipeGroup() != null
                    && entry.getRecipeGroup()
                        .contains(group)) {
                    ItemStack blueprint = ItemMachineBlueprint
                        .createBlueprint(MachineryItems.MACHINE_BLUEPRINT.getItem(), structureName);
                    API.addRecipeCatalyst(blueprint, handler.getRecipeID());
                }
            }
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
