package chlorine.diymultiblock.client.nei;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidStack;

import org.lwjgl.opengl.GL11;

import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.api.condition.ICondition;
import chlorine.diymultiblock.api.recipe.core.IModularRecipe;
import chlorine.diymultiblock.api.recipe.decorator.DecoratorDescription;
import chlorine.diymultiblock.api.recipe.decorator.RecipeDecorator;
import chlorine.diymultiblock.api.recipe.decorator.RequirementDecorator;
import chlorine.diymultiblock.api.recipe.expression.IExpression;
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
import chlorine.diymultiblock.client.nei.modular.layout.LayoutPartEnergy;
import chlorine.diymultiblock.client.nei.modular.layout.LayoutPartEssentia;
import chlorine.diymultiblock.client.nei.modular.layout.LayoutPartFactory;
import chlorine.diymultiblock.client.nei.modular.layout.LayoutPartFluid;
import chlorine.diymultiblock.client.nei.modular.layout.LayoutPartGas;
import chlorine.diymultiblock.client.nei.modular.layout.LayoutPartItem;
import chlorine.diymultiblock.client.nei.modular.layout.LayoutPartMana;
import chlorine.diymultiblock.client.nei.modular.layout.LayoutPartRenderer;
import chlorine.diymultiblock.client.nei.modular.layout.LayoutPartVis;
import chlorine.diymultiblock.client.nei.modular.layout.RecipeLayoutPart;
import chlorine.diymultiblock.client.nei.modular.renderer.INEIPositionedRenderer;
import chlorine.diymultiblock.client.nei.modular.renderer.PositionedText;
import chlorine.diymultiblock.common.init.MachineryBlocks;
import chlorine.diymultiblock.common.item.ItemMachineBlueprint;
import chlorine.diymultiblock.common.recipe.RecipeLoader;
import chlorine.diymultiblock.structure.CustomStructureRegistry;
import chlorine.diymultiblock.structure.StructureManager;
import chlorine.diymultiblock.structure.pattern.StructurePatternLoader;
import chlorine.diymultiblock.util.Mods;
import codechicken.lib.gui.GuiDraw;
import codechicken.nei.NEIClientUtils;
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

    @Override
    public String getRecipeName() {
        return recipeGroup;
    }

    @Override
    public String getHandlerId() {
        return getRecipeID();
    }

    @Override
    public int recipiesPerPage() {
        return 1;
    }

    @Override
    public String getGuiTexture() {
        return "blockrenderer6343:textures/void.png"; // Use blank texture as we draw slots dynamically
    }

    @Override
    public void loadTransferRects() {
        // Removed central bounding box
    }

    @Override
    public void drawBackground(int recipe) {
        CachedModularRecipe crecipe = (CachedModularRecipe) arecipes.get(recipe);
        crecipe.drawSlots();
    }

    @Override
    public void drawForeground(int recipe) {
        super.drawForeground(recipe);
        CachedModularRecipe crecipe = (CachedModularRecipe) arecipes.get(recipe);
        crecipe.drawExtras();
    }

    @Override
    public List<String> provideTooltip(GuiRecipe<?> guiRecipe, List<String> currenttip, CachedBaseRecipe crecipe,
        Point relMouse) {
        if (crecipe instanceof CachedModularRecipe) {
            ((CachedModularRecipe) crecipe).handleTooltip(relMouse, currenttip);
        }
        return currenttip;
    }

    @Override
    public int getRecipeHeight(int recipe) {
        if (recipe >= 0 && recipe < arecipes.size()) {
            CachedModularRecipe crecipe = (CachedModularRecipe) arecipes.get(recipe);
            return crecipe.calculatedHeight;
        }
        return 130;
    }

    @Override
    public boolean mouseClicked(GuiRecipe<?> gui, int button, int recipe) {
        if (button == 0 || button == 1) {
            CachedModularRecipe crecipe = (CachedModularRecipe) arecipes.get(recipe);
            Point offset = gui.getRecipePosition(recipe);
            Point pos = GuiDraw.getMousePosition();
            Point relMouse = new Point(pos.x - gui.guiLeft - offset.x, pos.y - gui.guiTop - offset.y);

            if (crecipe.arrowRect != null && crecipe.arrowRect.contains(relMouse)) {
                if (button == 0) {
                    return GuiCraftingRecipe.openRecipeGui(getRecipeID());
                } else {
                    return GuiUsageRecipe.openRecipeGui(getRecipeID());
                }
            }

            // The preview handler exists only with BlockRenderer6343 (see NEIConfig); touching it without that mod
            // crashes.
            if (Mods.BlockRenderer6343.isLoaded() && crecipe.blueprintRect != null
                && crecipe.blueprintRect.contains(relMouse)) {
                List<String> compatible = getCompatibleStructures();
                if (!compatible.isEmpty()) {
                    String structureName = compatible.get(0);
                    ModularMachineNEIHandler handler = ModularMachineNEIHandler.getInstance(structureName);
                    if (handler != null) {
                        // Pass tiers to the constructable
                        handler.getConstructable()
                            .setComponentTiers(crecipe.recipe.getRequiredComponentTiers());
                        return GuiUsageRecipe.openRecipeGui(handler.getOverlayIdentifier());
                    }
                }
            }
        }
        return super.mouseClicked(gui, button, recipe);
    }

    public List<String> getCompatibleStructures() {
        List<String> results = new ArrayList<>();
        for (String structure : CustomStructureRegistry.getRegisteredNames()) {
            IStructureEntry entry = StructureManager.getInstance()
                .getCustomStructure(structure);
            if (entry != null && entry.getRecipeGroup() != null
                && entry.getRecipeGroup()
                    .contains(recipeGroup)) {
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
            if (entry != null && entry.getRecipeGroup() != null
                && entry.getRecipeGroup()
                    .contains(recipeGroup)) {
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

    /** Translates a description, its nested descriptions first. */
    private static String format(DecoratorDescription description) {
        Object[] args = description.getArgs();
        for (int i = 0; i < args.length; i++) {
            if (args[i] instanceof DecoratorDescription nested) args[i] = format(nested);
        }
        return StatCollector.translateToLocalFormatted(description.getKey(), args);
    }

    public class CachedModularRecipe extends CachedBaseRecipe {

        private final IModularRecipe recipe;
        private final List<PositionedStack> inputStacks = new ArrayList<>();
        private final List<PositionedStack> outputStacks = new ArrayList<>();
        private final List<PositionedFluidTank> fluidTanks = new ArrayList<>();

        // New list for all parts
        private final List<RecipeLayoutPart<?>> allParts = new ArrayList<>();

        public int calculatedHeight = 130;
        public Rectangle arrowRect;
        public Rectangle blueprintRect;

        public CachedModularRecipe(IModularRecipe recipe) {
            this.recipe = recipe;
            layout();
        }

        private void layout() {
            clearLists();

            // 1. Collect all parts
            List<RecipeLayoutPart<?>> inputParts = new ArrayList<>();
            List<RecipeLayoutPart<?>> outputParts = new ArrayList<>();

            // Catalysts are drawn with the decorator that asks for them, not as consumed inputs
            List<IRecipeInput> catalysts = catalysts();
            List<IRecipeInput> consumed = new ArrayList<>();
            for (IRecipeInput input : recipe.getInputs()) {
                if (catalysts.stream()
                    .noneMatch(catalyst -> catalyst == input)) consumed.add(input);
            }
            collectParts(consumed, inputParts, true);
            collectPartsErrors(recipe.getOutputs(), outputParts, false);

            int currentX = 5;
            int currentY = 18;
            String recipeName = recipe.getName();
            if (recipeName != null) {
                PositionedText text = new PositionedText(
                    recipeName,
                    0x222222,
                    new Rectangle(4, currentY - 12, 162, 10),
                    false);
                allParts.add(new LayoutPartRenderer(text));

                // Structure Preview Button
                List<String> compatibleStructures = getCompatibleStructures();
                if (!compatibleStructures.isEmpty()) {
                    final String structureName = compatibleStructures.get(0);
                    this.blueprintRect = new Rectangle(166 - 20, currentY - 12, 16, 16);
                    allParts.add(new LayoutPartRenderer(new INEIPositionedRenderer() {

                        @Override
                        public void draw() {
                            Minecraft.getMinecraft().renderEngine
                                .bindTexture(new ResourceLocation(Reference.MOD_ID, "textures/gui/icons.png"));
                            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
                            // Assume blueprint icon at 0, 140 in icons.png
                            Gui.func_146110_a(blueprintRect.x, blueprintRect.y, 0, 140, 16, 16, 256.0f, 256.0f);
                        }

                        @Override
                        public Rectangle getPosition() {
                            return blueprintRect;
                        }

                        @Override
                        public void handleTooltip(List<String> currenttip) {
                            currenttip.add(StatCollector.translateToLocal("gui.modular.structure_preview"));
                            currenttip.add(
                                EnumChatFormatting.GRAY
                                    + StatCollector.translateToLocalFormatted("gui.modular.structure", structureName));
                        }
                    }));
                }

                // Adjust for word-wrapped text height
                int extraHeight = text.getRenderedHeight() - 10;
                if (extraHeight > 0) {
                    currentY += extraHeight;
                }
            }

            // Layout Inputs
            if (!inputParts.isEmpty()) {
                PositionedText inText = new PositionedText(
                    StatCollector.translateToLocal("gui.modular.inputs"),
                    0x444444,
                    new Rectangle(0, currentY, 166, 10));
                allParts.add(new LayoutPartRenderer(inText));
                currentY += 12;

                currentY = layoutSection(inputParts, currentX, currentY);
            } else {
                PositionedText text = new PositionedText(
                    StatCollector.translateToLocal("gui.modular.no_input"),
                    0x222222,
                    new Rectangle(0, currentY, 166, 10));
                allParts.add(new LayoutPartRenderer(text));
            }

            // Layout Tiers
            Map<String, Integer> requiredTiers = recipe.getRequiredComponentTiers();
            if (!requiredTiers.isEmpty()) {
                currentY += 4;
                PositionedText tierHeaderText = new PositionedText(
                    StatCollector.translateToLocal("diymultiblock.nei.required_tiers"),
                    0x444444,
                    new Rectangle(0, currentY, 166, 10));
                allParts.add(new LayoutPartRenderer(tierHeaderText));
                currentY += 12;

                for (Map.Entry<String, Integer> entry : requiredTiers.entrySet()) {
                    String componentName = StatCollector.translateToLocal("diymultiblock.component." + entry.getKey());
                    String tierVal = StatCollector
                        .translateToLocalFormatted("diymultiblock.nei.tier_format", entry.getValue());
                    String text = " - " + componentName + ": " + tierVal;
                    PositionedText tierText = new PositionedText(
                        text,
                        0x222222,
                        new Rectangle(10, currentY, 156, 10),
                        false);
                    allParts.add(new LayoutPartRenderer(tierText));
                    currentY += 10;
                }
            }

            // Layout Conditions
            List<ICondition> conditions = recipe.getConditions();
            if (conditions != null && !conditions.isEmpty()) {
                currentY += 4;
                PositionedText conditionHeaderText = new PositionedText(
                    StatCollector.translateToLocal("diymultiblock.nei.conditions"),
                    0x444444,
                    new Rectangle(0, currentY, 166, 10));
                allParts.add(new LayoutPartRenderer(conditionHeaderText));
                currentY += 12;

                for (ICondition condition : conditions) {
                    PositionedText conditionText = new PositionedText(
                        " - " + condition.getDescription(),
                        0x222222,
                        new Rectangle(10, currentY, 156, 10),
                        false);
                    allParts.add(new LayoutPartRenderer(conditionText));
                    currentY += conditionText.getRenderedHeight();
                }
            }

            // Layout Outputs
            currentY += 4;
            final int arrowY = currentY;
            final int duration = recipe.getDuration();
            // A duration that reads machine state cannot be evaluated here: NEI
            // renders recipes with no machine to evaluate against. Rather than show
            // a number that would be wrong for every machine, show the expression.
            final IExpression durationExpr = recipe.getDurationExpression();
            this.arrowRect = new Rectangle(166 / 2 - 6, arrowY, 12, 12);
            allParts.add(new LayoutPartRenderer(new INEIPositionedRenderer() {

                @Override
                public void draw() {
                    Minecraft.getMinecraft().renderEngine
                        .bindTexture(new ResourceLocation(Reference.MOD_ID, "textures/gui/icons.png"));
                    GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
                    Gui.func_146110_a(166 / 2 - 6, arrowY, 12, 156, 12, 12, 256.0f, 256.0f);
                }

                @Override
                public Rectangle getPosition() {
                    return arrowRect;
                }

                @Override
                public void handleTooltip(List<String> currenttip) {
                    currenttip.add(NEIClientUtils.translate("recipe.tooltip"));
                    // The label has ~100px to work with, so a long expression is
                    // only fully readable here
                    if (durationExpr != null) {
                        currenttip.add(
                            EnumChatFormatting.GRAY + StatCollector
                                .translateToLocalFormatted("diymultiblock.nei.duration_expression", durationExpr));
                    } else {
                        currenttip.add(
                            EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                                "diymultiblock.nei.duration_seconds",
                                String.format(Locale.ROOT, "%.1f", duration / 20.0)));
                    }
                }
            }));

            // Work, not time, as the editor's preview says it: the seconds depend on the machine's speed
            String timeString = StatCollector.translateToLocalFormatted(
                "diymultiblock.nei.duration",
                durationExpr != null ? durationExpr.toString() : String.valueOf(duration));

            PositionedText timeText = new PositionedText(
                timeString,
                0x444444,
                new Rectangle(166 / 2 + 10, arrowY + 2, 100, 10),
                false);
            allParts.add(new LayoutPartRenderer(timeText));
            currentY += 16;

            if (!outputParts.isEmpty()) {
                currentY += 10;
                PositionedText outText = new PositionedText(
                    StatCollector.translateToLocal("gui.modular.outputs"),
                    0x444444,
                    new Rectangle(0, currentY, 166, 10));
                allParts.add(new LayoutPartRenderer(outText));
                currentY += 12;

                currentY = layoutSection(outputParts, currentX, currentY);
            } else {
                PositionedText text = new PositionedText(
                    StatCollector.translateToLocal("gui.modular.no_output"),
                    0x222222,
                    new Rectangle(0, currentY, 166, 10));
                allParts.add(new LayoutPartRenderer(text));
                currentY += 12;
            }

            List<RecipeLayoutPart<?>> extraInputParts = new ArrayList<>();
            List<RecipeLayoutPart<?>> extraOutputParts = new ArrayList<>();
            currentY = layoutDecorators(currentX, currentY, extraInputParts, extraOutputParts);

            this.calculatedHeight = currentY + 10;

            populateLegacyLists(inputParts, true);
            populateLegacyLists(outputParts, false);
            populateLegacyLists(extraInputParts, true);
            populateLegacyLists(extraOutputParts, false);
        }

        private List<IRecipeInput> catalysts() {
            List<IRecipeInput> found = new ArrayList<>();
            for (RecipeDecorator decorator : NeiRecipeOutputs.decorators(recipe)) {
                if (decorator instanceof RequirementDecorator requirement) found.addAll(requirement.getRequirements());
            }
            return found;
        }

        /** A line per decorator effect, with the catalysts or outputs it involves drawn beneath. */
        private int layoutDecorators(int startX, int startY, List<RecipeLayoutPart<?>> extraInputParts,
            List<RecipeLayoutPart<?>> extraOutputParts) {
            int currentY = startY;
            boolean headed = false;
            for (RecipeDecorator decorator : NeiRecipeOutputs.decorators(recipe)) {
                List<DecoratorDescription> lines = decorator.describe();
                if (lines.isEmpty()) continue;

                if (!headed) {
                    currentY += 4;
                    allParts.add(
                        new LayoutPartRenderer(
                            new PositionedText(
                                StatCollector.translateToLocal("diymultiblock.nei.decorators"),
                                0x444444,
                                new Rectangle(0, currentY, 166, 10))));
                    currentY += 12;
                    headed = true;
                }

                for (DecoratorDescription line : lines) {
                    PositionedText text = new PositionedText(
                        " - " + format(line),
                        0x222222,
                        new Rectangle(10, currentY, 156, 10),
                        false);
                    allParts.add(new LayoutPartRenderer(text));
                    currentY += text.getRenderedHeight();
                }

                List<RecipeLayoutPart<?>> parts = new ArrayList<>();
                if (decorator instanceof RequirementDecorator requirement) {
                    collectParts(requirement.getRequirements(), parts, true);
                    extraInputParts.addAll(parts);
                } else {
                    collectPartsErrors(decorator.getPossibleOutputs(), parts, false);
                    extraOutputParts.addAll(parts);
                }
                if (!parts.isEmpty()) currentY = layoutSection(parts, startX + 10, currentY + 2) + 2;
            }
            return currentY;
        }

        private int layoutSection(List<RecipeLayoutPart<?>> parts, int startX, int startY) {
            List<LayoutPartMana> manaParts = new ArrayList<>();
            List<LayoutPartEnergy> energyParts = new ArrayList<>();
            List<LayoutPartItem> itemParts = new ArrayList<>();
            List<LayoutPartEssentia> essentiaParts = new ArrayList<>();
            List<LayoutPartVis> visParts = new ArrayList<>();
            List<LayoutPartFluid> fluidParts = new ArrayList<>();
            List<LayoutPartGas> gasParts = new ArrayList<>();
            List<LayoutPartRenderer> textParts = new ArrayList<>();

            for (RecipeLayoutPart<?> part : parts) {
                if (part instanceof LayoutPartMana) manaParts.add((LayoutPartMana) part);
                else if (part instanceof LayoutPartEnergy) energyParts.add((LayoutPartEnergy) part);
                else if (part instanceof LayoutPartItem) itemParts.add((LayoutPartItem) part);
                else if (part instanceof LayoutPartEssentia) essentiaParts.add((LayoutPartEssentia) part);
                else if (part instanceof LayoutPartVis) visParts.add((LayoutPartVis) part);
                else if (part instanceof LayoutPartFluid) fluidParts.add((LayoutPartFluid) part);
                else if (part instanceof LayoutPartGas) gasParts.add((LayoutPartGas) part);
                else if (part instanceof LayoutPartRenderer) textParts.add((LayoutPartRenderer) part);
            }

            int currentX = startX;
            int maxY = startY;

            // 1. Items (Grid)
            if (!itemParts.isEmpty()) {
                int cols = Math.min(itemParts.size(), 3); // Max 3 columns
                int rows = (int) Math.ceil((double) itemParts.size() / cols);
                layoutGrid(itemParts, currentX, startY, cols, 18);
                currentX += (cols * 18) + 4;
                maxY = Math.max(maxY, startY + (rows * 18));
            }

            // 2. Essentia (Grid)
            if (!essentiaParts.isEmpty()) {
                int cols = Math.min(essentiaParts.size(), 2);
                int rows = (int) Math.ceil((double) essentiaParts.size() / cols);
                layoutGrid(essentiaParts, currentX, startY, cols, 18);
                currentX += (cols * 18) + 4;
                maxY = Math.max(maxY, startY + (rows * 18));
            }

            // 3. Vis (Grid)
            if (!visParts.isEmpty()) {
                int cols = Math.min(visParts.size(), 2);
                int rows = (int) Math.ceil((double) visParts.size() / cols);
                layoutGrid(visParts, currentX, startY, cols, 18);
                currentX += (cols * 18) + 4;
                maxY = Math.max(maxY, startY + (rows * 18));
            }

            // 4. Energy
            if (!energyParts.isEmpty()) {
                LayoutPartEnergy energy = energyParts.get(0);
                energy.setPosition(currentX, startY);
                allParts.add(energy);
                currentX += energy.getWidth() + 4;
                maxY = Math.max(maxY, startY + energy.getHeight());
            }

            // 5. Fluids (Grid)
            if (!fluidParts.isEmpty()) {
                int cols = Math.min(fluidParts.size(), 2);
                int rows = (int) Math.ceil((double) fluidParts.size() / cols);
                layoutGrid(fluidParts, currentX, startY, cols, 18);
                currentX += (cols * 18) + 4;
                maxY = Math.max(maxY, startY + (rows * 18));
            }

            // 6. Gas (Grid)
            if (!gasParts.isEmpty()) {
                int cols = Math.min(gasParts.size(), 2);
                int rows = (int) Math.ceil((double) gasParts.size() / cols);
                layoutGrid(gasParts, currentX, startY, cols, 18);
                currentX += (cols * 18) + 4;
                maxY = Math.max(maxY, startY + (rows * 18));
            }

            // 7. Mana (Bottom Bar)
            if (!manaParts.isEmpty()) {
                LayoutPartMana mana = manaParts.get(0);
                mana.setPosition(startX, maxY + 8);
                allParts.add(mana);
                maxY += mana.getHeight() + 12;
            }

            // 8. Text lines (structure IO, blocks with no item to draw)
            if (!textParts.isEmpty()) {
                maxY += 2;
                for (LayoutPartRenderer text : textParts) {
                    text.setPosition(startX, maxY);
                    allParts.add(text);
                    INEIPositionedRenderer r = text.getRenderer();
                    maxY += r instanceof PositionedText ? ((PositionedText) r).getRenderedHeight() : text.getHeight();
                }
            }

            for (RecipeLayoutPart<?> part : itemParts) allParts.add(part);
            for (RecipeLayoutPart<?> part : essentiaParts) allParts.add(part);
            for (RecipeLayoutPart<?> part : visParts) allParts.add(part);
            for (RecipeLayoutPart<?> part : fluidParts) allParts.add(part);
            for (RecipeLayoutPart<?> part : gasParts) allParts.add(part);

            return maxY;
        }

        private void layoutGrid(List<? extends RecipeLayoutPart<?>> parts, int x, int y, int cols, int cellSize) {
            int col = 0;
            int row = 0;
            for (RecipeLayoutPart<?> part : parts) {
                part.setPosition(x + (col * cellSize), y + (row * cellSize));
                col++;
                if (col >= cols) {
                    col = 0;
                    row++;
                }
            }
        }

        private void collectParts(List<? extends IRecipeInput> inputs, List<RecipeLayoutPart<?>> parts,
            boolean isInput) {
            for (IRecipeInput input : inputs) {
                RecipeLayoutPart<?> part = LayoutPartFactory.create(input);
                if (part != null) {
                    parts.add(part);
                }
            }
        }

        private void collectPartsErrors(List<? extends IRecipeOutput> outputs, List<RecipeLayoutPart<?>> parts,
            boolean isInput) {
            for (IRecipeOutput output : outputs) {
                RecipeLayoutPart<?> part = LayoutPartFactory.create(output);
                if (part != null) {
                    parts.add(part);
                }
            }
        }

        private void populateLegacyLists(List<RecipeLayoutPart<?>> parts, boolean isInput) {
            for (RecipeLayoutPart<?> part : parts) {
                if (part instanceof LayoutPartItem) {
                    PositionedStack stack = ((LayoutPartItem) part).getStack();
                    if (isInput) inputStacks.add(stack);
                    else outputStacks.add(stack);
                } else if (part instanceof LayoutPartFluid) {
                    PositionedFluidTank tank = ((LayoutPartFluid) part).getTank();
                    fluidTanks.add(tank);
                }
            }
        }

        private void clearLists() {
            inputStacks.clear();
            outputStacks.clear();
            fluidTanks.clear();
            allParts.clear();
        }

        public void drawSlots() {
            // Draw backgrounds for all parts
            for (RecipeLayoutPart<?> part : allParts) {
                // We pass Minecraft instance to draw
                part.draw(Minecraft.getMinecraft());
            }
        }

        public void drawExtras() {}

        public void handleTooltip(Point relMouse, List<String> currenttip) {
            for (RecipeLayoutPart<?> part : allParts) {
                part.handleTooltip(relMouse, currenttip);
            }
        }

        @Override
        public PositionedFluidTank getFluidTank() {
            return fluidTanks.isEmpty() ? null : fluidTanks.get(0);
        }

        @Override
        public List<PositionedStack> getIngredients() {
            return inputStacks;
        }

        @Override
        public PositionedStack getResult() {
            return outputStacks.isEmpty() ? null : outputStacks.get(0);
        }

        @Override
        public List<PositionedStack> getOtherStacks() {
            if (outputStacks.size() <= 1) return Collections.emptyList();
            return outputStacks.subList(1, outputStacks.size());
        }

        @Override
        public List<PositionedFluidTank> getFluidTanks() {
            return fluidTanks;
        }
    }
}
