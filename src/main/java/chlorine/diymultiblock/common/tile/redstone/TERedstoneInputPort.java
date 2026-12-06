package chlorine.diymultiblock.common.tile.redstone;

import net.minecraft.util.IIcon;
import net.minecraftforge.common.util.ForgeDirection;

import chlorine.diymultiblock.api.enums.EnumIO;
import chlorine.diymultiblock.api.modular.IVisitablePort;
import chlorine.diymultiblock.api.modular.port.IRedstoneInputPort;
import chlorine.diymultiblock.api.recipe.visitor.IRecipeVisitor;
import chlorine.diymultiblock.client.util.IconRegistry;
import chlorine.diymultiblock.common.block.AbstractPortBlock;
import chlorine.diymultiblock.core.persist.nbt.NBTPersist;
import chlorine.diymultiblock.core.tileentity.AbstractTE;

/** A port that hands the redstone signal reaching it to the machine as {@code redstone_input}. */
public class TERedstoneInputPort extends AbstractTE implements IVisitablePort, IRedstoneInputPort {

    public static final String OVERLAY = "overlay_redstoneinput";

    /** Only picks the casing texture. */
    @NBTPersist
    protected int tier = 0;

    public TERedstoneInputPort() {}

    public TERedstoneInputPort(int tier) {
        this.tier = tier;
    }

    /** Read when asked, so it is never a tick behind the wire next to it. */
    @Override
    public int getReceivedLevel() {
        if (worldObj == null) return 0;
        return Math.min(15, worldObj.getStrongestIndirectPower(xCoord, yCoord, zCoord));
    }

    @Override
    public boolean processTasks(boolean redstoneCheckPassed) {
        return false;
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
        return Direction.INPUT;
    }

    @Override
    public void accept(IRecipeVisitor visitor) {
        // Recipes do not reach this port; expressions read it through redstone_input.
    }

    @Override
    public EnumIO getIOLimit() {
        return EnumIO.INPUT;
    }

    /** Every face takes the signal in. */
    @Override
    public EnumIO getSideIO(ForgeDirection side) {
        return EnumIO.INPUT;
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
        return getReceivedLevel() > 0;
    }
}
