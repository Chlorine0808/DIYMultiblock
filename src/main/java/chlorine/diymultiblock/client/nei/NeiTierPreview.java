package chlorine.diymultiblock.client.nei;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import chlorine.diymultiblock.api.condition.ComparisonCondition;
import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.condition.DescribedCondition;
import chlorine.diymultiblock.api.condition.ICondition;
import chlorine.diymultiblock.api.recipe.context.IRecipeContext;
import chlorine.diymultiblock.api.recipe.core.IMachineState;
import chlorine.diymultiblock.api.recipe.core.ITieredMachine;
import chlorine.diymultiblock.api.recipe.expression.IExpression;
import chlorine.diymultiblock.api.structure.core.IStructureEntry;

/** A machine that has only a tier, for evaluating a recipe's expressions in NEI (N7/N8). */
public final class NeiTierPreview implements IRecipeContext, ITieredMachine {

    /** Functions that give the same answer every time; random() and noise() are left out. */
    private static final Set<String> PURE_FUNCTIONS = new HashSet<>(
        Arrays.asList(
            "abs",
            "ceil",
            "ceiling",
            "floor",
            "sqrt",
            "cbrt",
            "sin",
            "cos",
            "tan",
            "asin",
            "acos",
            "atan",
            "atan2",
            "rad",
            "deg",
            "log",
            "log10",
            "ln",
            "exp",
            "round",
            "fact",
            "sign",
            "npr",
            "perm",
            "permu",
            "permutation",
            "ncr",
            "combi",
            "combination",
            "pow",
            "tetrate",
            "min",
            "max",
            "clamp"));

    /** Read at their base value of 1, the speed N14 quotes times at. */
    private static final Set<String> MULTIPLIERS = new HashSet<>(
        Arrays.asList(
            "speed_multi",
            "speed_multiplier",
            "multiplier_speed",
            "energy_multi",
            "energy_multiplier",
            "multiplier_energy"));

    private static final Pattern QUOTED = Pattern.compile("'[^']*'|\"[^\"]*\"");
    private static final Pattern NAME = Pattern.compile("(?<![0-9.A-Za-z_])[A-Za-z_][A-Za-z0-9_.]*");

    private final int tier;
    private final IMachineState state = new State();

    public NeiTierPreview(int tier) {
        this.tier = tier;
    }

    public int getTier() {
        return tier;
    }

    /** True when the expression reads nothing but the tier, so it has one value per tier. */
    public static boolean isTierOnly(IExpression expression) {
        return expression != null && isTierOnly(expression.toString());
    }

    public static boolean isTierOnly(ICondition condition) {
        return DescribedCondition.unwrap(condition) instanceof ComparisonCondition && isTierOnly(condition.toString());
    }

    private static boolean isTierOnly(String text) {
        Matcher names = NAME.matcher(text);
        while (names.find()) {
            String name = names.group();
            if (name.equals("tier") || name.startsWith("tier.")) continue;
            if (PURE_FUNCTIONS.contains(name) || MULTIPLIERS.contains(name)) continue;
            return false;
        }
        // A quoted argument means a function that looks something up by name
        return !QUOTED.matcher(text)
            .find();
    }

    /** The value at this tier, or null when the expression reads more than the tier. */
    public Long evaluate(IExpression expression) {
        if (!isTierOnly(expression)) return null;
        return (long) Math.floor(expression.evaluateDouble(context()));
    }

    /** Like {@link #evaluate} without rounding, for chances. */
    public Double evaluateDouble(IExpression expression) {
        if (!isTierOnly(expression)) return null;
        return expression.evaluateDouble(context());
    }

    /** Whether the condition holds at this tier, or null when it depends on more than the tier. */
    public Boolean isMet(ICondition condition) {
        if (!isTierOnly(condition)) return null;
        return condition.isMet(context());
    }

    public ConditionContext context() {
        return new ConditionContext(null, 0, 0, 0, this, 0L);
    }

    @Override
    public IMachineState getMachineState() {
        return state;
    }

    @Override
    public int getComponentTier(String componentName) {
        return tier;
    }

    @Override
    public Map<String, Integer> getComponentTiers() {
        return Collections.emptyMap();
    }

    @Override
    public double getSpeedMultiplier() {
        return 1.0;
    }

    @Override
    public double getEnergyMultiplier() {
        return 1.0;
    }

    @Override
    public int getBatchMin() {
        return 1;
    }

    @Override
    public int getBatchMax() {
        return 1;
    }

    @Override
    public IStructureEntry getStructureEntry() {
        return null;
    }

    @Override
    public World getWorld() {
        return null;
    }

    @Override
    public ChunkCoordinates getControllerPos() {
        return null;
    }

    @Override
    public IStructureEntry getCurrentStructure() {
        return null;
    }

    @Override
    public ForgeDirection getFacing() {
        return ForgeDirection.NORTH;
    }

    @Override
    public List<ChunkCoordinates> getSymbolPositions(char symbol) {
        return Collections.emptyList();
    }

    @Override
    public ConditionContext getConditionContext() {
        return context();
    }

    /** Answers the tier and the multipliers; isTierOnly keeps every other reading away. */
    private final class State implements IMachineState {

        @Override
        public int getTier() {
            return tier;
        }

        @Override
        public double getSpeedMultiplier() {
            return 1.0;
        }

        @Override
        public double getEnergyMultiplier() {
            return 1.0;
        }

        @Override
        public int getBatchSize() {
            return 1;
        }

        @Override
        public long getStoredEnergy() {
            return 0;
        }

        @Override
        public long getEnergyCapacity() {
            return 0;
        }

        @Override
        public int getEnergyPerTick() {
            return 0;
        }

        @Override
        public double getProgressPercent() {
            return 0;
        }

        @Override
        public boolean isRunning() {
            return false;
        }

        @Override
        public boolean isWaitingForOutput() {
            return false;
        }

        @Override
        public long getTimePlaced() {
            return 0;
        }

        @Override
        public long getTimeContinuous() {
            return 0;
        }

        @Override
        public int getRecipeProcessedCount() {
            return 0;
        }

        @Override
        public int getRecipeProcessedTypesCount() {
            return 0;
        }

        @Override
        public long getStoredFluid() {
            return 0;
        }

        @Override
        public long getFluidCapacity() {
            return 0;
        }

        @Override
        public long getStoredFluid(String name) {
            return 0;
        }

        @Override
        public long getFluidInput(String name) {
            return 0;
        }

        @Override
        public long getFluidOutputSpace(String name) {
            return 0;
        }

        @Override
        public long getStoredMana() {
            return 0;
        }

        @Override
        public long getManaCapacity() {
            return 0;
        }

        @Override
        public long getStoredGas(String name) {
            return 0;
        }

        @Override
        public long getTotalStoredGas() {
            return 0;
        }

        @Override
        public long getGasCapacity() {
            return 0;
        }

        @Override
        public long getStoredEssentia(String aspect) {
            return 0;
        }

        @Override
        public long getEssentiaCapacity() {
            return 0;
        }

        @Override
        public long getStoredVis(String aspect) {
            return 0;
        }

        @Override
        public long getVisCapacity() {
            return 0;
        }
    }
}
