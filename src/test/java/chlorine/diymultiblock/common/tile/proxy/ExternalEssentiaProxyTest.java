package chlorine.diymultiblock.common.tile.proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.enums.EnumIO;
import chlorine.diymultiblock.api.recipe.io.EssentiaOutput;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;
import thaumcraft.common.tiles.TileJarFillableVoid;

/**
 * TC4: a Warded Jar holding Ignis took the finished Aqua of an OUTPUT recipe, and the Aqua was gone. Thaumcraft's jar
 * answers containerContains with 0 whatever it holds and doesContainerAccept with true unless it has a label, so the
 * room check saw an empty jar of 64. addToContainer then refused the Aqua and the payout threw the rest away. The proxy
 * now reads the jar through getAspects: one aspect at a time, 64 of it, and no limit for a void jar's own aspect, which
 * it throws away past 64 rather than refusing.
 */
class ExternalEssentiaProxyTest {

    /** Thaumcraft's TileJarFillable as it answers, without a world. */
    static class WardedJar extends TileEntity implements IAspectContainer {

        Aspect aspect;
        int amount;

        WardedJar holding(Aspect aspect, int amount) {
            this.aspect = aspect;
            this.amount = amount;
            return this;
        }

        @Override
        public AspectList getAspects() {
            AspectList list = new AspectList();
            if (aspect != null && amount > 0) list.add(aspect, amount);
            return list;
        }

        @Override
        public void setAspects(AspectList aspects) {}

        @Override
        public boolean doesContainerAccept(Aspect tag) {
            return true;
        }

        @Override
        public int addToContainer(Aspect tag, int am) {
            if (am == 0) return am;
            if (amount < 64 && tag == aspect || amount == 0) {
                aspect = tag;
                int added = Math.min(am, 64 - amount);
                amount += added;
                am -= added;
            }
            return am;
        }

        @Override
        public boolean takeFromContainer(Aspect tag, int amount) {
            return false;
        }

        @Override
        public boolean takeFromContainer(AspectList ot) {
            return false;
        }

        @Override
        public boolean doesContainerContainAmount(Aspect tag, int amount) {
            return this.amount >= amount && tag == aspect;
        }

        @Override
        public boolean doesContainerContain(AspectList ot) {
            return false;
        }

        @Override
        public int containerContains(Aspect tag) {
            return 0;
        }
    }

    private static ExternalEssentiaProxy proxyOf(TileEntity jar) {
        ExternalEssentiaProxy proxy = new ExternalEssentiaProxy(null, new ChunkCoordinates(0, 0, 0), EnumIO.OUTPUT);
        proxy.setTargetTileEntity(jar);
        return proxy;
    }

    private static boolean fits(TileEntity jar, Aspect aspect, int amount) {
        return new EssentiaOutput(aspect.getTag(), amount)
            .checkCapacity(Collections.singletonList(proxyOf(jar)), 1, null);
    }

    @Test
    void aJarHoldingAnotherAspectHasNoRoom() {
        assertFalse(fits(new WardedJar().holding(Aspect.FIRE, 16), Aspect.WATER, 16));
    }

    @Test
    void aJarHasRoomForWhatIsLeftOf64OfItsOwnAspect() {
        WardedJar jar = new WardedJar().holding(Aspect.FIRE, 16);
        assertTrue(fits(jar, Aspect.FIRE, 48));
        assertFalse(fits(jar, Aspect.FIRE, 49));
    }

    @Test
    void aFullVoidJarStillTakesItsOwnAspect() {
        TileJarFillableVoid jar = new TileJarFillableVoid();
        jar.aspect = Aspect.FIRE;
        jar.amount = 64;

        assertTrue(fits(jar, Aspect.FIRE, 16));
        assertFalse(fits(jar, Aspect.WATER, 16));
    }

    @Test
    void anEmptiedJarTakesTheWaitingAspect() {
        WardedJar jar = new WardedJar();
        assertTrue(fits(jar, Aspect.WATER, 16));

        new EssentiaOutput(Aspect.WATER.getTag(), 16).apply(Collections.singletonList(proxyOf(jar)), 1, null);

        assertEquals(Aspect.WATER, jar.aspect);
        assertEquals(16, jar.amount);
    }
}
