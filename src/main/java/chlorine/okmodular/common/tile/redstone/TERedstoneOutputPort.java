package chlorine.okmodular.common.tile.redstone;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.IIcon;
import net.minecraftforge.common.util.ForgeDirection;

import chlorine.okmodular.api.enums.EnumIO;
import chlorine.okmodular.api.modular.IVisitablePort;
import chlorine.okmodular.api.modular.port.IRedstoneOutputPort;
import chlorine.okmodular.api.recipe.visitor.IRecipeVisitor;
import chlorine.okmodular.client.util.IconRegistry;
import chlorine.okmodular.common.block.AbstractPortBlock;
import chlorine.okmodular.core.persist.nbt.NBTPersist;
import chlorine.okmodular.core.tileentity.AbstractTE;

/** A port that gives out the redstone signal its controller's {@code redstoneOutputs} decide. */
public class TERedstoneOutputPort extends AbstractTE implements IVisitablePort, IRedstoneOutputPort {

    public static final String OVERLAY = "overlay_redstoneoutput";

    /** Only picks the casing texture; the signal does not depend on it. */
    @NBTPersist
    protected int tier = 0;

    private final RedstoneSignal signal = new RedstoneSignal();

    public TERedstoneOutputPort() {}

    public TERedstoneOutputPort(int tier) {
        this.tier = tier;
    }

    @Override
    public void setRedstoneLevel(int level, boolean strong) {
        if (worldObj == null || worldObj.isRemote) return;
        if (signal.feed(level, strong, worldObj.getTotalWorldTime())) onSignalChanged();
    }

    @Override
    public int getRedstoneLevel() {
        return signal.getLevel();
    }

    @Override
    public boolean isStrong() {
        return signal.isStrong();
    }

    @Override
    public boolean processTasks(boolean redstoneCheckPassed) {
        if (signal.expire(worldObj.getTotalWorldTime())) onSignalChanged();
        return false;
    }

    /** Tells the neighbours, and theirs too, since a strong signal powers through a block. */
    private void onSignalChanged() {
        markDirty();
        worldObj.notifyBlocksOfNeighborChange(xCoord, yCoord, zCoord, getBlockType());
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            worldObj.notifyBlocksOfNeighborChange(
                xCoord + dir.offsetX,
                yCoord + dir.offsetY,
                zCoord + dir.offsetZ,
                getBlockType());
        }
    }

    @Override
    public void writeCommon(NBTTagCompound nbt) {
        super.writeCommon(nbt);
        nbt.setInteger("signalLevel", signal.getLevel());
        nbt.setBoolean("signalStrong", signal.isStrong());
    }

    @Override
    public void readCommon(NBTTagCompound nbt) {
        super.readCommon(nbt);
        signal.load(nbt.getInteger("signalLevel"), nbt.getBoolean("signalStrong"));
    }

    @Override
    public int getTier() {
        return tier;
    }

    @Override
    public void setTier(int tier) {
        this.tier = tier;
    }

    @Override
    public Type getPortType() {
        return Type.REDSTONE;
    }

    @Override
    public Direction getPortDirection() {
        return Direction.OUTPUT;
    }

    @Override
    public void accept(IRecipeVisitor visitor) {
        // Recipes do not reach this port; the structure's redstoneOutputs do.
    }

    @Override
    public EnumIO getIOLimit() {
        return EnumIO.OUTPUT;
    }

    /** Every face gives the signal out. */
    @Override
    public EnumIO getSideIO(ForgeDirection side) {
        return EnumIO.OUTPUT;
    }

    @Override
    public void setSideIO(ForgeDirection side, EnumIO state) {}

    @Override
    public IIcon getTexture(ForgeDirection side, int renderPass) {
        if (renderPass == 1) return IconRegistry.getIcon(OVERLAY);
        return ((AbstractPortBlock<?>) getBlockType()).getBaseIcon(tier);
    }

    @Override
    public boolean isActive() {
        return signal.getLevel() > 0;
    }
}
