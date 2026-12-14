package chlorine.diymultiblock.structure;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.World;

import com.gtnewhorizon.structurelib.structure.AutoPlaceEnvironment;
import com.gtnewhorizon.structurelib.structure.IItemSource;
import com.gtnewhorizon.structurelib.structure.IStructureElement;

/**
 * Lets a blueprint's survival build take the machine's own block out of a cell that wants another
 * block, as when a taller form puts body glass where the old cap stood (BG11). The block goes to the
 * builder, and only when the wanted block is carried, or the cell wants air.
 */
public final class OwnBlockSwapElement<T> implements IStructureElement<T> {

    /** Whether the cell holds a block the structure itself is built from. */
    @FunctionalInterface
    public interface OwnBlock {

        boolean at(World world, int x, int y, int z);
    }

    private final IStructureElement<T> inner;
    private final boolean wantsAir;
    private final OwnBlock own;
    private final TierByTriggerElement.Remover remover;

    public OwnBlockSwapElement(IStructureElement<T> inner, boolean wantsAir, OwnBlock own) {
        this(inner, wantsAir, own, TierByTriggerElement::giveToActor);
    }

    OwnBlockSwapElement(IStructureElement<T> inner, boolean wantsAir, OwnBlock own,
        TierByTriggerElement.Remover remover) {
        this.inner = inner;
        this.wantsAir = wantsAir;
        this.own = own;
        this.remover = remover;
    }

    @Override
    @SuppressWarnings("deprecation")
    public PlaceResult survivalPlaceBlock(T t, World world, int x, int y, int z, ItemStack trigger,
        AutoPlaceEnvironment env) {
        SurvivalPhases.Phase phase = SurvivalPhases.current();
        // A cell to place into waits for the placing phase (BG11-2).
        if (phase == SurvivalPhases.Phase.SWAPS_ONLY && !own.at(world, x, y, z)) return PlaceResult.REJECT_CONTINUE;
        PlaceResult first = inner.survivalPlaceBlock(t, world, x, y, z, trigger, env);
        if (first != PlaceResult.REJECT || env == null
            || !TierByTriggerElement.isBlueprint(trigger)
            || !own.at(world, x, y, z)) {
            return first;
        }
        if (!wantsAir) {
            BlocksToPlace need = inner.getBlocksToPlace(t, world, x, y, z, trigger, env);
            if (need == null || need.getPredicate() == null
                || env.getSource()
                    .takeOne(need.getPredicate(), true) == null) {
                return first;
            }
        }
        if (phase == SurvivalPhases.Phase.NO_SWAPS) return PlaceResult.REJECT_CONTINUE;
        remover.remove(world, x, y, z, env.getActor());
        return inner.survivalPlaceBlock(t, world, x, y, z, trigger, env);
    }

    @Override
    @SuppressWarnings("deprecation")
    public PlaceResult survivalPlaceBlock(T t, World world, int x, int y, int z, ItemStack trigger, IItemSource s,
        EntityPlayerMP actor, Consumer<IChatComponent> chatter) {
        return inner.survivalPlaceBlock(t, world, x, y, z, trigger, s, actor, chatter);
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
    public List<String> getDescription(T context) {
        return inner.getDescription(context);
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
    public BlocksToPlace getBlocksToPlace(T t, World world, int x, int y, int z, ItemStack trigger,
        AutoPlaceEnvironment env) {
        return inner.getBlocksToPlace(t, world, x, y, z, trigger, env);
    }
}
