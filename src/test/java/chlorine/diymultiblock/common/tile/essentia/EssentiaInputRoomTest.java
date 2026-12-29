package chlorine.diymultiblock.common.tile.essentia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.common.tile.essentia.input.TEEssentiaInputPort;
import thaumcraft.api.aspects.Aspect;

/**
 * AU18: the input port must know whether an aspect still fits before it pulls from a neighbor, otherwise the pulled
 * essentia is lost when the port is full.
 */
class EssentiaInputRoomTest {

    @Test
    void roomRunsOutExactlyAtTheCapacityOfThatAspect() {
        TEEssentiaInputPort port = new TEEssentiaInputPort();
        Aspect aspect = Aspect.AIR;
        int cap = port.getMaxCapacityPerAspect();

        assertTrue(port.hasRoomFor(aspect));
        port.addToContainer(aspect, cap - 1);
        assertTrue(port.hasRoomFor(aspect));
        port.addToContainer(aspect, 1);
        assertFalse(port.hasRoomFor(aspect));
        assertTrue(port.hasRoomFor(Aspect.FIRE), "another aspect has its own room");
    }

    @Test
    void theCapacityGrowsWithEachAspectHeldSoTheFillNeverPassesIt() {
        TEEssentiaInputPort port = new TEEssentiaInputPort();
        int cap = port.getMaxCapacityPerAspect();

        assertEquals(cap, port.getCapacityOfHeldAspects(), "an empty port counts as one aspect");
        port.addToContainer(Aspect.AIR, cap);
        assertEquals(cap, port.getCapacityOfHeldAspects(), "one aspect reads as it always did");
        port.addToContainer(Aspect.FIRE, cap);
        port.addToContainer(Aspect.WATER, cap);
        assertEquals(3L * cap, port.getCapacityOfHeldAspects());
        assertEquals(port.getTotalEssentiaAmount(), port.getCapacityOfHeldAspects(), "full, not three times full");
    }

    @Test
    void noAspectMeansNoRoom() {
        assertFalse(new TEEssentiaInputPort().hasRoomFor(null));
    }
}
