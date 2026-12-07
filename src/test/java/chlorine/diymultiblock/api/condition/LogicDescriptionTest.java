package chlorine.diymultiblock.api.condition;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;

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
            public String getDescription() {
                return name;
            }

            @Override
            public void write(JsonObject json) {}
        };
    }

    @Test
    void andWrapsEachSideAndJoinsWithTheTranslatedWord() {
        assertEquals(
            "(a) diymultiblock.condition.and (b) diymultiblock.condition.and (c)",
            new OpAnd(Arrays.asList(named("a"), named("b"), named("c"))).getDescription());
    }

    @Test
    void orJoinsTheSameWay() {
        assertEquals(
            "(a) diymultiblock.condition.or (b)",
            new OpOr(Arrays.asList(named("a"), named("b"))).getDescription());
    }

    @Test
    void notPutsTheTranslatedWordInFront() {
        assertEquals("diymultiblock.condition.not (a)", new OpNot(named("a")).getDescription());
    }

    @Test
    void theRestReadAsFunctionCalls() {
        assertEquals("nand(a, b)", new OpNand(Arrays.asList(named("a"), named("b"))).getDescription());
        assertEquals("nor(a, b)", new OpNor(Arrays.asList(named("a"), named("b"))).getDescription());
        assertEquals("xor(a, b)", new OpXor(Arrays.asList(named("a"), named("b"))).getDescription());
    }
}
