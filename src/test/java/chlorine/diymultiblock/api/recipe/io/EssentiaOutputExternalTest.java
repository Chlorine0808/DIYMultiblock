package chlorine.diymultiblock.api.recipe.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.modular.IPortType;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.IAspectContainer;

/**
 * AU21: an external jar that holds another aspect, or refuses this one, must make the output wait instead of letting
 * the write bounce and the rest of the essentia vanish.
 */
class EssentiaOutputExternalTest {

    /** An external container: accepts or not, holds {@code held} of the aspect, fits 64 in all. */
    private static IModularPort jar(boolean accepts, int held, int[] added) {
        return (IModularPort) Proxy.newProxyInstance(
            EssentiaOutputExternalTest.class.getClassLoader(),
            new Class<?>[] { IModularPort.class, IAspectContainer.class },
            (proxy, method, args) -> {
                switch (method.getName()) {
                    case "getPortType":
                        return IPortType.Type.ESSENTIA;
                    case "getPortDirection":
                        return IPortType.Direction.OUTPUT;
                    case "getAssignedIndex":
                        return -1;
                    case "doesContainerAccept":
                        return accepts;
                    case "containerContains":
                        return held;
                    case "addToContainer":
                        int offered = (Integer) args[1];
                        if (!accepts) return offered;
                        int taken = Math.min(offered, 64 - held);
                        added[0] += taken;
                        return offered - taken;
                    default:
                        throw new UnsupportedOperationException(method.getName());
                }
            });
    }

    private static boolean fits(IModularPort port, int amount) {
        List<IModularPort> ports = Collections.singletonList(port);
        return new EssentiaOutput(Aspect.AIR.getTag(), amount).checkCapacity(ports, 1, null);
    }

    @Test
    void aJarThatRefusesTheAspectHasNoRoom() {
        assertFalse(fits(jar(false, 0, new int[1]), 1));
    }

    @Test
    void anAcceptingJarOffersOnlyWhatIsLeftOf64() {
        IModularPort port = jar(true, 60, new int[1]);
        assertTrue(fits(port, 4));
        assertFalse(fits(port, 5));
    }

    @Test
    void applyCountsOnlyWhatTheJarTookAndKeepsOfferingToTheNextPort() {
        int[] first = new int[1];
        int[] second = new int[1];
        List<IModularPort> ports = java.util.Arrays.asList(jar(true, 60, first), jar(true, 0, second));

        new EssentiaOutput(Aspect.AIR.getTag(), 10).apply(ports, 1, null);

        assertEquals(4, first[0]);
        assertEquals(6, second[0]);
    }
}
