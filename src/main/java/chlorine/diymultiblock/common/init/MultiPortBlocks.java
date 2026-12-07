package chlorine.diymultiblock.common.init;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import chlorine.diymultiblock.common.block.BlockMultiFluidPort;
import chlorine.diymultiblock.config.MachineryConfig;
import chlorine.diymultiblock.core.block.BlockDMB;
import chlorine.diymultiblock.util.Logger;

/** The multi fluid and gas ports: an input and an output block for each tank count in the config. */
public final class MultiPortBlocks {

    private static final List<BlockDMB> BLOCKS = new ArrayList<>();

    private MultiPortBlocks() {}

    public static List<BlockDMB> all() {
        return Collections.unmodifiableList(BLOCKS);
    }

    static void preInit() {
        for (int tanks : MachineryConfig.getMultiPortTankCounts()) {
            register(new BlockMultiFluidPort(true, tanks));
            register(new BlockMultiFluidPort(false, tanks));
        }
    }

    static void register(BlockDMB block) {
        block.init();
        BLOCKS.add(block);
        Logger.info("Successfully initialized {}", block.getUnlocalizedName());
    }
}
