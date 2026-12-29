package chlorine.diymultiblock.common.tile.essentia;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import chlorine.diymultiblock.api.enums.EnumIO;
import chlorine.diymultiblock.api.modular.IVisitablePort;
import chlorine.diymultiblock.api.modular.port.IEssentiaPort;
import chlorine.diymultiblock.api.recipe.visitor.IRecipeVisitor;
import chlorine.diymultiblock.config.MachineryConfig;
import chlorine.diymultiblock.core.persist.nbt.NBTPersist;
import chlorine.diymultiblock.core.tileentity.AbstractTE;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;

/**
 * Stores multiple Aspects using AspectList with unified 16-tier system.
 */
public abstract class AbstractEssentiaPortTE extends AbstractTE
    implements IVisitablePort, IAspectContainer, IEssentiaPort {

    @NBTPersist
    protected int tier = 0; // 0-15 (display: 1-16)

    @NBTPersist
    protected final EnumIO[] sides = new EnumIO[6];

    protected AspectList aspects = new AspectList();
    @NBTPersist
    protected int maxCapacityPerAspect;

    /** Set when the stored essentia changed and the client copy is out of date. */
    private boolean contentSyncPending;

    public AbstractEssentiaPortTE() {
        // Capacity will be set by setTier() in onBlockPlacedBy or readCommon
        this.maxCapacityPerAspect = 64;
        for (int i = 0; i < 6; i++) {
            sides[i] = getIOLimit();
        }
    }

    @Override
    public int getTier() {
        return tier;
    }

    @Override
    public void setTier(int tier) {
        if (this.tier != tier) {
            this.tier = tier;
            updateEssentiaCapacity();
            markDirty();
        }
    }

    /**
     * Update Essentia capacity based on current tier.
     * Called when tier changes or after NBT load.
     */
    protected void updateEssentiaCapacity() {
        int newCapacity = MachineryConfig.getEssentiaPortCapacity(tier + 1);
        this.maxCapacityPerAspect = newCapacity;
    }

    public abstract EnumIO getIOLimit();

    /** True once per change of the stored essentia, then false until the next change. */
    public boolean takeContentSync() {
        boolean pending = contentSyncPending;
        contentSyncPending = false;
        return pending;
    }

    /** Pushes changed contents to the client, so goggles do not read a stale copy. */
    @Override
    public void doUpdate() {
        super.doUpdate();
        if (!worldObj.isRemote && contentSyncPending && shouldDoWorkThisTick(10) && takeContentSync()) {
            requestRenderUpdate();
        }
    }

    @Override
    public AspectList getAspects() {
        return aspects;
    }

    @Override
    public void setAspects(AspectList aspects) {
        this.aspects = aspects;
        contentSyncPending = true;
        markDirty();
    }

    @Override
    public boolean doesContainerAccept(Aspect tag) {
        return true;
    }

    /** True when at least one more unit of the aspect fits. */
    public boolean hasRoomFor(Aspect tag) {
        return tag != null && aspects.getAmount(tag) < maxCapacityPerAspect;
    }

    @Override
    public int addToContainer(Aspect tag, int amount) {
        int current = aspects.getAmount(tag);
        int space = maxCapacityPerAspect - current;
        int toAdd = Math.min(amount, space);

        if (toAdd > 0) {
            aspects.add(tag, toAdd);
            contentSyncPending = true;
            markDirty();
        }

        return amount - toAdd;
    }

    @Override
    public boolean takeFromContainer(Aspect tag, int amount) {
        if (aspects.getAmount(tag) >= amount) {
            aspects.reduce(tag, amount);
            contentSyncPending = true;
            markDirty();
            return true;
        }
        return false;
    }

    @Override
    @Deprecated
    public boolean takeFromContainer(AspectList ot) {
        for (Aspect aspect : ot.getAspects()) {
            if (aspect != null && aspects.getAmount(aspect) < ot.getAmount(aspect)) {
                return false;
            }
        }
        for (Aspect aspect : ot.getAspects()) {
            if (aspect != null) {
                aspects.reduce(aspect, ot.getAmount(aspect));
            }
        }
        contentSyncPending = true;
        markDirty();
        return true;
    }

    @Override
    public boolean doesContainerContainAmount(Aspect tag, int amount) {
        return aspects.getAmount(tag) >= amount;
    }

    @Override
    @Deprecated
    public boolean doesContainerContain(AspectList ot) {
        for (Aspect aspect : ot.getAspects()) {
            if (aspect != null && aspects.getAmount(aspect) < ot.getAmount(aspect)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public int containerContains(Aspect tag) {
        return aspects.getAmount(tag);
    }

    @Override
    public EnumIO getSideIO(ForgeDirection side) {
        return sides[side.ordinal()];
    }

    @Override
    public void setSideIO(ForgeDirection side, EnumIO state) {
        // Disabled for Essentia ports
    }

    @Override
    public boolean isActive() {
        return getTotalEssentiaAmount() > 0;
    }

    @Override
    public Type getPortType() {
        return Type.ESSENTIA;
    }

    @Override
    public abstract Direction getPortDirection();

    @Override
    public String getLocalizedName() {
        String unlocalizedName = getUnlocalizedName() + ".name";
        String format = StatCollector.translateToLocal(unlocalizedName);
        return String.format(format, getTier() + 1);
    }

    public int getTotalEssentiaAmount() {
        int total = 0;
        for (Aspect aspect : aspects.getAspects()) {
            if (aspect != null) {
                total += aspects.getAmount(aspect);
            }
        }
        return total;
    }

    public int getMaxCapacityPerAspect() {
        return maxCapacityPerAspect;
    }

    /** Room for every aspect held now, each up to its own limit; an empty port counts as one aspect. */
    public long getCapacityOfHeldAspects() {
        int held = 0;
        for (Aspect aspect : aspects.getAspects()) {
            if (aspect != null && aspects.getAmount(aspect) > 0) held++;
        }
        return (long) maxCapacityPerAspect * Math.max(1, held);
    }

    /**
     * Overlay icon used for client-side TESR rendering.
     * Default null means no overlay.
     */
    public IIcon getOverlayIcon(ForgeDirection side) {
        return null;
    }

    @Override
    public void writeCommon(NBTTagCompound root) {
        super.writeCommon(root);

        NBTTagList aspectList = new NBTTagList();
        for (Aspect aspect : aspects.getAspects()) {
            if (aspect != null) {
                NBTTagCompound tag = new NBTTagCompound();
                tag.setString("aspect", aspect.getTag());
                tag.setInteger("amount", aspects.getAmount(aspect));
                aspectList.appendTag(tag);
            }
        }
        root.setTag("aspects", aspectList);
    }

    @Override
    public void readCommon(NBTTagCompound root) {
        if (root.hasKey("tier")) {
            this.tier = root.getInteger("tier");
            updateEssentiaCapacity();
        }
        super.readCommon(root);

        aspects = new AspectList();
        NBTTagList aspectList = root.getTagList("aspects", 10);
        for (int i = 0; i < aspectList.tagCount(); i++) {
            NBTTagCompound tag = aspectList.getCompoundTagAt(i);
            Aspect aspect = Aspect.getAspect(tag.getString("aspect"));
            int amount = tag.getInteger("amount");
            if (aspect != null && amount > 0) {
                aspects.add(aspect, amount);
            }
        }

        if (worldObj != null) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    @Override
    public void accept(IRecipeVisitor visitor) {}
}
