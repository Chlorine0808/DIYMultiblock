package chlorine.diymultiblock.api.condition;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.text.LangText;
import chlorine.diymultiblock.util.GameTranslator;

/**
 * How the logic conditions word themselves in NEI, matching the editor's preview (C14):
 * "(A) and (B)", "(A) or (B)", "not (A)", "nand(A, B)". Outside the game the joining
 * word comes back as its lang key.
 */
class LogicDescriptionTest {

    private static ICondition named(String name) {
        return new ICondition() {

            @Override
            public boolean isMet(ConditionContext context) {
                return true;
            }

            @Override
            public LangText describe() {
                return LangText.literal(name);
            }

            @Override
            public void write(JsonObject json) {}
        };
    }

    @Test
    void andWrapsEachSideAndJoinsWithTheTranslatedWord() {
        assertEquals(
            "(a) diymultiblock.condition.and (b) diymultiblock.condition.and (c)",
            GameTranslator.resolve(new OpAnd(Arrays.asList(named("a"), named("b"), named("c"))).describe()));
    }

    @Test
    void orJoinsTheSameWay() {
        assertEquals(
            "(a) diymultiblock.condition.or (b)",
            GameTranslator.resolve(new OpOr(Arrays.asList(named("a"), named("b"))).describe()));
    }

    @Test
    void notPutsTheTranslatedWordInFront() {
        assertEquals("diymultiblock.condition.not (a)", GameTranslator.resolve(new OpNot(named("a")).describe()));
    }

    @Test
    void theRestReadAsFunctionCalls() {
        assertEquals(
            "nand(a, b)",
            GameTranslator.resolve(new OpNand(Arrays.asList(named("a"), named("b"))).describe()));
        assertEquals("nor(a, b)", GameTranslator.resolve(new OpNor(Arrays.asList(named("a"), named("b"))).describe()));
        assertEquals("xor(a, b)", GameTranslator.resolve(new OpXor(Arrays.asList(named("a"), named("b"))).describe()));
    }
}
