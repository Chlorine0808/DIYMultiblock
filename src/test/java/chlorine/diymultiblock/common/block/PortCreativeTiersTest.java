package chlorine.diymultiblock.common.block;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.config.MachineryConfig;

/**
 * Ports list only the enabled tiers in the creative tab and NEI.
 *
 * The redstone ports listed all 16, and tiers 6 to 15 have no base texture.
 */
class PortCreativeTiersTest {

    private final int savedTierCount = MachineryConfig.enabledTierCount;

    @AfterEach
    void restoreConfig() {
        MachineryConfig.enabledTierCount = savedTierCount;
    }

    @Test
    void redstonePortsListTheEnabledTiers() {
        MachineryConfig.enabledTierCount = 6;

        assertEquals(List.of(0, 1, 2, 3, 4, 5), listedMetas(BlockRedstoneInputPort.create()));
        assertEquals(List.of(0, 1, 2, 3, 4, 5), listedMetas(BlockRedstoneOutputPort.create()));
    }

    @Test
    void theListFollowsTheConfig() {
        MachineryConfig.enabledTierCount = 3;

        assertEquals(List.of(0, 1, 2), listedMetas(BlockItemInputPort.create()));
        assertEquals(List.of(0, 1, 2), listedMetas(BlockRedstoneOutputPort.create()));
    }

    @Test
    void aConfigAboveSixteenStopsAtSixteen() {
        MachineryConfig.enabledTierCount = 99;

        assertEquals(16, listedMetas(BlockRedstoneInputPort.create()).size());
    }

    @Test
    void mePortsListOnlyOne() {
        MachineryConfig.enabledTierCount = 6;

        assertEquals(List.of(0), listedMetas(BlockItemOutputPortME.create()));
    }

    private static List<Integer> listedMetas(AbstractPortBlock<?> block) {
        List<ItemStack> stacks = new ArrayList<>();
        block.getSubBlocks(new Item(), null, stacks);
        List<Integer> metas = new ArrayList<>();
        for (ItemStack stack : stacks) metas.add(stack.getItemDamage());
        return metas;
    }
}
