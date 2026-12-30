package chlorine.diymultiblock.common.tile.proxy;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;

import chlorine.diymultiblock.api.enums.EnumIO;
import chlorine.diymultiblock.api.modular.IPortType;
import chlorine.diymultiblock.api.modular.port.IEssentiaPort;
import chlorine.diymultiblock.common.tile.TEMachineController;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;

/**
 * External Essentia Port Proxy.
 * Adapts an external IAspectContainer (Thaumcraft) to be used as a modular port.
 *
 * Design Pattern: Adapter Pattern
 * - Implements IAspectContainer by delegating all calls to the target TileEntity
 * - Uses AbstractExternalProxy for common proxy functionality
 * <p>
 * The target is read as a Thaumcraft jar: one aspect at a time, 64 of it. A jar answers containerContains with 0 and
 * doesContainerAccept with true whatever it holds, so both are answered from getAspects instead.
 */
public class ExternalEssentiaProxy extends AbstractExternalProxy implements IAspectContainer, IEssentiaPort {

    /** What a Thaumcraft jar holds. */
    static final int JAR_CAPACITY = 64;

    private static final String VOID_JAR = "thaumcraft.common.tiles.TileJarFillableVoid";

    public ExternalEssentiaProxy(TEMachineController controller, ChunkCoordinates targetPosition, EnumIO ioMode) {
        super(controller, targetPosition, ioMode);
    }

    @Override
    public IPortType.Type getPortType() {
        return IPortType.Type.ESSENTIA;
    }

    // ========== IAspectContainer Implementation (Delegated) ==========

    @Override
    public AspectList getAspects() {
        return delegate(IAspectContainer.class, IAspectContainer::getAspects, new AspectList());
    }

    @Override
    public void setAspects(AspectList aspects) {
        delegateVoid(IAspectContainer.class, c -> c.setAspects(aspects));
    }

    @Override
    public boolean doesContainerAccept(Aspect tag) {
        return delegate(IAspectContainer.class, c -> c.doesContainerAccept(tag) && !holdsOtherThan(c, tag), false);
    }

    private static boolean holdsOtherThan(IAspectContainer container, Aspect tag) {
        AspectList held = container.getAspects();
        if (held == null) return false;
        for (Aspect aspect : held.getAspects()) {
            if (aspect != null && aspect != tag && held.getAmount(aspect) > 0) return true;
        }
        return false;
    }

    @Override
    public int addToContainer(Aspect tag, int amount) {
        // Nothing reached is nothing taken; answering 0 said all of it was.
        return delegate(IAspectContainer.class, c -> c.addToContainer(tag, amount), amount);
    }

    @Override
    public boolean takeFromContainer(Aspect tag, int amount) {
        return delegate(IAspectContainer.class, c -> c.takeFromContainer(tag, amount), false);
    }

    @Override
    public boolean takeFromContainer(AspectList ot) {
        return delegate(IAspectContainer.class, c -> c.takeFromContainer(ot), false);
    }

    @Override
    public boolean doesContainerContainAmount(Aspect tag, int amount) {
        return delegate(IAspectContainer.class, c -> c.doesContainerContainAmount(tag, amount), false);
    }

    @Override
    public boolean doesContainerContain(AspectList ot) {
        return delegate(IAspectContainer.class, c -> c.doesContainerContain(ot), false);
    }

    @Override
    public int containerContains(Aspect tag) {
        return delegate(IAspectContainer.class, c -> {
            AspectList held = c.getAspects();
            return Math.max(c.containerContains(tag), held == null ? 0 : held.getAmount(tag));
        }, 0);
    }

    /** A void jar takes any amount of its own aspect and throws the overflow away. */
    @Override
    public int getMaxCapacityPerAspect() {
        TileEntity target = getTargetTileEntity();
        Class<?> type = target == null ? null : target.getClass();
        while (type != null) {
            if (VOID_JAR.equals(type.getName())) return Integer.MAX_VALUE;
            type = type.getSuperclass();
        }
        return JAR_CAPACITY;
    }
}
