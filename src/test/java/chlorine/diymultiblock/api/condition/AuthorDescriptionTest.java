package chlorine.diymultiblock.api.condition;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.text.LangText;

/**
 * A condition may carry the author's own "description" (L1): it replaces the generated text,
 * and one starting with {@code @} is a lang key. The condition itself must behave as without it.
 */
class AuthorDescriptionTest {

    @BeforeAll
    static void registerParsers() {
        Conditions.registerDefaults();
    }

    private static ICondition parse(String json) {
        return ConditionParserRegistry.parse(
            new JsonParser().parse(json)
                .getAsJsonObject());
    }

    @Test
    void theDescriptionReplacesTheGeneratedText() {
        ICondition condition = parse("{ \"weather\": \"rain\", \"description\": \"Needs rain\" }");
        assertEquals(LangText.literal("Needs rain"), condition.describe());
    }

    @Test
    void anAtMakesItALangKey() {
        ICondition condition = parse("{ \"weather\": \"rain\", \"description\": \"@mypack.cond.rain\" }");
        assertEquals(LangText.key("mypack.cond.rain"), condition.describe());
    }

    @Test
    void theConditionUnderneathIsReadAsWithoutIt() {
        ICondition condition = parse("{ \"weather\": \"rain\", \"description\": \"x\" }");
        assertInstanceOf(WeatherCondition.class, DescribedCondition.unwrap(condition));
    }

    @Test
    void theNestedFormTakesADescriptionBesideIt() {
        ICondition condition = parse(
            "{ \"offset\": { \"dx\": 0, \"dy\": -1, \"dz\": 0, \"condition\": { \"weather\": \"rain\" } }, \"description\": \"below\" }");
        assertInstanceOf(OffsetCondition.class, DescribedCondition.unwrap(condition));
        assertEquals(LangText.literal("below"), condition.describe());
    }

    @Test
    void writingKeepsTheDescription() {
        JsonObject json = new JsonObject();
        parse("{ \"weather\": \"rain\", \"description\": \"@k\" }").write(json);
        assertEquals(
            "@k",
            json.get("description")
                .getAsString());
        assertTrue(json.has("weather"));
    }

    @Test
    void withoutADescriptionNothingIsWrapped() {
        ICondition condition = parse("{ \"weather\": \"rain\" }");
        assertSame(condition, DescribedCondition.unwrap(condition));
    }

    @Test
    void aDescriptionAloneIsNotACondition() {
        assertNull(parse("{ \"description\": \"nothing to check\" }"));
    }
}
