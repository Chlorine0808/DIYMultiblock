package chlorine.diymultiblock.util;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** Item drops into the world. */
public final class InventoryHelpers {

    private InventoryHelpers() {}

    /** Drops a stack near the block with the same spread and pickup delay as OKCore used. */
    public static void dropItems(World world, ItemStack stack, BlockPos pos) {
        if (world == null || pos == null || stack == null || stack.getItem() == null || stack.stackSize <= 0) return;

        float offsetMultiply = 0.7F;
        double offsetX = (world.rand.nextFloat() * offsetMultiply) + (1.0F - offsetMultiply) * 0.5D;
        double offsetY = (world.rand.nextFloat() * offsetMultiply) + (1.0F - offsetMultiply) * 0.5D;
        double offsetZ = (world.rand.nextFloat() * offsetMultiply) + (1.0F - offsetMultiply) * 0.5D;
        EntityItem entityitem = new EntityItem(
            world,
            pos.getX() + offsetX,
            pos.getY() + offsetY,
            pos.getZ() + offsetZ,
            stack);
        entityitem.delayBeforeCanPickup = 10;

        world.spawnEntityInWorld(entityitem);
    }
}
