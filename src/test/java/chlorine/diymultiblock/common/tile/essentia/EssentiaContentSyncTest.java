package chlorine.diymultiblock.common.tile.essentia;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.common.tile.essentia.input.TEEssentiaInputPort;
import thaumcraft.api.aspects.Aspect;

/**
 * TC3: an input port only synced its contents to the client when something else forced a block update, so
 * Thaumcraft goggles read a stale copy ("aqua 1" while 64 were inside). Any change to the stored essentia must
 * now leave a pending sync that the tick consumes once.
 */
class EssentiaContentSyncTest {

    @Test
    void addingEssentiaLeavesAPendingSync() {
        TEEssentiaInputPort port = new TEEssentiaInputPort();
        assertFalse(port.takeContentSync());

        port.addToContainer(Aspect.WATER, 64);

        assertTrue(port.takeContentSync());
        assertFalse(port.takeContentSync(), "consumed once");
    }

    @Test
    void takingEssentiaLeavesAPendingSync() {
        TEEssentiaInputPort port = new TEEssentiaInputPort();
        port.addToContainer(Aspect.WATER, 64);
        port.takeContentSync();

        assertTrue(port.takeFromContainer(Aspect.WATER, 10));

        assertTrue(port.takeContentSync());
    }

    @Test
    void aChangeThatMovesNothingLeavesNoSync() {
        TEEssentiaInputPort port = new TEEssentiaInputPort();
        port.addToContainer(Aspect.WATER, port.getMaxCapacityPerAspect());
        port.takeContentSync();

        port.addToContainer(Aspect.WATER, 5);
        assertFalse(port.takeFromContainer(Aspect.FIRE, 1));

        assertFalse(port.takeContentSync());
    }
}
