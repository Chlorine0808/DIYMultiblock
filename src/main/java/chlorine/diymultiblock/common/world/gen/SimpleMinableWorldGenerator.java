// Adapted from OKCore 26.10.31.1 (https://github.com/Shigure-Ruiseki/OKCore),
// licensed under LGPL-3.0. Modified for DIY Multiblock! on 2026-12-06.
package chlorine.diymultiblock.common.world.gen;

import java.util.List;
import java.util.Random;

import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;

import cpw.mods.fml.common.IWorldGenerator;

/**
 * A world generator in which {@link WorldGenMinableExtended} instances can be added.
 *
 * @author rubensworks
 *
 */
public class SimpleMinableWorldGenerator implements IWorldGenerator {

    private List<WorldGenMinableExtended> worldGenerators;

    /**
     * Make a new instance.
     *
     * @param worldGenerators The world generator to add.
     */
    public SimpleMinableWorldGenerator(List<WorldGenMinableExtended> worldGenerators) {
        this.worldGenerators = worldGenerators;
    }

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkProvider chunkGenerator,
        IChunkProvider chunkProvider) {
        for (WorldGenMinableExtended worldGen : worldGenerators) {
            worldGen.loopGenerate(world, random, chunkX * 16, chunkZ * 16);
        }
    }

}
