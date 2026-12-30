package chlorine.diymultiblock.common.item;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

/** The build GUI writes only to the blueprint it was opened from. */
class BlueprintHeldTest {

    private final Item blueprint = new ItemMachineBlueprint();

    @Test
    void acceptsOnlyABlueprintOfTheSameStructure() {
        ItemStack crusher = ItemMachineBlueprint.createBlueprint(blueprint, "crusher");

        assertSame(crusher, ItemMachineBlueprint.ifBlueprintOf(crusher, "crusher"));
        assertNull(ItemMachineBlueprint.ifBlueprintOf(crusher, "smelter"));
        assertNull(ItemMachineBlueprint.ifBlueprintOf(new ItemStack(new Item()), "crusher"));
        assertNull(ItemMachineBlueprint.ifBlueprintOf(null, "crusher"));
    }
}
