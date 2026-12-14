package chlorine.diymultiblock.client.nei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.recipe.core.ModularRecipe;
import chlorine.diymultiblock.api.recipe.decorator.BonusBlockOutputDecorator;
import chlorine.diymultiblock.api.recipe.decorator.BonusOutputDecorator;
import chlorine.diymultiblock.api.recipe.decorator.ChanceRecipeDecorator;
import chlorine.diymultiblock.api.recipe.decorator.PerPositionProbabilityDecorator;
import chlorine.diymultiblock.api.recipe.decorator.RandomBlockOutputDecorator;
import chlorine.diymultiblock.api.recipe.decorator.WeightedRandomDecorator;
import chlorine.diymultiblock.api.recipe.expression.ConstantExpression;
import chlorine.diymultiblock.api.recipe.expression.ExpressionParser;
import chlorine.diymultiblock.api.recipe.io.BlockOutput;
import chlorine.diymultiblock.api.recipe.io.EnergyOutput;
import chlorine.diymultiblock.api.recipe.io.IRecipeOutput;

/** The percentage NEI writes in a slot's top-left corner (N5), worked out from the decorators. */
class NeiOutputChancesTest {

    private static final EnergyOutput OWN = new EnergyOutput(1);
    private static final ModularRecipe BARE = ModularRecipe.builder()
        .registryName("test")
        .recipeGroup("test")
        .name("test")
        .duration(1)
        .addOutput(OWN)
        .build();

    @Test
    void aPlainRecipeHasNoChances() {
        assertTrue(
            NeiOutputChances.of(BARE, new NeiTierPreview(1))
                .isEmpty());
    }

    @Test
    void aBonusOutputCarriesTheBonusChance() {
        EnergyOutput bonus = new EnergyOutput(5);
        BonusOutputDecorator recipe = new BonusOutputDecorator(
            BARE,
            new ConstantExpression(0.3),
            Collections.singletonList(bonus));
        NeiOutputChances.Chance chance = NeiOutputChances.of(recipe, new NeiTierPreview(1))
            .get(bonus);
        assertEquals("30%", chance.badge());
        assertNull(chance.expression, "a plain number needs no expression in the tooltip");
    }

    @Test
    void aWholeRecipeChanceMarksTheRecipesOwnOutputs() {
        ChanceRecipeDecorator recipe = new ChanceRecipeDecorator(BARE, new ConstantExpression(0.125));
        assertEquals(
            "12.5%",
            NeiOutputChances.of(recipe, new NeiTierPreview(1))
                .get(OWN)
                .badge());
    }

    @Test
    void aTierChanceIsWorkedOutAtThePickedTierAndKeepsItsExpression() {
        ChanceRecipeDecorator recipe = new ChanceRecipeDecorator(BARE, ExpressionParser.parseExpression("tier * 0.1"));
        NeiOutputChances.Chance chance = NeiOutputChances.of(recipe, new NeiTierPreview(3))
            .get(OWN);
        assertEquals("30%", chance.badge());
        assertEquals("(tier * 0.1)", chance.expression);
    }

    @Test
    void aChanceThatReadsTheMachineIsAQuestionMark() {
        ChanceRecipeDecorator recipe = new ChanceRecipeDecorator(BARE, ExpressionParser.parseExpression("energy_p"));
        assertEquals(
            "?%",
            NeiOutputChances.of(recipe, new NeiTierPreview(3))
                .get(OWN)
                .badge());
    }

    @Test
    void aWeightedPoolSharesOutTheWeights() {
        EnergyOutput common = new EnergyOutput(2);
        EnergyOutput rare = new EnergyOutput(3);
        WeightedRandomDecorator recipe = new WeightedRandomDecorator(
            BARE,
            Arrays.asList(
                new WeightedRandomDecorator.WeightedOutputEntry(common, 75),
                new WeightedRandomDecorator.WeightedOutputEntry(rare, 25)),
            1);
        Map<IRecipeOutput, NeiOutputChances.Chance> chances = NeiOutputChances.of(recipe, new NeiTierPreview(1));
        assertEquals(
            "75%",
            chances.get(common)
                .badge());
        assertEquals(
            "25%",
            chances.get(rare)
                .badge());
    }

    @Test
    void blockDecoratorsCarryTheirChancesToo() {
        BlockOutput cell = new BlockOutput('L', "minecraft:stone", null, 1);
        BlockOutput bonus = new BlockOutput('L', "minecraft:dirt", null, 1);
        BlockOutput heavy = new BlockOutput('O', "minecraft:sand", null, 1);
        BlockOutput light = new BlockOutput('O', "minecraft:gravel", null, 1);
        RandomBlockOutputDecorator recipe = new RandomBlockOutputDecorator(
            new BonusBlockOutputDecorator(
                new PerPositionProbabilityDecorator(BARE, new ConstantExpression(0.05), 'L', cell),
                new ConstantExpression(0.5),
                Collections.singletonList(bonus)),
            'O',
            null,
            Arrays.asList(
                new RandomBlockOutputDecorator.WeightedBlockOutput(heavy, 3),
                new RandomBlockOutputDecorator.WeightedBlockOutput(light, 1)));
        Map<IRecipeOutput, NeiOutputChances.Chance> chances = NeiOutputChances.of(recipe, new NeiTierPreview(1));
        assertEquals(
            "5%",
            chances.get(cell)
                .badge());
        assertEquals(
            "50%",
            chances.get(bonus)
                .badge());
        assertEquals(
            "75%",
            chances.get(heavy)
                .badge());
        assertEquals(
            "25%",
            chances.get(light)
                .badge());
    }
}
