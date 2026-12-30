package chlorine.diymultiblock.client.nei;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import chlorine.diymultiblock.api.recipe.core.IModularRecipe;
import chlorine.diymultiblock.api.recipe.io.BlockIdMatcher;
import chlorine.diymultiblock.api.recipe.io.FluidInput;
import chlorine.diymultiblock.api.recipe.io.FluidOutput;
import chlorine.diymultiblock.api.recipe.io.IRecipeInput;
import chlorine.diymultiblock.api.recipe.io.IRecipeOutput;
import chlorine.diymultiblock.api.recipe.io.ItemInput;
import chlorine.diymultiblock.api.recipe.io.ItemOutput;
import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.client.nei.base.PositionedFluidTank;
import chlorine.diymultiblock.client.nei.base.RecipeHandlerBase;
import chlorine.diymultiblock.common.init.MachineryBlocks;
import chlorine.diymultiblock.common.item.ItemMachineBlueprint;
import chlorine.diymultiblock.common.recipe.RecipeLoader;
import chlorine.diymultiblock.structure.CustomStructureRegistry;
import chlorine.diymultiblock.structure.StructureManager;
import chlorine.diymultiblock.structure.pattern.StructurePatternLoader;
import chlorine.diymultiblock.util.Mods;
import codechicken.lib.gui.GuiDraw;
import codechicken.nei.NEIServerUtils;
import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.GuiCraftingRecipe;
import codechicken.nei.recipe.GuiRecipe;
import codechicken.nei.recipe.GuiUsageRecipe;
import codechicken.nei.recipe.TemplateRecipeHandler;

public class ModularRecipeNEIHandler extends RecipeHandlerBase {

    private final String recipeGroup;

    public ModularRecipeNEIHandler(String recipeGroup) {
        this.recipeGroup = recipeGroup;
    }

    @Override
    public TemplateRecipeHandler newInstance() {
        return new ModularRecipeNEIHandler(recipeGroup);
    }

    @Override
    public String getRecipeID() {
        return NEIHandlerIds.recipe(recipeGroup);
    }

    /** The machine's display name, cut to fit between the page arrows like the structure page's. */
    @Override
    public String getRecipeName() {
        return NeiIcons.fit(getRecipeTabName(), NeiGroupTitle.WIDTH);
    }

    @Override
    public String getRecipeTabName() {
        List<IStructureEntry> structures = new ArrayList<>();
        for (String name : CustomStructureRegistry.getRegisteredNames()) {
            structures.add(
                StructureManager.getInstance()
                    .getCustomStructure(name));
        }
        return NeiGroupTitle.of(recipeGroup, structures);
    }

    @Override
    public String getHandlerId() {
        return getRecipeID();
    }

    @Override
    public String getGuiTexture() {
        return "blockrenderer6343:textures/void.png"; // Use blank texture as we draw slots dynamically
    }

    @Override
    public void loadTransferRects() {}

    @Override
    public void drawBackground(int recipe) {
        ((CachedModularRecipe) arecipes.get(recipe)).page.drawBackground();
    }

    @Override
    public void drawForeground(int recipe) {
        super.drawForeground(recipe);
        ((CachedModularRecipe) arecipes.get(recipe)).page.drawForeground();
    }

    @Override
    public List<String> provideTooltip(GuiRecipe<?> guiRecipe, List<String> currenttip, CachedBaseRecipe crecipe,
        Point relMouse) {
        if (crecipe instanceof CachedModularRecipe modular) modular.page.tooltip(relMouse, currenttip);
        return currenttip;
    }

    @Override
    public List<String> provideItemTooltip(GuiRecipe<?> guiRecipe, ItemStack itemStack, List<String> currenttip,
        CachedBaseRecipe crecipe, Point relMouse) {
        currenttip = super.provideItemTooltip(guiRecipe, itemStack, currenttip, crecipe, relMouse);
        if (crecipe instanceof CachedModularRecipe modular) modular.page.itemTooltip(relMouse, itemStack, currenttip);
        return currenttip;
    }

    /** N13: as many recipes as fit the page's height. */
    @Override
    public int getRecipeHeight(int recipe) {
        if (recipe >= 0 && recipe < arecipes.size()) {
            return ((CachedModularRecipe) arecipes.get(recipe)).page.getHeight();
        }
        return 60;
    }

    @Override
    public boolean mouseClicked(GuiRecipe<?> gui, int button, int recipe) {
        if (button == 0 || button == 1) {
            NeiRecipePage page = ((CachedModularRecipe) arecipes.get(recipe)).page;
            Point offset = gui.getRecipePosition(recipe);
            Point pos = GuiDraw.getMousePosition();
            Point relMouse = new Point(pos.x - gui.guiLeft - offset.x, pos.y - gui.guiTop - offset.y);

            NeiRecipePage.Click click = page.click(relMouse, button);
            if (click == NeiRecipePage.Click.REDRAWN) NeiWidgetRefresh.now(gui, this, recipe);
            Boolean handled = follow(page, click);
            if (handled != null) return handled;
        }
        return super.mouseClicked(gui, button, recipe);
    }

    /** Opens what a click on the page asked for; null when the click was not on anything of the page's. */
    Boolean follow(NeiRecipePage page, NeiRecipePage.Click click) {
        switch (click) {
            case REDRAWN:
                return true;
            case ALL_RECIPES:
                return GuiCraftingRecipe.openRecipeGui(getRecipeID());
            case ALL_USES:
                return GuiUsageRecipe.openRecipeGui(getRecipeID());
            case STRUCTURE_IO_PAGE:
                return GuiCraftingRecipe.openRecipeGui(NEIHandlerIds.structureIo(), page.getClickedPattern());
            case STRUCTURE_PAGE:
                // The preview handler exists only with BlockRenderer6343 (see NEIConfig); touching it
                // without that mod crashes.
                if (!Mods.BlockRenderer6343.isLoaded()) return true;
                ModularMachineNEIHandler handler = ModularMachineNEIHandler.getInstance(page.getClickedStructure());
                if (handler == null) return true;
                handler.getConstructable()
                    .setComponentTiers(page.tiersForPreview());
                return GuiUsageRecipe.openRecipeGui(handler.getOverlayIdentifier());
            default:
                return null;
        }
    }

    public List<String> getCompatibleStructures() {
        List<String> results = new ArrayList<>();
        for (String structure : CustomStructureRegistry.getRegisteredNames()) {
            IStructureEntry entry = StructureManager.getInstance()
                .getCustomStructure(structure);
            if (entry != null && entry.runsRecipeGroup(recipeGroup)) {
                results.add(structure);
            }
        }
        return results;
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results) {
        if (outputId.equals(getRecipeID())) {
            List<IModularRecipe> allRecipes = RecipeLoader.getInstance()
                .getAllRecipes();
            for (IModularRecipe recipe : allRecipes) {
                if (recipe.getRecipeGroup()
                    .equals(recipeGroup)) {
                    arecipes.add(new CachedModularRecipe(recipe));
                }
            }
        } else {
            super.loadCraftingRecipes(outputId, results);
        }
    }

    @Override
    public void loadCraftingRecipes(ItemStack result) {
        String placedBlock = placedBlockId(result);
        for (IModularRecipe recipe : RecipeLoader.getInstance()
            .getAllRecipes()) {
            if (!recipe.getRecipeGroup()
                .equals(recipeGroup)) continue;

            if (producesItem(recipe, result) || placedBlock != null
                && NeiRecipeOutputs.placesBlock(recipe, placedBlock, StructurePatternLoader.getInstance()::get)) {
                arecipes.add(new CachedModularRecipe(recipe));
            }
        }
    }

    private static boolean producesItem(IModularRecipe recipe, ItemStack result) {
        for (IRecipeOutput output : NeiRecipeOutputs.all(recipe)) {
            if (output instanceof ItemOutput itemOut) {
                for (ItemStack stack : itemOut.getItems()) {
                    if (NEIServerUtils.areStacksSameTypeCrafting(stack, result)) return true;
                }
            }
        }
        return false;
    }

    /** The block this stack places, as {@code modid:name:meta}; null for an item that is not a block. */
    private static String placedBlockId(ItemStack stack) {
        Block block = Block.getBlockFromItem(stack.getItem());
        if (block == null || block == Blocks.air) return null;
        return BlockIdMatcher.idOf(block, stack.getItemDamage());
    }

    @Override
    public void loadCraftingRecipes(FluidStack result) {
        for (IModularRecipe recipe : RecipeLoader.getInstance()
            .getAllRecipes()) {
            if (!recipe.getRecipeGroup()
                .equals(recipeGroup)) continue;

            boolean match = false;
            for (IRecipeOutput output : NeiRecipeOutputs.all(recipe)) {
                if (output instanceof FluidOutput) {
                    FluidOutput fluidOut = (FluidOutput) output;
                    if (fluidOut.getFluid()
                        .isFluidEqual(result)) {
                        match = true;
                        break;
                    }
                }
            }
            if (match) {
                arecipes.add(new CachedModularRecipe(recipe));
            }
        }
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient) {
        if (NEIServerUtils
            .areStacksSameTypeCrafting(ingredient, new ItemStack(MachineryBlocks.MACHINE_CONTROLLER.getBlock()))) {
            for (IModularRecipe recipe : RecipeLoader.getInstance()
                .getAllRecipes()) {
                if (recipe.getRecipeGroup()
                    .equals(recipeGroup)) {
                    arecipes.add(new CachedModularRecipe(recipe));
                }
            }
        } else if (ingredient.getItem() instanceof ItemMachineBlueprint) {
            String structure = ItemMachineBlueprint.getStructureName(ingredient);
            IStructureEntry entry = StructureManager.getInstance()
                .getCustomStructure(structure);
            if (entry != null && entry.runsRecipeGroup(recipeGroup)) {
                for (IModularRecipe recipe : RecipeLoader.getInstance()
                    .getAllRecipes()) {
                    if (recipe.getRecipeGroup()
                        .equals(recipeGroup)) {
                        arecipes.add(new CachedModularRecipe(recipe));
                    }
                }
            }
        }

        for (IModularRecipe recipe : RecipeLoader.getInstance()
            .getAllRecipes()) {
            if (!recipe.getRecipeGroup()
                .equals(recipeGroup)) continue;

            boolean match = false;
            for (IRecipeInput input : recipe.getInputs()) {
                if (input instanceof ItemInput) {
                    ItemInput itemIn = (ItemInput) input;
                    for (ItemStack stack : itemIn.getItems()) {
                        if (NEIServerUtils.areStacksSameTypeCrafting(stack, ingredient)) {
                            match = true;
                            break;
                        }
                    }
                }
            }
            if (match) {
                arecipes.add(new CachedModularRecipe(recipe));
            }
        }
    }

    @Override
    public void loadUsageRecipes(FluidStack ingredient) {
        for (IModularRecipe recipe : RecipeLoader.getInstance()
            .getAllRecipes()) {
            if (!recipe.getRecipeGroup()
                .equals(recipeGroup)) continue;

            boolean match = false;
            for (IRecipeInput input : recipe.getInputs()) {
                if (input instanceof FluidInput) {
                    FluidInput fluidIn = (FluidInput) input;
                    if (fluidIn.getFluid()
                        .isFluidEqual(ingredient)) {
                        match = true;
                        break;
                    }
                }
            }
            if (match) {
                arecipes.add(new CachedModularRecipe(recipe));
            }
        }
    }

    public class CachedModularRecipe extends CachedBaseRecipe {

        final NeiRecipePage page;

        public CachedModularRecipe(IModularRecipe recipe) {
            this.page = new NeiRecipePage(recipe, getCompatibleStructures());
        }

        @Override
        public PositionedFluidTank getFluidTank() {
            return page.getTanks()
                .isEmpty() ? null
                    : page.getTanks()
                        .get(0);
        }

        @Override
        public List<PositionedStack> getIngredients() {
            return page.getInputStacks();
        }

        @Override
        public PositionedStack getResult() {
            return page.getOutputStacks()
                .isEmpty() ? null
                    : page.getOutputStacks()
                        .get(0);
        }

        @Override
        public List<PositionedStack> getOtherStacks() {
            List<PositionedStack> outputs = page.getOutputStacks();
            if (outputs.size() <= 1) return Collections.emptyList();
            return outputs.subList(1, outputs.size());
        }

        @Override
        public List<PositionedFluidTank> getFluidTanks() {
            return page.getTanks();
        }
    }
}
