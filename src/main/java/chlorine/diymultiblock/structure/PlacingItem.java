package chlorine.diymultiblock.structure;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemReed;

/** The item a player places a block with. A cauldron's is not the block's own, and water comes from a bucket. */
public final class PlacingItem {

    private PlacingItem() {}

    /** Null when no item places the block. */
    public static Item of(Block block) {
        Item bucket = bucketOf(block);
        if (bucket != null) return bucket;
        Item own = Item.getItemFromBlock(block);
        if (own != null) return own;
        // Vanilla places cauldrons, brewing stands, flower pots and the like with an ItemReed, and drops the same one.
        Item dropped = block.getItemDropped(0, new Random(), 0);
        return dropped instanceof ItemReed ? dropped : null;
    }

    /** Whether StructureLib, which looks only for the block's own item, cannot place the block for a player. */
    static boolean isSpecial(Block block) {
        return isLiquid(block) || Item.getItemFromBlock(block) == null;
    }

    static boolean isLiquid(Block block) {
        return bucketOf(block) != null;
    }

    private static Item bucketOf(Block block) {
        if (block == Blocks.water || block == Blocks.flowing_water) return Items.water_bucket;
        if (block == Blocks.lava || block == Blocks.flowing_lava) return Items.lava_bucket;
        return null;
    }
}
