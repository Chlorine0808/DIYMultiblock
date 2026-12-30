package chlorine.diymultiblock.common.tile.proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Field;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.enums.EnumIO;
import chlorine.diymultiblock.common.tile.MockWorld;
import sun.misc.Unsafe;

/** AU28: looking for the target of an external port in an unloaded chunk must not load that chunk. */
class ExternalProxyUnloadedTargetTest {

    private static final class CountingWorld extends MockWorld {

        boolean loaded;
        int lookups;
        final TileEntity tile = new TileEntity() {};

        @Override
        public boolean blockExists(int x, int y, int z) {
            return loaded;
        }

        @Override
        public TileEntity getTileEntity(int x, int y, int z) {
            lookups++;
            return tile;
        }
    }

    /** World's constructor needs a running server, so the instance is made without it. */
    private static CountingWorld world() {
        try {
            Field field = Unsafe.class.getDeclaredField("theUnsafe");
            field.setAccessible(true);
            return (CountingWorld) ((Unsafe) field.get(null)).allocateInstance(CountingWorld.class);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static ExternalEssentiaProxy proxyIn(World world) {
        return new ExternalEssentiaProxy(null, new ChunkCoordinates(5, 64, 5), EnumIO.BOTH) {

            @Override
            public World getWorld() {
                return world;
            }
        };
    }

    @Test
    void anUnloadedChunkIsLeftAlone() {
        CountingWorld world = world();
        ExternalEssentiaProxy proxy = proxyIn(world);

        assertNull(proxy.getTargetTileEntity());
        assertEquals(0, world.lookups);

        world.loaded = true;
        assertSame(world.tile, proxy.getTargetTileEntity());
    }
}
