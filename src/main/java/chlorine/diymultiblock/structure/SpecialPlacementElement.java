package chlorine.diymultiblock.structure;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.ForgeEventFactory;

import com.gtnewhorizon.structurelib.StructureLibAPI;
import com.gtnewhorizon.structurelib.structure.AutoPlaceEnvironment;
import com.gtnewhorizon.structurelib.structure.IStructureElement;

/**
 * Survival placement of a block that {@link PlacingItem#isSpecial has no item of its own}: StructureLib throws on one.
 * Everything else is left to the wrapped element.
 */
final class SpecialPlacementElement<T> implements IStructureElement<T> {

    /** A lang key of StructureLib, the message its own elements give. */
    private static final String MISSING_BLOCK = "structurelib.autoplace.missing_block";

    private final IStructureElement<T> inner;
    private final Block block;
    private final int meta;

    SpecialPlacementElement(IStructureElement<T> inner, Block block, int meta) {
        this.inner = inner;
        this.block = block;
        this.meta = meta;
    }

    @Override
    public BlocksToPlace getBlocksToPlace(T t, World world, int x, int y, int z, ItemStack trigger,
        AutoPlaceEnvironment env) {
        Item item = PlacingItem.of(block);
        return item == null ? BlocksToPlace.createEmpty() : BlocksToPlace.create(item, 0);
    }

    @Override
    @SuppressWarnings("deprecation")
    public PlaceResult survivalPlaceBlock(T t, World world, int x, int y, int z, ItemStack trigger,
        AutoPlaceEnvironment env) {
        if (check(t, world, x, y, z) || sameSourceStands(world, x, y, z)) return PlaceResult.SKIP;
        Item item = PlacingItem.of(block);
        EntityPlayer actor = env.getActor();
        if (item == null || !StructureLibAPI.isBlockTriviallyReplaceable(world, x, y, z, actor)) {
            return PlaceResult.REJECT;
        }
        ItemStack stack = new ItemStack(item);
        if (!env.getSource()
            .takeOne(stack, true)) {
            if (env.getChatter() != null) env.getChatter()
                .accept(new ChatComponentTranslation(MISSING_BLOCK, stack.func_151000_E()));
            return PlaceResult.REJECT;
        }
        if (!actor.canPlayerEdit(x, y, z, ForgeDirection.UP.ordinal(), stack)) return PlaceResult.REJECT;
        BlockSnapshot before = BlockSnapshot.getBlockSnapshot(world, x, y, z);
        world.setBlock(x, y, z, block, meta, 3);
        if (ForgeEventFactory.onPlayerBlockPlace(actor, before, ForgeDirection.UP)
            .isCanceled()) {
            before.restore(true, false);
            return PlaceResult.REJECT;
        }
        env.getSource()
            .takeOne(stack, false);
        if (item.hasContainerItem(stack)) give(world, actor, item.getContainerItem(stack));
        return PlaceResult.ACCEPT;
    }

    /** A source turns from still to flowing for a moment after a neighbour changes; it needs no second bucket. */
    private boolean sameSourceStands(World world, int x, int y, int z) {
        return PlacingItem.isLiquid(block) && world.getBlock(x, y, z)
            .getMaterial() == block.getMaterial() && world.getBlockMetadata(x, y, z) == meta;
    }

    private static void give(World world, EntityPlayer actor, ItemStack stack) {
        if (actor.inventory.addItemStackToInventory(stack)) return;
        world.spawnEntityInWorld(new EntityItem(world, actor.posX, actor.posY, actor.posZ, stack));
    }

    @Override
    public boolean check(T t, World world, int x, int y, int z) {
        return inner.check(t, world, x, y, z);
    }

    @Override
    public boolean couldBeValid(T t, World world, int x, int y, int z, ItemStack trigger) {
        return inner.couldBeValid(t, world, x, y, z, trigger);
    }

    @Override
    public boolean spawnHint(T t, World world, int x, int y, int z, ItemStack trigger) {
        return inner.spawnHint(t, world, x, y, z, trigger);
    }

    @Override
    public boolean placeBlock(T t, World world, int x, int y, int z, ItemStack trigger) {
        return inner.placeBlock(t, world, x, y, z, trigger);
    }

    @Override
    public List<String> getDescription(T context) {
        return inner.getDescription(context);
    }
}
