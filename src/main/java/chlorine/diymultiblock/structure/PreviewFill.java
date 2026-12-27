package chlorine.diymultiblock.structure;

import java.util.ArrayList;
import java.util.Collection;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.IStructureWalker;

import chlorine.diymultiblock.util.Logger;

/**
 * Sets the cells of a preview that a survival build left empty. That build stops at the first block no
 * item places, such as a redstone wire, and leaves every cell after it out.
 */
public final class PreviewFill<T> implements IStructureWalker<T> {

    /** Whether a cell has no block yet. */
    interface EmptyCell {

        boolean at(World world, int x, int y, int z);
    }

    private final T machine;
    private final ItemStack trigger;
    private final EmptyCell empty;

    public PreviewFill(T machine, ItemStack trigger) {
        this(machine, trigger, World::isAirBlock);
    }

    PreviewFill(T machine, ItemStack trigger, EmptyCell empty) {
        this.machine = machine;
        this.trigger = trigger;
        this.empty = empty;
    }

    @Override
    public boolean visit(IStructureElement<T> element, World world, int x, int y, int z, int a, int b, int c) {
        if (!empty.at(world, x, y, z)) return true;
        try {
            element.placeBlock(machine, world, x, y, z, trigger);
        } catch (RuntimeException | LinkageError e) {
            // A block of another mod may not bear the preview's fake world; the rest is still worth showing.
            Logger.error("The preview leaves out the block at " + a + ", " + b + ", " + c + ": " + e);
        }
        return true;
    }

    /**
     * Ticks each tile once so it draws as it does in a world. One that fails, such as a Mekanism cube, is passed over.
     */
    public static void updateTiles(Collection<TileEntity> tiles) {
        for (TileEntity tile : new ArrayList<>(tiles)) {
            try {
                if (tile.canUpdate()) tile.updateEntity();
            } catch (RuntimeException | LinkageError e) {
                Logger.error(
                    "The preview could not update " + tile.getClass()
                        .getName() + ": " + e);
            }
        }
    }
}
