package chlorine.diymultiblock.common.dump;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;

import com.google.gson.JsonObject;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;

/**
 * drops.json: kills each mob many times without a world, the way onDeath drops loot, and tallies what fell.
 * LivingDropsEvent is posted too, so drops other mods add show up.
 */
public final class DropDump {

    static final int TRIALS = 200;
    static final int RARE_TRIALS = 50;

    private static final Method DROP_FEW_ITEMS = method(
        new String[] { "dropFewItems", "func_70628_a" },
        boolean.class,
        int.class);
    private static final Method DROP_EQUIPMENT = method(
        new String[] { "dropEquipment", "func_82160_b" },
        boolean.class,
        int.class);
    private static final Method DROP_RARE_DROP = method(new String[] { "dropRareDrop", "func_70600_l" }, int.class);

    private DropDump() {}

    static DumpCollector drops(DumpCollector out, WorldServer world) {
        DamageSource playerKill = DamageSource.causePlayerDamage(FakePlayerFactory.getMinecraft(world));
        SpawnGuard guard = new SpawnGuard(world);
        MinecraftForge.EVENT_BUS.register(guard);
        try {
            for (final String name : EntityDump.sortedNames()) {
                Class<?> type = (Class<?>) EntityList.stringToClassMapping.get(name);
                if (type == null || !EntityLiving.class.isAssignableFrom(type)) continue;
                out.attempt(name, () -> row(name, world, playerKill, guard));
            }
        } finally {
            guard.setActiveDrops(null);
            MinecraftForge.EVENT_BUS.unregister(guard);
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private static JsonObject row(String name, WorldServer world, DamageSource playerKill, SpawnGuard guard)
        throws Exception {
        Entity entity = EntityList.createEntityByName(name, world);
        if (!(entity instanceof EntityLiving)) return null;
        EntityLiving mob = (EntityLiving) entity;
        DropTally normal = new DropTally();
        for (int i = 0; i < TRIALS; i++) {
            ArrayList<EntityItem> drops = capture(mob, guard, () -> {
                DROP_FEW_ITEMS.invoke(mob, true, 0);
                DROP_EQUIPMENT.invoke(mob, true, 0);
            });
            // Handlers may add to the list, call entityDropItem, or spawn into the world directly.
            mob.captureDrops = true;
            mob.capturedDrops = drops;
            guard.setActiveDrops(drops);
            boolean cancelled;
            try {
                cancelled = MinecraftForge.EVENT_BUS.post(new LivingDropsEvent(mob, playerKill, drops, 0, true, 0));
            } finally {
                guard.setActiveDrops(null);
                mob.captureDrops = false;
            }
            normal.trial(cancelled ? new ArrayList<DropTally.Drop>() : stacks(drops));
        }
        DropTally rare = new DropTally();
        for (int i = 0; i < RARE_TRIALS; i++) {
            rare.trial(stacks(capture(mob, guard, () -> DROP_RARE_DROP.invoke(mob, 0))));
        }
        JsonObject row = new JsonObject();
        row.addProperty("name", name);
        String mod = EntityDump.modOf((Class<? extends Entity>) mob.getClass());
        if (mod != null) row.addProperty("mod", mod);
        row.add("drops", normal.rows());
        row.add("rare", rare.rows());
        return row;
    }

    private interface Kill {

        void run() throws Exception;
    }

    private static ArrayList<EntityItem> capture(EntityLiving mob, SpawnGuard guard, Kill kill) throws Exception {
        ArrayList<EntityItem> drops = new ArrayList<>();
        mob.captureDrops = true;
        mob.capturedDrops = drops;
        guard.setActiveDrops(drops);
        try {
            kill.run();
        } finally {
            guard.setActiveDrops(null);
            mob.captureDrops = false;
        }
        return drops;
    }

    /**
     * Cancels entity spawns on the target world during a drop dump so handlers calling
     * {@code world.spawnEntityInWorld} directly cannot leak items or other entities into the live world.
     * Intercepted {@link EntityItem} instances are diverted into the active trial's drop list.
     */
    public static final class SpawnGuard {

        private final World targetWorld;
        private List<EntityItem> activeDrops;

        SpawnGuard(World targetWorld) {
            this.targetWorld = targetWorld;
        }

        void setActiveDrops(List<EntityItem> drops) {
            this.activeDrops = drops;
        }

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public void onEntityJoinWorld(EntityJoinWorldEvent event) {
            if (event.world != targetWorld) return;
            event.setCanceled(true);
            if (activeDrops != null && event.entity instanceof EntityItem) {
                activeDrops.add((EntityItem) event.entity);
            }
        }
    }

    private static List<DropTally.Drop> stacks(List<EntityItem> drops) {
        List<DropTally.Drop> out = new ArrayList<>();
        for (EntityItem drop : drops) {
            ItemStack stack = drop.getEntityItem();
            if (stack == null || stack.getItem() == null) continue;
            String id = Item.itemRegistry.getNameForObject(stack.getItem());
            if (id != null) out.add(new DropTally.Drop(id, stack.getItemDamage(), stack.stackSize));
        }
        return out;
    }

    private static Method method(String[] names, Class<?>... params) {
        return ReflectionHelper.findMethod(EntityLivingBase.class, null, names, params);
    }
}
