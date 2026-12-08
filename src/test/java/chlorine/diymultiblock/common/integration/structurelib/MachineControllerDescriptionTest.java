package chlorine.diymultiblock.common.integration.structurelib;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

/**
 * StructureLib prints the description lines with a for-each loop, so a trigger that names no
 * structure (the hologram projector) must get no lines rather than null (P10).
 */
class MachineControllerDescriptionTest {

    @Test
    void aTriggerWithoutAStructureGetsNoLines() {
        String[] lines = new MachineControllerInfoContainer().getDescription(new ItemStack(new Item()));

        assertNotNull(lines);
        assertEquals(0, lines.length);
    }

    @Test
    void noTriggerGetsNoLines() {
        String[] lines = new MachineControllerInfoContainer().getDescription(null);

        assertNotNull(lines);
        assertEquals(0, lines.length);
    }
}
