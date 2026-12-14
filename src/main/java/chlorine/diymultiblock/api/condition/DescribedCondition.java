package chlorine.diymultiblock.api.condition;

import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.text.LangText;

/** A condition shown with its author's own "description"; {@code @key} makes it a lang key. */
public final class DescribedCondition implements ICondition {

    private final ICondition inner;
    private final String description;

    public DescribedCondition(ICondition inner, String description) {
        this.inner = inner;
        this.description = description;
    }

    /** The condition under any description, for code that asks what kind it is. */
    public static ICondition unwrap(ICondition condition) {
        return condition instanceof DescribedCondition described ? described.inner : condition;
    }

    @Override
    public boolean isMet(ConditionContext context) {
        return inner.isMet(context);
    }

    @Override
    public LangText describe() {
        return LangText.author(description);
    }

    @Override
    public void write(JsonObject json) {
        inner.write(json);
        json.addProperty("description", description);
    }

    @Override
    public String toString() {
        return inner.toString();
    }
}
