// Adapted from OKCore 26.10.31.1 (https://github.com/Shigure-Ruiseki/OKCore),
// licensed under LGPL-3.0. Modified for DIY Multiblock! on 2026-12-06.
package chlorine.diymultiblock.common.world.gen;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.gen.feature.WorldGenMinable;

/**
 * WorldGenerator for mineable blocks.
 *
 * @author rubensworks
 *
 */
public class WorldGenMinableExtended extends WorldGenMinable {

    protected int blocksPerVein;
    protected float veinsPerChunk;
    protected int startY;
    protected int endY;
    protected Block block;
    protected int meta;
    protected Block replaceTarget;
    protected Set<Integer> biomeIds = new HashSet<>();
    protected boolean isWhitelist = false;

    /**
     * Make a new instance with Biome filter.
     *
     * @param block         Block to spawn.
     * @param meta          meta to spawn.
     * @param blocksPerVein Blocks per vein.
     * @param veinsPerChunk Veins per chunk (Accepts float for rare spawns, e.g., 0.1f).
     * @param startY        Start coordinate for Y
     * @param endY          End coordinate for Y.
     * @param replaceTarget The replace target blockState. Stone for overworld, netherrack for nether.
     */
    public WorldGenMinableExtended(Block block, int meta, int blocksPerVein, float veinsPerChunk, int startY, int endY,
        Block replaceTarget) {
        super(block, meta, blocksPerVein, replaceTarget);
        this.block = block;
        this.meta = meta;
        this.blocksPerVein = blocksPerVein;
        this.veinsPerChunk = veinsPerChunk;
        this.startY = startY;
        this.endY = endY;
        this.replaceTarget = replaceTarget;
    }

    public WorldGenMinableExtended setWhitelist(boolean isWhitelist, Set<Integer> biomeIds) {
        this.isWhitelist = isWhitelist;
        this.biomeIds = biomeIds;
        return this;
    }

    protected boolean isBiomeAllowed(World world, int blockX, int blockZ) {
        if (this.biomeIds == null || this.biomeIds.isEmpty()) {
            return true;
        }

        BiomeGenBase biome = world.getBiomeGenForCoords(blockX, blockZ);
        if (biome == null) return false;

        boolean contains = this.biomeIds.contains(biome.biomeID);
        return this.isWhitelist ? contains : !contains;
    }

    /**
     * Helper method to determine how many veins to generate in a single chunk
     * based on the float value.
     */
    protected int getVeinCountToGenerate(Random rand) {
        int count = (int) this.veinsPerChunk;
        float remainder = this.veinsPerChunk - count;

        if (remainder > 0.0F && rand.nextFloat() < remainder) {
            count++;
        }
        return count;
    }

    /**
     * Generate the ores in a loop for the veins per chunk
     *
     * @param world  The world.
     * @param rand   Random object.
     * @param chunkX X chunk coordinate.
     * @param chunkZ Z chunk coordinate.
     */
    public void loopGenerate(World world, Random rand, int chunkX, int chunkZ) {
        int actualVeins = getVeinCountToGenerate(rand);

        for (int k = 0; k < actualVeins; k++) {
            int firstBlockXCoord = chunkX + rand.nextInt(16);
            int firstBlockYCoord = startY + rand.nextInt(endY - startY);
            int firstBlockZCoord = chunkZ + rand.nextInt(16);

            if (isBiomeAllowed(world, firstBlockXCoord, firstBlockZCoord)) {
                this.generate(world, rand, firstBlockXCoord, firstBlockYCoord, firstBlockZCoord);
            }
        }
    }
}
