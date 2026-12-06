package chlorine.diymultiblock.common.init;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.block.material.Material;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.core.block.BlockOK;
import chlorine.diymultiblock.core.item.ItemOK;

/**
 * Every block and item of this mod must show up in the creative inventory.
 *
 * Nothing set a tab after the split from OmoshiroiKamo, so none of them could be found there.
 * The base classes set it, so a new block or item gets it without remembering to.
 */
class CreativeTabTest {

    @Test
    void theTabIsNamedAfterTheMod() {
        assertNotNull(DIYMultiblockCreativeTab.TAB);
        assertEquals("diymultiblock", DIYMultiblockCreativeTab.TAB.getTabLabel());
    }

    @Test
    void aBlockIsPutInTheTab() {
        assertSame(DIYMultiblockCreativeTab.TAB, new BlockOK("test_block", Material.iron).getCreativeTabToDisplayOn());
    }

    @Test
    void anItemIsPutInTheTab() {
        assertSame(DIYMultiblockCreativeTab.TAB, new ItemOK("test_item").getCreativeTab());
    }
}
