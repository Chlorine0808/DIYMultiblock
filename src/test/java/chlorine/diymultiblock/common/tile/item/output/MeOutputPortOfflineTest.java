package chlorine.diymultiblock.common.tile.item.output;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

/**
 * While the ME network is down (no power, cable pulled) the port keeps what it holds in its slots. Moving it into the
 * cache would leave the slots empty, so the machine would keep producing into a cache with no limit. With full slots
 * the machine waits, as it does on a plain output port. A linked port is left to the in-game check: moving into
 * the cache needs AE2 started.
 */
class MeOutputPortOfflineTest {

    private static final Item ITEM = new Item();

    private static TEItemOutputPortME port(boolean linked) {
        return new TEItemOutputPortME() {

            @Override
            public boolean isActive() {
                return linked;
            }

            @Override
            protected void flushCachedStack() {
                // No grid in a unit test; the cache is what is checked.
            }
        };
    }

    @Test
    void anOfflinePortKeepsItsSlots() {
        TEItemOutputPortME port = port(false);
        port.setInventorySlotContents(0, new ItemStack(ITEM, 5));

        port.transferToMe();

        assertNotNull(port.getStackInSlot(0));
        assertEquals(5, port.getStackInSlot(0).stackSize);
        assertEquals(0, port.getCachedAmount());
    }
}
