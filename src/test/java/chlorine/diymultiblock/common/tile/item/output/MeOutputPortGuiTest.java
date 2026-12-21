package chlorine.diymultiblock.common.tile.item.output;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.common.util.ForgeDirection;

import org.junit.jupiter.api.Test;

/**
 * TB1: the ME item output port answered a right-click with "not handled", so it had no GUI and the items that pile up
 * in its slots while the network is down could not be seen or taken. A click must open the same GUI as the plain
 * item output port.
 */
class MeOutputPortGuiTest {

    @Test
    void aRightClickOpensTheGui() {
        boolean[] opened = { false };
        TEItemOutputPortME port = new TEItemOutputPortME() {

            @Override
            public void openGui(EntityPlayer player) {
                opened[0] = true;
            }
        };

        assertTrue(port.onBlockActivated(null, null, ForgeDirection.UP, 0f, 0f, 0f));
        assertTrue(opened[0]);
    }
}
