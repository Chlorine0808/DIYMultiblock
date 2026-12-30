package chlorine.diymultiblock.common.tile;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.common.tile.fluid.output.TEFluidOutputPortME;
import chlorine.diymultiblock.common.tile.item.output.TEItemOutputPortME;
import cpw.mods.fml.common.Optional;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * AE2 calls {@code getMethods()} on every class that joins its grid, which loads every type the methods name. A type
 * that is missing (WAILA is not installed, or a client class on a dedicated server) then crashes the game as soon as
 * an ME output port is placed. Forge removes such a method if it carries {@code @Optional.Method} or
 * {@code @SideOnly(CLIENT)}.
 */
@DisplayName("ME output ports name no type that can be missing")
class MEPortMethodTypesTest {

    /** What is always there when an ME port is: Java, the game, this mod, its required mods, and AE2. */
    private static final List<String> ALWAYS_THERE = Arrays.asList(
        "java.",
        "javax.",
        "net.minecraft.",
        "net.minecraftforge.",
        "cpw.mods.fml.",
        "com.mojang.",
        "io.netty.",
        "chlorine.diymultiblock.",
        "com.gtnewhorizon.",
        "com.cleanroommc.modularui.",
        "appeng.");

    @Test
    @DisplayName("the ME item output port")
    void itemPort() {
        assertEquals(Collections.emptySet(), unguarded(TEItemOutputPortME.class));
    }

    @Test
    @DisplayName("the ME fluid output port")
    void fluidPort() {
        assertEquals(Collections.emptySet(), unguarded(TEFluidOutputPortME.class));
    }

    private static Set<String> unguarded(Class<?> port) {
        Set<Class<?>> classes = new LinkedHashSet<>();
        collect(port, classes);
        Set<String> found = new TreeSet<>();
        for (Class<?> owner : classes) {
            if (!owner.getName()
                .startsWith("chlorine.")) continue;
            for (Method method : owner.getDeclaredMethods()) {
                Stream.concat(Stream.of(method.getReturnType()), Arrays.stream(method.getParameterTypes()))
                    .map(MEPortMethodTypesTest::element)
                    .filter(type -> canBeMissing(type, method))
                    .forEach(type -> found.add(owner.getSimpleName() + "." + method.getName() + ": " + type.getName()));
            }
        }
        return found;
    }

    private static boolean canBeMissing(Class<?> type, Method method) {
        if (type.isPrimitive()) return false;
        if (clientOnly(type.getAnnotation(SideOnly.class))) return !clientOnly(method.getAnnotation(SideOnly.class));
        return ALWAYS_THERE.stream()
            .noneMatch(type.getName()::startsWith) && !method.isAnnotationPresent(Optional.Method.class);
    }

    private static boolean clientOnly(SideOnly side) {
        return side != null && side.value() == Side.CLIENT;
    }

    private static Class<?> element(Class<?> type) {
        return type.isArray() ? element(type.getComponentType()) : type;
    }

    private static void collect(Class<?> type, Set<Class<?>> into) {
        if (type == null || !into.add(type)) return;
        collect(type.getSuperclass(), into);
        for (Class<?> parent : type.getInterfaces()) collect(parent, into);
    }
}
