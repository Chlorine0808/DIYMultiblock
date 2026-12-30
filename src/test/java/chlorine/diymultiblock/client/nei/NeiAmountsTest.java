package chlorine.diymultiblock.client.nei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.recipe.io.EssentiaInput;
import chlorine.diymultiblock.api.recipe.io.EssentiaOutput;
import chlorine.diymultiblock.api.recipe.io.GasInput;
import chlorine.diymultiblock.api.recipe.io.GasOutput;
import chlorine.diymultiblock.api.recipe.io.IRecipeInput;
import chlorine.diymultiblock.api.recipe.io.IRecipeOutput;
import chlorine.diymultiblock.api.recipe.io.ManaInput;
import chlorine.diymultiblock.api.recipe.io.ManaOutput;
import chlorine.diymultiblock.api.recipe.io.VisInput;
import chlorine.diymultiblock.api.recipe.io.VisOutput;

/**
 * Gas, vis and essentia written as "tier * 10" used to be drawn with the 0 the recipe keeps beside an expression,
 * whatever tier the player picked (N1). The recipe itself must come out untouched: NEI shares it with the machine.
 */
class NeiAmountsTest {

    private static final NeiTierPreview TIER_3 = new NeiTierPreview(3);

    private static JsonObject json(String text) {
        return new JsonParser().parse(text.replace('\'', '"'))
            .getAsJsonObject();
    }

    private static <T extends IRecipeInput> T at(T in) {
        @SuppressWarnings("unchecked")
        T shown = (T) NeiAmounts.with(in, TIER_3.evaluate(in.getAmountExpression()));
        assertNotSame(in, shown);
        assertEquals(
            "tier * 10",
            in.getAmountExpression()
                .toString()
                .replaceAll("[()]", ""));
        return shown;
    }

    private static <T extends IRecipeOutput> T at(T out) {
        @SuppressWarnings("unchecked")
        T shown = (T) NeiAmounts.with(out, TIER_3.evaluate(out.getAmountExpression()));
        assertNotSame(out, shown);
        return shown;
    }

    @Test
    void theAmountDrawnIsTheOneAtThePickedTier() {
        GasInput gas = GasInput.fromJson(json("{'gas':'oxygen','amount':'tier * 10'}"));
        assertEquals(30, at(gas).getAmount());
        assertEquals("oxygen", at(gas).getGasName());
        assertEquals(0, gas.getAmount());

        assertEquals(30, at(VisInput.fromJson(json("{'vis':'ignis','amount':'tier * 10'}"))).getAmount());
        assertEquals(30, at(EssentiaInput.fromJson(json("{'essentia':'ignis','amount':'tier * 10'}"))).getAmount());
        assertEquals(30, at(GasOutput.fromJson(json("{'gas':'oxygen','amount':'tier * 10'}"))).getAmount());
        assertEquals(30, at(VisOutput.fromJson(json("{'vis':'ignis','amount':'tier * 10'}"))).getAmountCentiVis());
        assertEquals(30, at(EssentiaOutput.fromJson(json("{'essentia':'ignis','amount':'tier * 10'}"))).getAmount());
    }

    /** The tier buttons appear when an amount expression is tier-only, so mana has to hand its expression out too. */
    @Test
    void manaHandsOutItsExpression() {
        assertTrue(
            NeiTierPreview.isTierOnly(
                ManaInput.fromJson(json("{'mana':'tier * 10'}"))
                    .getAmountExpression()));
        assertTrue(
            NeiTierPreview.isTierOnly(
                ManaOutput.fromJson(json("{'mana':'tier * 10'}"))
                    .getAmountExpression()));
    }
}
