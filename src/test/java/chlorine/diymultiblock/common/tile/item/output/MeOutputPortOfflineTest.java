package chlorine.diymultiblock.common.tile.item.output;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

/**
 * While the ME network is down (no power, cable pulled) the port keeps what it holds in its slots. Moving it on
 * would leave the slots empty, so the machine would keep producing without end. With full slots the machine waits, as
 * it does on a plain output port.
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
            protected long sendToNetwork(ItemStack kind, long amount) {
                return 0;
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
    }

    @Test
    void aLinkedPortEmptiesItsSlots() {
        TEItemOutputPortME port = port(true);
        port.setInventorySlotContents(0, new ItemStack(ITEM, 5));

        port.transferToMe();

        assertNull(port.getStackInSlot(0));
    }
}
