package chlorine.diymultiblock.common.dump;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.common.tile.MockWorld;
import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import sun.misc.Unsafe;

class DropDumpSpawnGuardTest {

    private static final class DummyEntity extends Entity {

        DummyEntity(World world) {
            super(world);
        }

        @Override
        protected void entityInit() {}

        @Override
        protected void readEntityFromNBT(NBTTagCompound tag) {}

        @Override
        protected void writeEntityToNBT(NBTTagCompound tag) {}
    }

    /**
     * At runtime Forge's EventTransformer rewrites @Cancelable events so isCancelable() returns true.
     * Plain JUnit skips that transformer, so the test subclass provides the transformed behaviour.
     */
    private static final class CancelableJoinEvent extends EntityJoinWorldEvent {

        CancelableJoinEvent(Entity entity, World world) {
            super(entity, world);
        }

        @Override
        public boolean isCancelable() {
            return true;
        }
    }

    /** Allocates a bare World instance for identity checks without running Minecraft's WorldInfo setup. */
    private static World stubWorld() throws Exception {
        Field f = Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        Unsafe unsafe = (Unsafe) f.get(null);
        return (World) unsafe.allocateInstance(MockWorld.class);
    }

    @Test
    void cancelsItemSpawnOnTargetWorldAndCapturesIt() throws Exception {
        World target = stubWorld();
        DropDump.SpawnGuard guard = new DropDump.SpawnGuard(target);
        List<EntityItem> captured = new ArrayList<>();
        guard.setActiveDrops(captured);

        EntityItem item = new EntityItem(null);
        EntityJoinWorldEvent event = new CancelableJoinEvent(item, target);
        guard.onEntityJoinWorld(event);

        assertTrue(event.isCanceled());
        assertEquals(1, captured.size());
        assertSame(item, captured.get(0));
    }

    @Test
    void cancelsNonItemSpawnWithoutCapturing() throws Exception {
        World target = stubWorld();
        DropDump.SpawnGuard guard = new DropDump.SpawnGuard(target);
        List<EntityItem> captured = new ArrayList<>();
        guard.setActiveDrops(captured);

        Entity other = new DummyEntity(null);
        EntityJoinWorldEvent event = new CancelableJoinEvent(other, target);
        guard.onEntityJoinWorld(event);

        assertTrue(event.isCanceled());
        assertTrue(captured.isEmpty());
    }

    @Test
    void cancelsSpawnWhenNoDropListIsActive() throws Exception {
        World target = stubWorld();
        DropDump.SpawnGuard guard = new DropDump.SpawnGuard(target);

        EntityItem item = new EntityItem(null);
        EntityJoinWorldEvent event = new CancelableJoinEvent(item, target);
        guard.onEntityJoinWorld(event);

        assertTrue(event.isCanceled());
    }

    @Test
    void ignoresSpawnsInOtherWorlds() throws Exception {
        World target = stubWorld();
        World another = stubWorld();
        DropDump.SpawnGuard guard = new DropDump.SpawnGuard(target);
        List<EntityItem> captured = new ArrayList<>();
        guard.setActiveDrops(captured);

        EntityJoinWorldEvent otherWorldEvent = new CancelableJoinEvent(new EntityItem(null), another);
        guard.onEntityJoinWorld(otherWorldEvent);

        assertFalse(otherWorldEvent.isCanceled());
        assertTrue(captured.isEmpty());
    }

    @Test
    void handlerMeetsForgeAsmEventBusRequirements() throws Exception {
        // Forge 1.7.10 ASMEventHandler invokes the handler from a generated class outside this package,
        // so both enclosing and handler types plus the listener method must be public.
        assertTrue(EntityJoinWorldEvent.class.isAnnotationPresent(Cancelable.class));
        assertTrue(Modifier.isPublic(DropDump.class.getModifiers()));
        assertTrue(Modifier.isPublic(DropDump.SpawnGuard.class.getModifiers()));
        Method listener = DropDump.SpawnGuard.class.getMethod("onEntityJoinWorld", EntityJoinWorldEvent.class);
        assertTrue(Modifier.isPublic(listener.getModifiers()));
        SubscribeEvent annotation = listener.getAnnotation(SubscribeEvent.class);
        assertNotNull(annotation);
        assertEquals(EventPriority.HIGHEST, annotation.priority());
    }
}
