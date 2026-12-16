package chlorine.diymultiblock.structure;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.World;

import com.gtnewhorizon.structurelib.structure.AutoPlaceEnvironment;
import com.gtnewhorizon.structurelib.structure.IItemSource;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.IStructureElementChain;

/**
 * A tiered part that checks against every tier but hints and places one: on a machine blueprint the
 * tier chosen for its component (lowest when none is), on any other trigger the one picked by stack
 * size (one for the lowest, n for the n-th, the highest past the end).
 */
public class TierByTriggerElement<T> implements IStructureElementChain<T> {

    /** The NBT key that marks a machine blueprint; ItemMachineBlueprint writes it. */
    private static final String BLUEPRINT_KEY = "customStructure";

    /** Takes a block out of the world for the one the blueprint chose (C6 P11). */
    @FunctionalInterface
    interface Remover {

        void remove(World world, int x, int y, int z, EntityPlayer actor);
    }

    private final String component;
    private final Remover remover;
    private final IStructureElement<T> checker;
    private final IStructureElement<T>[] tiers;

    /**
     * @param component      the component whose chosen tier the blueprint holds
     * @param checker        the element that decides whether a built block is valid
     * @param tiersAscending one placeable element per tier, lowest first, whose check has no side effects
     */
    public TierByTriggerElement(String component, IStructureElement<T> checker,
        List<IStructureElement<T>> tiersAscending) {
        this(component, checker, tiersAscending, TierByTriggerElement::giveToActor);
    }

    @SuppressWarnings("unchecked")
    TierByTriggerElement(String component, IStructureElement<T> checker, List<IStructureElement<T>> tiersAscending,
        Remover remover) {
        if (tiersAscending.isEmpty()) {
            throw new IllegalArgumentException("a tiered part needs at least one tier");
        }
        this.component = component;
        this.remover = remover;
        this.checker = checker;
        this.tiers = tiersAscending.toArray(new IStructureElement[0]);
    }

    static boolean isBlueprint(ItemStack trigger) {
        return trigger != null && trigger.hasTagCompound()
            && trigger.getTagCompound()
                .hasKey(BLUEPRINT_KEY);
    }

    private IStructureElement<T> pick(ItemStack trigger) {
        int tier;
        if (trigger == null) {
            tier = 1;
        } else if (isBlueprint(trigger)) {
            tier = BuildSettings.fromNbt(
                trigger.getTagCompound()
                    .getCompoundTag(BuildSettings.NBT_KEY))
                .tier(component);
        } else {
            tier = trigger.stackSize;
        }
        return tiers[Math.min(Math.max(tier, 1), tiers.length) - 1];
    }

    @Override
    public IStructureElement<T>[] fallbacks() {
        return tiers;
    }

    @Override
    public boolean check(T t, World world, int x, int y, int z) {
        return checker.check(t, world, x, y, z);
    }

    @Override
    public boolean couldBeValid(T t, World world, int x, int y, int z, ItemStack trigger) {
        return checker.couldBeValid(t, world, x, y, z, trigger);
    }

    @Override
    public List<String> getDescription(T context) {
        return checker.getDescription(context);
    }

    @Override
    public boolean spawnHint(T t, World world, int x, int y, int z, ItemStack trigger) {
        return pick(trigger).spawnHint(t, world, x, y, z, trigger);
    }

    @Override
    public boolean placeBlock(T t, World world, int x, int y, int z, ItemStack trigger) {
        return pick(trigger).placeBlock(t, world, x, y, z, trigger);
    }

    @Override
    public BlocksToPlace getBlocksToPlace(T t, World world, int x, int y, int z, ItemStack trigger,
        AutoPlaceEnvironment env) {
        return pick(trigger).getBlocksToPlace(t, world, x, y, z, trigger, env);
    }

    /**
     * A block of any tier already standing is kept, as the old chain did. The tier elements have no
     * side effects in check, unlike the checker, which collects ports.
     */
    private boolean anyTierStands(T t, World world, int x, int y, int z) {
        for (IStructureElement<T> tier : tiers) {
            if (tier.check(t, world, x, y, z)) {
                return true;
            }
        }
        return false;
    }

    @Override
    @SuppressWarnings("deprecation")
    public PlaceResult survivalPlaceBlock(T t, World world, int x, int y, int z, ItemStack trigger, IItemSource s,
        EntityPlayerMP actor, Consumer<IChatComponent> chatter) {
        if (anyTierStands(t, world, x, y, z)) {
            return PlaceResult.SKIP;
        }
        return pick(trigger).survivalPlaceBlock(t, world, x, y, z, trigger, s, actor, chatter);
    }

    /**
     * A blueprint swaps a block of another tier for the chosen one, but only when the chosen one is
     * carried, so nothing is taken away that cannot be put back. Other triggers keep it.
     */
    @Override
    public PlaceResult survivalPlaceBlock(T t, World world, int x, int y, int z, ItemStack trigger,
        AutoPlaceEnvironment env) {
        IStructureElement<T> picked = pick(trigger);
        if (anyTierStands(t, world, x, y, z)) {
            if (!isBlueprint(trigger) || env == null || picked.check(t, world, x, y, z)) {
                return PlaceResult.SKIP;
            }
            BlocksToPlace need = picked.getBlocksToPlace(t, world, x, y, z, trigger, env);
            if (need == null || need.getPredicate() == null
                || env.getSource()
                    .takeOne(need.getPredicate(), true) == null) {
                return PlaceResult.SKIP;
            }
            if (SurvivalPhases.current() == SurvivalPhases.Phase.NO_SWAPS) return PlaceResult.REJECT_CONTINUE;
            remover.remove(world, x, y, z, env.getActor());
        }
        return picked.survivalPlaceBlock(t, world, x, y, z, trigger, env);
    }

    /** Puts the removed block into the actor's inventory, or drops it where it stood. */
    static void giveToActor(World world, int x, int y, int z, EntityPlayer actor) {
        Block block = world.getBlock(x, y, z);
        Item item = PlacingItem.isLiquid(block) ? null : PlacingItem.of(block);
        ItemStack removed = item == null ? null
            : new ItemStack(item, 1, block.damageDropped(world.getBlockMetadata(x, y, z)));
        world.setBlockToAir(x, y, z);
        if (removed == null) return;
        if (actor != null && actor.inventory.addItemStackToInventory(removed)) return;
        world.spawnEntityInWorld(new EntityItem(world, x + 0.5, y + 0.5, z + 0.5, removed));
    }
}
