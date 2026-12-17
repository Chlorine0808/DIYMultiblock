package chlorine.diymultiblock.client.nei;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.fluids.FluidStack;

import org.lwjgl.opengl.GL11;

import chlorine.diymultiblock.MachineryModule;
import chlorine.diymultiblock.api.condition.DescribedCondition;
import chlorine.diymultiblock.api.condition.DimensionCondition;
import chlorine.diymultiblock.api.condition.ICondition;
import chlorine.diymultiblock.api.recipe.core.IModularRecipe;
import chlorine.diymultiblock.api.recipe.decorator.BonusOutputDecorator;
import chlorine.diymultiblock.api.recipe.decorator.DecoratorDescription;
import chlorine.diymultiblock.api.recipe.decorator.RecipeDecorator;
import chlorine.diymultiblock.api.recipe.decorator.RequirementDecorator;
import chlorine.diymultiblock.api.recipe.expression.IExpression;
import chlorine.diymultiblock.api.recipe.io.EnergyInput;
import chlorine.diymultiblock.api.recipe.io.EnergyOutput;
import chlorine.diymultiblock.api.recipe.io.FluidInput;
import chlorine.diymultiblock.api.recipe.io.FluidOutput;
import chlorine.diymultiblock.api.recipe.io.IRecipeInput;
import chlorine.diymultiblock.api.recipe.io.IRecipeOutput;
import chlorine.diymultiblock.api.recipe.io.ItemInput;
import chlorine.diymultiblock.api.recipe.io.ItemOutput;
import chlorine.diymultiblock.api.recipe.io.ManaInput;
import chlorine.diymultiblock.api.recipe.io.ManaOutput;
import chlorine.diymultiblock.api.recipe.io.StructureInput;
import chlorine.diymultiblock.api.recipe.io.StructureOutput;
import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.text.LangText;
import chlorine.diymultiblock.client.gui.DMBGuiTextures;
import chlorine.diymultiblock.client.nei.base.PositionedFluidTank;
import chlorine.diymultiblock.client.nei.base.PositionedStackAdv;
import chlorine.diymultiblock.client.nei.base.RecipeHandlerBase;
import chlorine.diymultiblock.client.nei.modular.layout.IoNotes;
import chlorine.diymultiblock.client.nei.modular.layout.LayoutPartFactory;
import chlorine.diymultiblock.client.nei.modular.layout.LayoutPartFluid;
import chlorine.diymultiblock.client.nei.modular.layout.LayoutPartItem;
import chlorine.diymultiblock.client.nei.modular.layout.LayoutPartRenderer;
import chlorine.diymultiblock.client.nei.modular.layout.LayoutPartStructure;
import chlorine.diymultiblock.client.nei.modular.layout.RecipeLayoutPart;
import chlorine.diymultiblock.client.nei.modular.layout.RecipePageLayout;
import chlorine.diymultiblock.client.nei.modular.renderer.INEIPositionedRenderer;
import chlorine.diymultiblock.client.nei.modular.renderer.NEIRendererFactory;
import chlorine.diymultiblock.client.nei.modular.renderer.PositionedText;
import chlorine.diymultiblock.common.init.MachineryItems;
import chlorine.diymultiblock.common.item.ItemMachineBlueprint;
import chlorine.diymultiblock.structure.StructureManager;
import chlorine.diymultiblock.structure.StructurePreviewPlan;
import chlorine.diymultiblock.structure.pattern.StructurePattern;
import chlorine.diymultiblock.structure.pattern.StructurePatternLoader;
import chlorine.diymultiblock.util.GameTranslator;
import chlorine.diymultiblock.util.Mods;
import codechicken.lib.gui.GuiDraw;
import codechicken.nei.PositionedStack;

/**
 * One recipe on the NEI page, laid out by {@link RecipePageLayout}: what to draw where, what each
 * part's tooltip says and what a click on it does. Rebuilt when the player steps the tier (N8).
 */
public final class NeiRecipePage {

    private static final ResourceLocation FURNACE = new ResourceLocation("textures/gui/container/furnace.png");
    private static final int TEXT = 0x222222;
    private static final int SUBTLE = 0x555555;
    private static final int MET = 0x1E7A1E;
    private static final int UNMET = 0xA02020;
    private static final int CATALYST = 0xFF2AA66A;
    private static final int BADGE = 0xFFE56B;
    private static final int LINE_ICON = 8;
    private static final int LINE_TEXT_X = 11;

    /** What a click on the page asks the handler to do. */
    public enum Click {
        NONE,
        REDRAWN,
        ALL_RECIPES,
        ALL_USES,
        STRUCTURE_PAGE,
        STRUCTURE_IO_PAGE
    }

    /** One slot or 2x2 picture on either side. */
    private static final class Slot {

        final RecipePageLayout.Cell cell;
        final RecipeLayoutPart<?> part;
        final List<String> tooltip = new ArrayList<>();
        String badge;
        String amountText;
        boolean catalyst;
        String pattern;
        boolean output;

        Slot(RecipePageLayout.Cell cell, RecipeLayoutPart<?> part) {
            this.cell = cell;
            this.part = part;
        }
    }

    /** One line of information under the body (N2): an icon and a short text. */
    private static final class Line {

        final ItemStack icon;
        final boolean globe;
        final String text;
        final int color;
        final List<String> tooltip = new ArrayList<>();
        int y;

        Line(ItemStack icon, boolean globe, String text, int color) {
            this.icon = icon;
            this.globe = globe;
            this.text = text;
            this.color = color;
        }
    }

    private final IModularRecipe recipe;
    private final List<String> machines;
    private final int tierMin;
    private final int tierMax;
    private final boolean tierShown;
    private int tier;

    private RecipePageLayout.Result layout;
    private final List<Slot> slots = new ArrayList<>();
    private final List<Line> lines = new ArrayList<>();
    private final List<String> energyIn = new ArrayList<>();
    private final List<String> energyOut = new ArrayList<>();
    private INEIPositionedRenderer manaIn;
    private INEIPositionedRenderer manaOut;
    private final List<String> manaInNotes = new ArrayList<>();
    private final List<String> manaOutNotes = new ArrayList<>();
    private String name;
    private String shownName;
    private String workValue;
    private String workSeconds;
    private final List<String> workTooltip = new ArrayList<>();
    private Rectangle tierDown;
    private Rectangle tierUp;
    private String clickedStructure;
    private String clickedPattern;

    private final List<PositionedStack> inputStacks = new ArrayList<>();
    private final List<PositionedStack> outputStacks = new ArrayList<>();
    private final List<PositionedFluidTank> tanks = new ArrayList<>();

    /** When NEI built this page, which is when the player opened it. */
    private final long openedAt = System.currentTimeMillis();

    public NeiRecipePage(IModularRecipe recipe, List<String> machines) {
        this.recipe = recipe;
        this.machines = machines;
        int low = 1;
        for (int required : recipe.getRequiredComponentTiers()
            .values()) low = Math.max(low, required);
        int high = low;
        for (String machine : machines) {
            IStructureEntry entry = StructureManager.getInstance()
                .getCustomStructure(machine);
            if (entry != null) high = Math.max(high, StructurePreviewPlan.maxBlockTier(entry));
        }
        this.tierShown = !recipe.getRequiredComponentTiers()
            .isEmpty() || readsTheTier(recipe);
        // With nothing to say how high the tier goes, offer a few steps past the lowest
        if (tierShown && high == low) high = low + 4;
        this.tierMin = low;
        this.tierMax = high;
        this.tier = low;
        build();
    }

    public int getHeight() {
        return layout.height;
    }

    public List<PositionedStack> getInputStacks() {
        return inputStacks;
    }

    public List<PositionedStack> getOutputStacks() {
        return outputStacks;
    }

    public List<PositionedFluidTank> getTanks() {
        return tanks;
    }

    /** The structure a {@link Click#STRUCTURE_PAGE} click asked for. */
    public String getClickedStructure() {
        return clickedStructure;
    }

    /** The pattern a {@link Click#STRUCTURE_IO_PAGE} click asked for. */
    public String getClickedPattern() {
        return clickedPattern;
    }

    // ---------------------------------------------------------------- building

    private static boolean readsTheTier(IModularRecipe recipe) {
        List<IExpression> expressions = new ArrayList<>();
        expressions.add(recipe.getDurationExpression());
        for (IRecipeInput in : recipe.getInputs()) expressions.add(in.getAmountExpression());
        for (IRecipeOutput out : NeiRecipeOutputs.all(recipe)) expressions.add(out.getAmountExpression());
        for (IExpression expression : expressions) {
            if (NeiTierPreview.isTierOnly(expression) && expression.toString()
                .contains("tier")) return true;
        }
        for (ICondition condition : recipe.getConditions()) {
            if (NeiTierPreview.isTierOnly(condition)) return true;
        }
        for (NeiOutputChances.Chance chance : NeiOutputChances.of(recipe, new NeiTierPreview(1))
            .values()) {
            if (chance.expression != null && chance.expression.contains("tier")) return true;
        }
        return false;
    }

    private void build() {
        slots.clear();
        lines.clear();
        energyIn.clear();
        energyOut.clear();
        manaIn = null;
        manaOut = null;
        manaInNotes.clear();
        manaOutNotes.clear();
        inputStacks.clear();
        outputStacks.clear();
        tanks.clear();
        workTooltip.clear();

        NeiTierPreview preview = new NeiTierPreview(tier);
        name = recipe.getName() != null ? recipe.getName() : recipe.getRegistryName();
        buildWork(preview);

        Set<IRecipeInput> catalysts = Collections.newSetFromMap(new IdentityHashMap<>());
        for (RecipeDecorator decorator : NeiRecipeOutputs.decorators(recipe)) {
            if (decorator instanceof RequirementDecorator requirement) catalysts.addAll(requirement.getRequirements());
        }

        List<Line> ioLines = new ArrayList<>();
        List<RecipePageLayout.Cell> inCells = new ArrayList<>();
        List<RecipePageLayout.Cell> outCells = new ArrayList<>();
        boolean manaInWanted = false;
        boolean manaOutWanted = false;
        ManaInput manaInput = null;
        ManaOutput manaOutput = null;

        for (IRecipeInput in : recipe.getInputs()) {
            if (in instanceof EnergyInput energy) {
                energyIn.add(energyText(energy.getAmountExpression(), energy.getAmount(), energy.isPerTick(), preview));
                continue;
            }
            if (in instanceof ManaInput mana) {
                manaInWanted = true;
                manaInput = mana;
                continue;
            }
            boolean catalyst = catalysts.contains(in) || !in.isConsume();
            Slot slot = inputSlot(in, preview, catalyst, ioLines);
            if (slot == null) continue;
            slots.add(slot);
            inCells.add(slot.cell);
        }

        Map<IRecipeOutput, NeiOutputChances.Chance> chances = NeiOutputChances.of(recipe, preview);
        Map<IRecipeOutput, RecipeDecorator> addedBy = new IdentityHashMap<>();
        for (RecipeDecorator decorator : NeiRecipeOutputs.decorators(recipe)) {
            for (IRecipeOutput out : decorator.getPossibleOutputs()) addedBy.put(out, decorator);
        }
        for (IRecipeOutput out : NeiRecipeOutputs.all(recipe)) {
            if (out instanceof EnergyOutput energy) {
                energyOut
                    .add(energyText(energy.getAmountExpression(), energy.getAmount(), energy.isPerTick(), preview));
                continue;
            }
            if (out instanceof ManaOutput mana) {
                manaOutWanted = true;
                manaOutput = mana;
                continue;
            }
            Slot slot = outputSlot(out, preview, ioLines);
            if (slot == null) continue;
            NeiOutputChances.Chance chance = chances.get(out);
            if (chance != null) {
                slot.badge = chance.badge();
                if (chance.expression != null) {
                    slot.tooltip.add(grey("diymultiblock.nei.chance_expression", chance.expression));
                }
            }
            RecipeDecorator decorator = addedBy.get(out);
            if (decorator == null && chance != null) decorator = chance.source;
            // The badge already states a bonus's chance; its own sentence would repeat the number (NR-12)
            if (decorator != null && !(decorator instanceof BonusOutputDecorator)) {
                for (DecoratorDescription line : decorator.describe()) {
                    slot.tooltip.add(EnumChatFormatting.DARK_AQUA + format(line));
                }
            }
            slots.add(slot);
            outCells.add(slot.cell);
        }

        buildInfo(preview, ioLines);

        RecipePageLayout.Spec spec = new RecipePageLayout.Spec();
        spec.inputs = new RecipePageLayout.Side(inCells);
        spec.inputs.energyBar = !energyIn.isEmpty();
        spec.inputs.manaBar = manaInWanted;
        spec.outputs = new RecipePageLayout.Side(outCells);
        spec.outputs.energyBar = !energyOut.isEmpty();
        spec.outputs.manaBar = manaOutWanted;
        spec.nameWidth = NeiIcons.width(name);
        spec.tierControlsWidth = tierShown ? tierControlsWidth() : 0;
        spec.machineIcons = machines.size();
        spec.workTextWidth = Math.max(NeiIcons.width(workLine1()), NeiIcons.width(workLine2()));
        List<Integer> heights = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) heights.add(RecipePageLayout.LINE_HEIGHT);
        spec.infoLines = heights;
        layout = RecipePageLayout.layout(spec);

        if (layout.workTextInInfo) {
            spec.workTextWidth = NeiIcons.width(workOneLine());
            layout = RecipePageLayout.layout(spec);
        }
        for (int i = 0; i < lines.size(); i++) lines.get(i).y = layout.infoLines.get(i);
        shownName = NeiIcons.fit(name, layout.name.width);

        if (manaInput != null && layout.inputs.manaBarAt != null) {
            Long amount = amount(manaInput.getAmountExpression(), manaInput.getRequiredAmount(), preview, manaInNotes);
            manaIn = NEIRendererFactory
                .createManaBar(amount, manaInput.isPerTick(), new Rectangle(layout.inputs.manaBarAt));
        }
        if (manaOutput != null && layout.outputs.manaBarAt != null) {
            Long amount = amount(
                manaOutput.getAmountExpression(),
                manaOutput.getRequiredAmount(),
                preview,
                manaOutNotes);
            manaOut = NEIRendererFactory
                .createManaBar(amount, manaOutput.isPerTick(), new Rectangle(layout.outputs.manaBarAt));
        }
        place();

        if (tierShown) {
            Rectangle controls = layout.tierControls;
            tierDown = new Rectangle(controls.x, controls.y + 1, 9, 10);
            tierUp = new Rectangle(controls.x + controls.width - 9, controls.y + 1, 9, 10);
        }
    }

    private int tierControlsWidth() {
        return 9 + 2 + NeiIcons.width("T" + tierMax) + 2 + 9;
    }

    /** Moves each part onto its cell and collects the stacks and tanks NEI handles itself. */
    private void place() {
        for (Slot slot : slots) {
            if (slot.part == null) continue;
            slot.part.setPosition(slot.cell.at.x + 1, slot.cell.at.y + 1);
            if (slot.part instanceof LayoutPartItem item) {
                (slot.output ? outputStacks : inputStacks).add(item.getStack());
            } else if (slot.part instanceof LayoutPartFluid fluid) {
                tanks.add(fluid.getTank());
            }
        }
    }

    private Slot inputSlot(IRecipeInput in, NeiTierPreview preview, boolean catalyst, List<Line> ioLines) {
        List<String> notes = new ArrayList<>(IoNotes.of(in.getInterval(), in.isConsume()));
        if (catalyst) {
            notes.add(0, EnumChatFormatting.GREEN + StatCollector.translateToLocal("diymultiblock.nei.catalyst_title"));
        }
        if (in instanceof StructureInput structure) {
            return picture(structure.getPatternName(), LayoutPartStructure.text(structure), false);
        }
        Long amount = amount(in.getAmountExpression(), in.getRequiredAmount(), preview, notes);
        RecipeLayoutPart<?> part;
        if (in instanceof ItemInput item) {
            if (item.getItems()
                .isEmpty()) return null;
            List<ItemStack> stacks = new ArrayList<>();
            for (ItemStack stack : item.getItems()) stacks.add(withSize(stack, amount));
            part = new LayoutPartItem(new PositionedStackAdv(stacks, 0, 0, notes));
        } else if (in instanceof FluidInput fluid) {
            part = fluidPart(fluid.getFluid(), amount, notes);
        } else {
            part = LayoutPartFactory.create(amount == null ? in : NeiAmounts.with(in, amount));
        }
        return slotOrLine(part, notes, amount, catalyst, false, ioLines);
    }

    private Slot outputSlot(IRecipeOutput out, NeiTierPreview preview, List<Line> ioLines) {
        List<String> notes = new ArrayList<>(IoNotes.of(out.getInterval(), true));
        if (out instanceof StructureOutput structure) {
            return picture(structure.getPatternName(), LayoutPartStructure.text(structure), true);
        }
        Long amount = amount(out.getAmountExpression(), out.getRequiredAmount(), preview, notes);
        RecipeLayoutPart<?> part;
        if (out instanceof ItemOutput item) {
            ItemStack shown = item.previewStack(preview.context());
            if (shown == null) return null;
            part = new LayoutPartItem(new PositionedStackAdv(withSize(shown, amount), 0, 0, notes));
        } else if (out instanceof FluidOutput fluid) {
            part = fluidPart(fluid.getFluid(), amount, notes);
        } else {
            part = LayoutPartFactory.create(amount == null ? out : NeiAmounts.with(out, amount));
        }
        return slotOrLine(part, notes, amount, false, true, ioLines);
    }

    /** Text-only parts (redstone, a block with no item) become information lines. */
    private Slot slotOrLine(RecipeLayoutPart<?> part, List<String> notes, Long amount, boolean catalyst, boolean output,
        List<Line> ioLines) {
        if (part == null) return null;
        if (part instanceof LayoutPartRenderer renderer && renderer.getRenderer() instanceof PositionedText text) {
            Line line = new Line(NeiIcons.stack("minecraft:redstone"), false, text.getText(), TEXT);
            line.tooltip.add(text.getText());
            ioLines.add(line);
            return null;
        }
        Slot slot = new Slot(RecipePageLayout.Cell.slot(), part);
        slot.catalyst = catalyst;
        slot.output = output;
        if (amount == null) slot.amountText = "?";
        if (!holdsNotes(part)) slot.tooltip.addAll(notes);
        return slot;
    }

    /** Whether the part was built with the notes in its own tooltip; essentia shown as an item was not. */
    private static boolean holdsNotes(RecipeLayoutPart<?> part) {
        return part instanceof LayoutPartFluid
            || part instanceof LayoutPartItem item && item.getStack() instanceof PositionedStackAdv;
    }

    private Slot picture(String pattern, String text, boolean output) {
        Slot slot = new Slot(RecipePageLayout.Cell.big(), null);
        slot.pattern = pattern;
        slot.output = output;
        slot.tooltip.add(text);
        slot.tooltip
            .add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("diymultiblock.nei.structure_io.open"));
        return slot;
    }

    private static RecipeLayoutPart<?> fluidPart(FluidStack fluid, Long amount, List<String> notes) {
        if (fluid == null) return null;
        FluidStack shown = fluid.copy();
        if (amount != null) shown.amount = (int) Math.min(Integer.MAX_VALUE, amount);
        return new LayoutPartFluid(new PositionedFluidTank(shown, new Rectangle(0, 0, 16, 16)).addToTooltip(notes));
    }

    private static ItemStack withSize(ItemStack stack, Long amount) {
        ItemStack copy = stack.copy();
        copy.stackSize = amount == null ? 1 : (int) Math.max(1, Math.min(Integer.MAX_VALUE, amount));
        return copy;
    }

    /**
     * The amount at this tier; the plain amount when there is no expression; null when the
     * expression reads the machine. The expression goes into the notes (N7).
     */
    private Long amount(IExpression expression, long plain, NeiTierPreview preview, List<String> notes) {
        if (expression == null) return plain;
        Long value = preview.evaluate(expression);
        notes.add(grey("diymultiblock.nei.amount_expression", expression));
        if (value == null) notes.add(grey("diymultiblock.nei.depends_on_machine"));
        return value;
    }

    private String energyText(IExpression expression, int plain, boolean perTick, NeiTierPreview preview) {
        Long value = expression == null ? Long.valueOf(plain) : preview.evaluate(expression);
        String amount = value != null ? String.valueOf(value) : String.valueOf(expression);
        return perTick ? StatCollector.translateToLocalFormatted("diymultiblock.nei.energy_per_tick", amount, workValue)
            : StatCollector.translateToLocalFormatted("diymultiblock.nei.energy_total", amount);
    }

    /** Work and the seconds it takes at speed 1 (N14); the expression when the tier cannot settle it. */
    private void buildWork(NeiTierPreview preview) {
        IExpression expression = recipe.getDurationExpression();
        Long work = expression == null ? Long.valueOf(recipe.getDuration()) : preview.evaluate(expression);
        if (work == null) {
            workValue = String.valueOf(expression);
            workSeconds = null;
            workTooltip.add(grey("diymultiblock.nei.work_expression", expression));
            workTooltip.add(grey("diymultiblock.nei.depends_on_machine"));
        } else {
            workValue = String.valueOf(work);
            workSeconds = plain(work / 20.0);
            if (expression != null && !(expression.toString()
                .equals(workValue))) workTooltip.add(grey("diymultiblock.nei.work_expression", expression));
        }
        workTooltip.add(grey("diymultiblock.nei.work_speed"));
    }

    private String workLine1() {
        return StatCollector.translateToLocalFormatted("diymultiblock.nei.work", workValue);
    }

    private String workLine2() {
        return workSeconds == null ? ""
            : StatCollector.translateToLocalFormatted("diymultiblock.nei.work_seconds", workSeconds);
    }

    private String workOneLine() {
        return workSeconds == null ? workLine1()
            : StatCollector.translateToLocalFormatted("diymultiblock.nei.work_with_seconds", workValue, workSeconds);
    }

    private void buildInfo(NeiTierPreview preview, List<Line> ioLines) {
        // Energy leads the information lines (NR-2)
        for (String energy : energyIn) {
            Line line = new Line(null, false, energy, TEXT);
            line.tooltip.add(EnumChatFormatting.RED + StatCollector.translateToLocal("diymultiblock.nei.energy_in"));
            lines.add(line);
        }
        for (String energy : energyOut) {
            Line line = new Line(null, false, energy, TEXT);
            line.tooltip.add(EnumChatFormatting.RED + StatCollector.translateToLocal("diymultiblock.nei.energy_out"));
            lines.add(line);
        }
        for (Map.Entry<String, Integer> required : recipe.getRequiredComponentTiers()
            .entrySet()) {
            // Components are named by the author, so most have no lang entry and come back as the key
            String translated = StatCollector.translateToLocal("diymultiblock.component." + required.getKey());
            String component = translated.startsWith("diymultiblock.component.") ? required.getKey() : translated;
            Line line = new Line(
                NeiIcons.stack("minecraft:anvil"),
                false,
                StatCollector.translateToLocalFormatted("diymultiblock.nei.info.tier", component, required.getValue()),
                TEXT);
            line.tooltip.add(
                EnumChatFormatting.GRAY + "\"requiredTier\": { \""
                    + required.getKey()
                    + "\": "
                    + required.getValue()
                    + " }");
            lines.add(line);
        }

        NeiDimensionIcons dimensions = dimensionIcons();
        for (ICondition condition : recipe.getConditions()) {
            lines.add(conditionLine(condition, preview, dimensions));
        }
        lines.addAll(ioLines);
        // A decorator with outputs explains itself in their tooltips; the rest get a line
        for (RecipeDecorator decorator : NeiRecipeOutputs.decorators(recipe)) {
            if (!decorator.getPossibleOutputs()
                .isEmpty()) continue;
            for (DecoratorDescription description : decorator.describe()) {
                // Catalysts already stand among the inputs with their own frame
                if (description.getKey()
                    .equals("diymultiblock.nei.decorator.requirement.catalysts")) continue;
                String text = format(description);
                Line line = new Line(NeiIcons.stack("minecraft:book"), false, text, TEXT);
                line.tooltip.add(text);
                lines.add(line);
            }
        }
    }

    private Line conditionLine(ICondition condition, NeiTierPreview preview, NeiDimensionIcons dimensions) {
        if (condition instanceof DimensionCondition dimension) {
            List<Integer> ids = dimension.getAllowedDimensions();
            List<String> names = new ArrayList<>();
            for (int id : ids) names.add(dimensions.name(id, NeiRecipePage::forgeDimensionName));
            String icon = ids.isEmpty() ? null : dimensions.icon(ids.get(0));
            ItemStack stack = NeiIcons.stack(icon);
            Line line = new Line(stack, stack == null, String.join(", ", names), TEXT);
            line.tooltip.add(
                GameTranslator.resolve(LangText.key("diymultiblock.condition.dimension", String.join(", ", names))));
            return line;
        }
        Boolean met = preview.isMet(condition);
        int color = met == null ? TEXT : met ? MET : UNMET;
        String text = GameTranslator.resolve(condition.describe());
        Line line = new Line(NeiIcons.stack(conditionIcon(condition)), false, text, color);
        line.tooltip.add(text);
        if (met != null) {
            line.tooltip.add(grey(met ? "diymultiblock.nei.condition_met" : "diymultiblock.nei.condition_unmet", tier));
        }
        return line;
    }

    /** Forge's own name for a dimension this client has registered, else null. */
    private static String forgeDimensionName(int id) {
        try {
            if (!DimensionManager.isDimensionRegistered(id)) return null;
            return DimensionManager.createProviderFor(id)
                .getDimensionName();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static String conditionIcon(ICondition condition) {
        switch (DescribedCondition.unwrap(condition)
            .getClass()
            .getSimpleName()) {
            case "WeatherCondition":
                return "minecraft:water_bucket";
            case "BiomeCondition":
            case "BiomePatternCondition":
                return "minecraft:sapling";
            case "BlockCondition":
            case "BlockBelowCondition":
            case "OffsetCondition":
                return "minecraft:stone";
            default:
                return "minecraft:comparator";
        }
    }

    // ---------------------------------------------------------------- drawing

    public void drawBackground() {
        // NEI saves no colour between recipes, so the previous recipe's last text colour would
        // darken this one's slots (DC9-3).
        GL11.glColor4f(1, 1, 1, 1);
        for (Slot slot : slots) {
            Rectangle at = slot.cell.bounds();
            if (slot.pattern != null) {
                drawPicture(slot, at);
                continue;
            }
            if (!(slot.part instanceof LayoutPartItem)) RecipeHandlerBase.drawItemSlot(at.x, at.y);
            slot.part.draw(Minecraft.getMinecraft());
            if (slot.catalyst) NeiIcons.drawDashedFrame(at.x, at.y, at.width, at.height, CATALYST);
        }
        drawEnergyBar(layout.inputs.energyBarAt);
        drawEnergyBar(layout.outputs.energyBarAt);
        if (manaIn != null) manaIn.draw();
        if (manaOut != null) manaOut.draw();

        Minecraft.getMinecraft().renderEngine.bindTexture(FURNACE);
        net.minecraft.client.renderer.OpenGlHelper.glBlendFunc(770, 771, 1, 0);
        GuiDraw.drawTexturedModalRect(layout.arrow.x, layout.arrow.y, 80, 35, 22, 15);

        for (int i = 0; i < machines.size(); i++) {
            Rectangle at = layout.machines.get(i);
            NeiIcons.drawItem(machineIcon(machines.get(i)), at.x, at.y, at.width);
        }
        for (Line line : lines) {
            if (line.globe) NeiIcons.drawGlobe(0, line.y, LINE_ICON);
            else if (line.icon != null) NeiIcons.drawItem(line.icon, 0, line.y, LINE_ICON);
        }
        if (tierShown) {
            drawButton(tierDown);
            drawButton(tierUp);
        }
    }

    private static void drawButton(Rectangle at) {
        GuiDraw.drawRect(at.x, at.y, at.width, at.height, 0xFF555555);
        GuiDraw.drawRect(at.x, at.y, at.width - 1, at.height - 1, 0xFFFFFFFF);
        GuiDraw.drawRect(at.x + 1, at.y + 1, at.width - 2, at.height - 2, 0xFFA8A8A8);
    }

    private void drawPicture(Slot slot, Rectangle at) {
        GuiDraw.drawRect(at.x, at.y, at.width, at.height, 0xFF373737);
        GuiDraw.drawRect(at.x + 1, at.y + 1, at.width - 1, at.height - 1, 0xFFFFFFFF);
        GuiDraw.drawRect(at.x + 1, at.y + 1, at.width - 2, at.height - 2, 0xFF2B2B33);
        boolean drawn = false;
        if (Mods.BlockRenderer6343.isLoaded()) {
            int[] origin = NeiIcons.screenOrigin();
            float yaw = NeiIcons.turningYaw(openedAt);
            drawn = NeiStructurePicture
                .draw(slot.pattern, origin[0] + at.x + 1, origin[1] + at.y + 1, at.width - 2, at.height - 2, yaw);
        }
        if (!drawn) {
            ItemStack icon = firstBlockOf(slot.pattern);
            if (icon != null) NeiIcons.drawItem(icon, at.x + 10, at.y + 10, 16);
            else if (clearsOnly(slot.pattern)) GuiDraw.drawStringC(
                StatCollector.translateToLocal("diymultiblock.nei.structure_io.air"),
                at.x + at.width / 2,
                at.y + at.height / 2 - 4,
                0xAAAAAA,
                false);
        }
    }

    /** A pattern that only clears cells has no block to draw (NR-18). */
    private static boolean clearsOnly(String patternName) {
        StructurePattern pattern = StructurePatternLoader.getInstance()
            .get(patternName);
        return pattern != null && pattern.previewBlocks()
            .isEmpty() && pattern.clearedCells() > 0;
    }

    private static ItemStack firstBlockOf(String patternName) {
        StructurePattern pattern = StructurePatternLoader.getInstance()
            .get(patternName);
        if (pattern == null) return null;
        for (StructurePattern.PreviewBlock block : pattern.previewBlocks()) {
            ItemStack stack = NeiIcons.stack(block.blockId);
            if (stack != null) return stack;
        }
        return null;
    }

    private static void drawEnergyBar(Rectangle at) {
        if (at == null) return;
        DMBGuiTextures.ENERGY_BAR_BACKGROUND.draw(at.x, at.y, at.width, at.height);
        DMBGuiTextures.ENERGY_BAR_FOREGROUND.draw(at.x, at.y, at.width, at.height);
    }

    public void drawForeground() {
        GuiDraw.drawString(shownName, layout.name.x, layout.name.y, TEXT, false);
        if (tierShown) {
            GuiDraw.drawString("<", tierDown.x + 2, tierDown.y + 1, 0x222222, false);
            GuiDraw.drawString(">", tierUp.x + 3, tierUp.y + 1, 0x222222, false);
            String label = "T" + tier;
            int mid = (tierDown.x + tierDown.width + tierUp.x) / 2;
            GuiDraw.drawString(label, mid - NeiIcons.width(label) / 2, layout.tierControls.y + 2, TEXT, false);
        }
        Rectangle work = layout.workText;
        if (layout.workTextInInfo) {
            GuiDraw.drawString(workOneLine(), work.x + LINE_TEXT_X, work.y, SUBTLE, false);
        } else if (work != null) {
            drawCentered(workLine1(), work.x + work.width / 2, work.y);
            drawCentered(workLine2(), work.x + work.width / 2, work.y + 9);
        }
        int textWidth = RecipePageLayout.WIDTH - LINE_TEXT_X;
        for (Line line : lines) {
            GuiDraw.drawString(NeiIcons.fit(line.text, textWidth), LINE_TEXT_X, line.y + 1, line.color, false);
        }
        for (Slot slot : slots) {
            Rectangle at = slot.cell.bounds();
            if (slot.badge != null) NeiIcons.drawFittedText(slot.badge, at.x + 1, at.y + 1, at.width - 2, BADGE);
            if (slot.catalyst) NeiIcons.drawFittedText("C", at.x + 1, at.y + at.height - 8, at.width - 2, 0x88FF88);
            // As large as the "%" badge (NR-6)
            if (slot.amountText != null) {
                NeiIcons.drawCornerText(slot.amountText, at.x + at.width - 1, at.y + at.height, 0xFFFFFF);
            }
        }
    }

    private static void drawCentered(String text, int centerX, int y) {
        if (text.isEmpty()) return;
        GuiDraw.drawString(text, centerX - NeiIcons.width(text) / 2, y, SUBTLE, false);
    }

    // ---------------------------------------------------------------- tooltips and clicks

    public void tooltip(Point mouse, List<String> tip) {
        if (layout.name.contains(mouse) && !shownName.equals(name)) tip.add(name);
        if (tierShown && layout.tierControls.contains(mouse)) {
            tip.add(StatCollector.translateToLocalFormatted("diymultiblock.nei.tier_picker", tier));
            tip.add(grey("diymultiblock.nei.tier_picker.how"));
        }
        for (int i = 0; i < machines.size(); i++) {
            if (!layout.machines.get(i)
                .contains(mouse)) continue;
            tip.add(machineName(machines.get(i)));
            tip.add(grey("diymultiblock.nei.machine.open"));
        }
        if (layout.arrow.contains(mouse) || layout.workText != null && layout.workText.contains(mouse)) {
            tip.add(workOneLine());
            tip.addAll(workTooltip);
        }
        if (contains(layout.inputs.energyBarAt, mouse)) tip.addAll(energyIn);
        if (contains(layout.outputs.energyBarAt, mouse)) tip.addAll(energyOut);
        if (manaIn != null && manaIn.getPosition()
            .contains(mouse)) {
            manaIn.handleTooltip(tip);
            tip.addAll(manaInNotes);
        }
        if (manaOut != null && manaOut.getPosition()
            .contains(mouse)) {
            manaOut.handleTooltip(tip);
            tip.addAll(manaOutNotes);
        }
        for (Line line : lines) {
            if (mouse.y >= line.y && mouse.y < line.y + RecipePageLayout.LINE_HEIGHT) tip.addAll(line.tooltip);
        }
        for (Slot slot : slots) {
            if (!slot.cell.bounds()
                .contains(mouse)) continue;
            if (slot.part instanceof LayoutPartFluid || slot.part instanceof LayoutPartRenderer) {
                slot.part.handleTooltip(mouse, tip);
            }
            if (!(slot.part instanceof LayoutPartItem)) tip.addAll(slot.tooltip);
        }
    }

    /** Lines NEI adds under an item's own tooltip: chance and decorator notes, and the NBT (C3). */
    public void itemTooltip(Point mouse, ItemStack stack, List<String> tip) {
        for (Slot slot : slots) {
            if (!(slot.part instanceof LayoutPartItem) || !slot.cell.bounds()
                .contains(mouse)) continue;
            tip.addAll(slot.tooltip);
            if (slot.output) NeiNbtTooltip.add(stack, tip);
        }
    }

    public Click click(Point mouse, int button) {
        if (tierShown && tierDown.contains(mouse)) return stepTier(-1);
        if (tierShown && tierUp.contains(mouse)) return stepTier(1);
        for (int i = 0; i < machines.size(); i++) {
            if (layout.machines.get(i)
                .contains(mouse)) {
                clickedStructure = machines.get(i);
                return Click.STRUCTURE_PAGE;
            }
        }
        for (Slot slot : slots) {
            if (slot.pattern != null && slot.cell.bounds()
                .contains(mouse)) {
                clickedPattern = slot.pattern;
                return Click.STRUCTURE_IO_PAGE;
            }
        }
        if (layout.arrow.contains(mouse)) return button == 0 ? Click.ALL_RECIPES : Click.ALL_USES;
        return Click.NONE;
    }

    private Click stepTier(int step) {
        int next = Math.max(tierMin, Math.min(tierMax, tier + step));
        if (next == tier) return Click.REDRAWN;
        tier = next;
        build();
        return Click.REDRAWN;
    }

    public Map<String, Integer> tiersForPreview() {
        return recipe.getRequiredComponentTiers();
    }

    /** Named spots on the page for {@link NeiShots}: the tier buttons, machines, arrow, slots and lines. */
    Map<String, Point> probePoints() {
        Map<String, Point> points = new LinkedHashMap<>();
        if (tierShown) {
            points.put("tierDown", centre(tierDown));
            points.put("tierUp", centre(tierUp));
        }
        for (int i = 0; i < layout.machines.size(); i++) points.put("machine" + i, centre(layout.machines.get(i)));
        points.put("arrow", centre(layout.arrow));
        if (layout.inputs.energyBarAt != null) points.put("energyIn", centre(layout.inputs.energyBarAt));
        for (int i = 0; i < slots.size(); i++) {
            Slot slot = slots.get(i);
            points.put((slot.output ? "out" : "in") + i, centre(slot.cell.bounds()));
        }
        for (int i = 0; i < lines.size(); i++) points.put("line" + i, new Point(LINE_TEXT_X + 4, lines.get(i).y + 4));
        return points;
    }

    /** The stack drawn in the slot under {@code mouse}, for {@link NeiShots}. */
    ItemStack stackAt(Point mouse) {
        for (Slot slot : slots) {
            if (slot.part instanceof LayoutPartItem item && slot.cell.bounds()
                .contains(mouse)) {
                return item.getStack().item;
            }
        }
        return null;
    }

    private static Point centre(Rectangle rect) {
        return new Point(rect.x + rect.width / 2, rect.y + rect.height / 2);
    }

    // ---------------------------------------------------------------- helpers

    private static NeiDimensionIcons dimensions;

    private static NeiDimensionIcons dimensionIcons() {
        if (dimensions == null) dimensions = NeiDimensionIcons.load(MachineryModule.getConfigDir());
        return dimensions;
    }

    /** Drops what was read from the config and the built 3D scenes, for a reload. */
    public static void forgetCaches() {
        dimensions = null;
        if (Mods.BlockRenderer6343.isLoaded()) NeiStructurePicture.clear();
    }

    /** The structure's own icon (N15), else its blueprint. */
    public static ItemStack machineIcon(String structure) {
        IStructureEntry entry = StructureManager.getInstance()
            .getCustomStructure(structure);
        ItemStack icon = entry == null ? null : NeiIcons.stack(entry.getIcon());
        return icon != null ? icon : blueprint(structure);
    }

    public static ItemStack blueprint(String structure) {
        return ItemMachineBlueprint.createBlueprint(MachineryItems.MACHINE_BLUEPRINT.getItem(), structure);
    }

    private static String machineName(String structure) {
        IStructureEntry entry = StructureManager.getInstance()
            .getCustomStructure(structure);
        return entry != null && entry.getDisplayName() != null ? entry.getDisplayName() : structure;
    }

    private static boolean contains(Rectangle rect, Point point) {
        return rect != null && rect.contains(point);
    }

    private static String grey(String key, Object... args) {
        return EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(key, args);
    }

    private static String plain(double value) {
        double rounded = Math.round(value * 10) / 10.0;
        return rounded == Math.rint(rounded) ? String.valueOf((long) rounded)
            : String.format(Locale.ROOT, "%.1f", rounded);
    }

    /** Translates a description, its nested descriptions first. */
    static String format(DecoratorDescription description) {
        Object[] args = description.getArgs();
        for (int i = 0; i < args.length; i++) {
            if (args[i] instanceof DecoratorDescription nested) args[i] = format(nested);
            else if (args[i] instanceof LangText text) args[i] = GameTranslator.resolve(text);
        }
        return StatCollector.translateToLocalFormatted(description.getKey(), args);
    }
}
