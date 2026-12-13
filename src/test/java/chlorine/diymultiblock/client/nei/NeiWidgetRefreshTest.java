package chlorine.diymultiblock.client.nei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Field;

import org.junit.jupiter.api.Test;

/**
 * NR-3-2: NEI 2.8.165 renamed NEIRecipeWidget to widget.RecipeWidget, and the direct reference
 * crashed the game on a tier button. The widget class is now looked up by name.
 */
class NeiWidgetRefreshTest {

    static class Base {

        int lastcycle;
    }

    static class Derived extends Base {
    }

    @Test
    void picksTheFirstClassThatLoads() {
        Class<?> found = NeiWidgetRefresh
            .firstLoadable(new String[] { "no.such.Widget", Derived.class.getName(), Base.class.getName() });
        assertSame(Derived.class, found);
    }

    @Test
    void noClassWhenNoneLoads() {
        assertNull(NeiWidgetRefresh.firstLoadable(new String[] { "no.such.Widget", "no.such.Other" }));
    }

    @Test
    void findsAFieldDeclaredInASuperclass() throws ReflectiveOperationException {
        Field field = NeiWidgetRefresh.field(Derived.class, "lastcycle");
        assertEquals(Base.class, field.getDeclaringClass());
    }
}
