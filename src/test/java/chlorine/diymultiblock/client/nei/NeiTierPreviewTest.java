package chlorine.diymultiblock.client.nei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.condition.ComparisonCondition;
import chlorine.diymultiblock.api.recipe.expression.ExpressionParser;
import chlorine.diymultiblock.api.recipe.expression.IExpression;

/**
 * NEI has no machine, so N7/N8 evaluate a recipe's expressions against a tier the player
 * picks. Only expressions built from the tier and plain arithmetic can be evaluated that way;
 * anything reading the machine or the world stays as written.
 */
class NeiTierPreviewTest {

    private static IExpression parse(String text) {
        return ExpressionParser.parseExpression(text);
    }

    @Test
    void theTierAndArithmeticAreTierOnly() {
        assertTrue(NeiTierPreview.isTierOnly(parse("tier * 2")));
        assertTrue(NeiTierPreview.isTierOnly(parse("1 + floor(tier / 2)")));
        assertTrue(NeiTierPreview.isTierOnly(parse("max(tier.grade, 3)")));
        assertTrue(NeiTierPreview.isTierOnly(parse("200")));
    }

    @Test
    void theMultipliersCountAsTheirBaseValueOfOne() {
        // N14 shows times at speed 1, so the multipliers are read the same way
        assertTrue(NeiTierPreview.isTierOnly(parse("floor(500 * energy_multi)")));
        assertTrue(NeiTierPreview.isTierOnly(parse("100 / speed_multi")));
    }

    @Test
    void machineStateWorldAndRandomnessAreNot() {
        assertFalse(NeiTierPreview.isTierOnly(parse("energy_p * 10")));
        assertFalse(NeiTierPreview.isTierOnly(parse("var('heat') + 1")));
        assertFalse(NeiTierPreview.isTierOnly(parse("random() * 4")));
        assertFalse(NeiTierPreview.isTierOnly(parse("is_raining")));
        assertFalse(NeiTierPreview.isTierOnly(parse("slice_count('body')")));
    }

    @Test
    void noExpressionIsNotTierOnly() {
        assertFalse(NeiTierPreview.isTierOnly((IExpression) null));
    }

    @Test
    void anExpressionIsEvaluatedAtThePickedTier() {
        NeiTierPreview preview = new NeiTierPreview(3);
        assertEquals(6L, preview.evaluate(parse("tier * 2")));
        assertEquals(4L, preview.evaluate(parse("tier.grade + 1")));
        assertEquals(500L, preview.evaluate(parse("floor(500 * energy_multi)")));
    }

    @Test
    void anExpressionThatReadsTheMachineIsNotEvaluated() {
        assertNull(new NeiTierPreview(3).evaluate(parse("energy_p * 10")));
    }

    @Test
    void aTierComparisonIsDecidedAtThePickedTier() {
        ComparisonCondition atLeastThree = new ComparisonCondition(parse("tier"), parse("3"), ">=");
        assertEquals(Boolean.FALSE, new NeiTierPreview(2).isMet(atLeastThree));
        assertEquals(Boolean.TRUE, new NeiTierPreview(3).isMet(atLeastThree));
    }

    @Test
    void aConditionOnTheWorldIsLeftUndecided() {
        ComparisonCondition raining = new ComparisonCondition(parse("is_raining"), parse("0"), "==");
        assertNull(new NeiTierPreview(3).isMet(raining));
    }
}
