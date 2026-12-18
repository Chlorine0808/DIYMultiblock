package chlorine.diymultiblock.common.tile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.util.ChunkCoordinates;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.modular.IModularPort;

/**
 * A side structure is checked with the same tracking elements as the main one, so a side structure that matched
 * only part way left its cells, symbols and ports on the machine. The scan's record is taken before the check and
 * put back when the check fails.
 */
class ScanRecordTest {

    private static IModularPort port() {
        return (IModularPort) Proxy.newProxyInstance(
            IModularPort.class.getClassLoader(),
            new Class<?>[] { IModularPort.class },
            (proxy, method, args) -> "equals".equals(method.getName()) ? proxy == args[0]
                : "hashCode".equals(method.getName()) ? System.identityHashCode(proxy) : null);
    }

    private static ChunkCoordinates at(int x) {
        return new ChunkCoordinates(x, 0, 0);
    }

    @Test
    void restoringTakesBackWhatTheFailedCheckAdded() {
        Set<ChunkCoordinates> blocks = new HashSet<>(Arrays.asList(at(1)));
        Map<Character, List<ChunkCoordinates>> symbols = new HashMap<>();
        symbols.put('A', new ArrayList<>(Arrays.asList(at(1))));
        Map<ChunkCoordinates, Character> posToSymbol = new HashMap<>();
        posToSymbol.put(at(1), 'A');
        Map<ChunkCoordinates, int[]> cells = new HashMap<>();
        cells.put(at(1), new int[] { 1, 0, 0 });
        PortManager ports = new PortManager();
        IModularPort mainPort = port();
        ports.addPort(mainPort, true);

        ScanRecord record = ScanRecord.capture(blocks, symbols, posToSymbol, cells, ports);

        blocks.add(at(2));
        symbols.get('A')
            .add(at(2));
        symbols.put('B', new ArrayList<>(Arrays.asList(at(3))));
        posToSymbol.put(at(2), 'A');
        cells.put(at(2), new int[] { 2, 0, 0 });
        ports.addPort(port(), true);
        ports.addPort(port(), false);

        record.restore(blocks, symbols, posToSymbol, cells, ports);

        assertEquals(new HashSet<>(Arrays.asList(at(1))), blocks);
        assertEquals(1, symbols.size());
        assertEquals(Arrays.asList(at(1)), symbols.get('A'));
        assertEquals(1, posToSymbol.size());
        assertEquals(1, cells.size());
        assertEquals(Arrays.asList(mainPort), ports.getInputPorts());
        assertTrue(
            ports.getOutputPorts()
                .isEmpty());
    }
}
