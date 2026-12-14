package chlorine.diymultiblock.client.nei;

import java.util.IdentityHashMap;
import java.util.Map;

import chlorine.diymultiblock.api.recipe.core.IModularRecipe;
import chlorine.diymultiblock.api.recipe.decorator.BonusBlockOutputDecorator;
import chlorine.diymultiblock.api.recipe.decorator.BonusOutputDecorator;
import chlorine.diymultiblock.api.recipe.decorator.ChanceRecipeDecorator;
import chlorine.diymultiblock.api.recipe.decorator.PerPositionProbabilityDecorator;
import chlorine.diymultiblock.api.recipe.decorator.RandomBlockOutputDecorator;
import chlorine.diymultiblock.api.recipe.decorator.RecipeDecorator;
import chlorine.diymultiblock.api.recipe.decorator.WeightedRandomDecorator;
import chlorine.diymultiblock.api.recipe.expression.ConstantExpression;
import chlorine.diymultiblock.api.recipe.expression.IExpression;
import chlorine.diymultiblock.api.recipe.io.IRecipeOutput;

/** The chance of each output that is not certain, for the corner badge on its NEI slot (N5). */
public final class NeiOutputChances {

    private NeiOutputChances() {}

    public static final class Chance {

        /** Null when it cannot be worked out without a machine. */
        public final Double percent;
        /** The chance as written, when it is an expression. */
        public final String expression;
        public final RecipeDecorator source;

        Chance(Double percent, String expression, RecipeDecorator source) {
            this.percent = percent;
            this.expression = expression;
            this.source = source;
        }

        public String badge() {
            if (percent == null) return "?%";
            double rounded = Math.round(percent * 10) / 10.0;
            return (rounded == Math.rint(rounded) ? String.valueOf((long) rounded) : String.valueOf(rounded)) + "%";
        }
    }

    /** Keyed by identity: two equal outputs in one recipe are still two slots. */
    public static Map<IRecipeOutput, Chance> of(IModularRecipe recipe, NeiTierPreview tier) {
        Map<IRecipeOutput, Chance> chances = new IdentityHashMap<>();
        for (RecipeDecorator decorator : NeiRecipeOutputs.decorators(recipe)) {
            if (decorator instanceof ChanceRecipeDecorator whole) {
                Chance chance = fromExpression(whole.getChanceExpression(), tier, decorator);
                for (IRecipeOutput output : recipe.getOutputs()) chances.putIfAbsent(output, chance);
            } else if (decorator instanceof BonusOutputDecorator bonus) {
                Chance chance = fromExpression(bonus.getBaseChanceExpression(), tier, decorator);
                for (IRecipeOutput output : bonus.getBonusOutputs()) chances.put(output, chance);
            } else if (decorator instanceof WeightedRandomDecorator weighted) {
                int total = 0;
                for (WeightedRandomDecorator.WeightedOutputEntry entry : weighted.getPool()) total += entry.itemWeight;
                for (WeightedRandomDecorator.WeightedOutputEntry entry : weighted.getPool()) {
                    Double percent = total > 0 ? entry.itemWeight * 100.0 / total : null;
                    chances.put(entry.output, new Chance(percent, null, decorator));
                }
            } else if (decorator instanceof PerPositionProbabilityDecorator perCell) {
                Chance chance = fromExpression(perCell.getChanceExpression(), tier, decorator);
                for (IRecipeOutput output : perCell.getPossibleOutputs()) chances.put(output, chance);
            } else if (decorator instanceof BonusBlockOutputDecorator bonusBlocks) {
                Chance chance = fromExpression(bonusBlocks.getChanceExpression(), tier, decorator);
                for (IRecipeOutput output : bonusBlocks.getPossibleOutputs()) chances.put(output, chance);
            } else if (decorator instanceof RandomBlockOutputDecorator randomBlocks) {
                long total = 0;
                for (RandomBlockOutputDecorator.WeightedBlockOutput entry : randomBlocks.getWeightedOutputs()) {
                    if (entry.weight > 0) total += entry.weight;
                }
                for (RandomBlockOutputDecorator.WeightedBlockOutput entry : randomBlocks.getWeightedOutputs()) {
                    Double percent = total > 0 ? Math.max(0, entry.weight) * 100.0 / total : null;
                    chances.put(entry.output, new Chance(percent, null, decorator));
                }
            }
        }
        return chances;
    }

    private static Chance fromExpression(IExpression chance, NeiTierPreview tier, RecipeDecorator source) {
        if (chance instanceof ConstantExpression) {
            return new Chance(chance.evaluateDouble(null) * 100, null, source);
        }
        Double value = tier.evaluateDouble(chance);
        return new Chance(value == null ? null : value * 100, String.valueOf(chance), source);
    }
}
