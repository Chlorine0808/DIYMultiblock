package chlorine.diymultiblock.client.gui.blueprint;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiPredicate;

import net.minecraft.init.Blocks;
import net.minecraft.world.World;

import org.apache.commons.lang3.tuple.MutablePair;
import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

import com.cleanroommc.modularui.utils.fakeworld.BlockInfo;
import com.cleanroommc.modularui.utils.fakeworld.BlockPosUtil;
import com.cleanroommc.modularui.utils.fakeworld.DummyWorld;
import com.cleanroommc.modularui.utils.fakeworld.ISchema;
import com.google.common.collect.AbstractIterator;
import com.gtnewhorizon.gtnhlib.blockpos.BlockPos;

/**
 * A schema whose blocks can be swapped while a SchemaWidget shows it. ModularUI's MapSchema is fixed
 * once built, and the renderer keeps the schema it was given.
 */
final class ReplaceableSchema implements ISchema {

    private final World world = new DummyWorld();
    private final Map<BlockPos, BlockInfo> blocks = new LinkedHashMap<>();
    private BiPredicate<BlockPos, BlockInfo> renderFilter;
    private BlockPos origin = new BlockPos(0, 0, 0);
    private Vector3d focus = new Vector3d();
    private int extent = 1;

    void replace(Map<BlockPos, BlockInfo> next) {
        for (BlockPos pos : blocks.keySet()) {
            world.setBlockToAir(pos.getX(), pos.getY(), pos.getZ());
        }
        blocks.clear();
        BlockPos min = new BlockPos(Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE);
        BlockPos max = new BlockPos(Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE);
        for (Map.Entry<BlockPos, BlockInfo> e : next.entrySet()) {
            if (e.getValue()
                .getBlock() == Blocks.air) continue;
            blocks.put(e.getKey(), e.getValue());
            e.getValue()
                .apply(world, e.getKey());
            BlockPosUtil.setMin(min, e.getKey());
            BlockPosUtil.setMax(max, e.getKey());
        }
        if (blocks.isEmpty()) {
            min = new BlockPos(0, 0, 0);
            max = new BlockPos(0, 0, 0);
        }
        origin = min;
        focus = BlockPosUtil.getCenterD(min, max);
        extent = 1 + Math.max(max.getX() - min.getX(), Math.max(max.getY() - min.getY(), max.getZ() - min.getZ()));
    }

    /** The most blocks the form spans along any axis. */
    int extent() {
        return extent;
    }

    @Override
    public World getWorld() {
        return world;
    }

    @Override
    public Vector3d getFocus() {
        return focus;
    }

    @Override
    public BlockPos getOrigin() {
        return origin;
    }

    @Override
    public void setRenderFilter(@Nullable BiPredicate<BlockPos, BlockInfo> renderFilter) {
        this.renderFilter = renderFilter;
    }

    @Override
    public @Nullable BiPredicate<BlockPos, BlockInfo> getRenderFilter() {
        return renderFilter;
    }

    @Override
    public Iterator<Pair<BlockPos, BlockInfo>> iterator() {
        Iterator<Map.Entry<BlockPos, BlockInfo>> it = blocks.entrySet()
            .iterator();
        MutablePair<BlockPos, BlockInfo> pair = new MutablePair<>(null, null);
        return new AbstractIterator<Pair<BlockPos, BlockInfo>>() {

            @Override
            protected Pair<BlockPos, BlockInfo> computeNext() {
                while (it.hasNext()) {
                    Map.Entry<BlockPos, BlockInfo> e = it.next();
                    if (renderFilter == null || renderFilter.test(e.getKey(), e.getValue())) {
                        pair.setLeft(e.getKey());
                        pair.setRight(e.getValue());
                        return pair;
                    }
                }
                return endOfData();
            }
        };
    }
}
