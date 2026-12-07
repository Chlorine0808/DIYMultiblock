package chlorine.diymultiblock.common.dump;

import java.io.File;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

import net.minecraft.world.WorldServer;

import org.apache.logging.log4j.Level;

import chlorine.diymultiblock.MachineryModule;
import chlorine.diymultiblock.util.Logger;
import chlorine.diymultiblock.util.Mods;

/** Writes the game's registries to config/diymultiblock/dump/ so the editor can complete IDs. */
public final class RegistryDump {

    public static final String DIR_NAME = "dump";

    /** Entries written and failures hit for one file. */
    public static final class FileResult {

        public final String file;
        public final int entries;
        public final int failures;
        public final boolean written;

        FileResult(String file, int entries, int failures, boolean written) {
            this.file = file;
            this.entries = entries;
            this.failures = failures;
            this.written = written;
        }
    }

    private RegistryDump() {}

    public static File dumpDir() {
        return new File(MachineryModule.getConfigDir(), DIR_NAME);
    }

    public static Map<String, FileResult> run() {
        return run(null);
    }

    /** With a world, drops.json is written too; mobs need one to be built. */
    public static Map<String, FileResult> run(WorldServer world) {
        File dir = dumpDir();
        String generated = DumpFormat.timestamp(new Date());
        Map<String, FileResult> results = new LinkedHashMap<>();
        dumpFile(results, dir, generated, "items.json", ItemBlockDump::items);
        dumpFile(results, dir, generated, "blocks.json", ItemBlockDump::blocks);
        dumpFile(results, dir, generated, "fluids.json", VanillaDump::fluids);
        dumpFile(results, dir, generated, "oredict.json", VanillaDump::oredict);
        dumpFile(results, dir, generated, "biomes.json", VanillaDump::biomes);
        dumpFile(results, dir, generated, "dimensions.json", VanillaDump::dimensions);
        dumpFile(results, dir, generated, "enchantments.json", VanillaDump::enchantments);
        dumpFile(results, dir, generated, "potions.json", VanillaDump::potions);
        dumpFile(results, dir, generated, "entities.json", EntityDump::entities);
        if (world != null) {
            dumpFile(results, dir, generated, "drops.json", out -> DropDump.drops(out, world));
        }
        if (Mods.Mekanism.isLoaded()) {
            dumpFile(results, dir, generated, "gases.json", MekanismDump::gases);
        }
        if (Mods.Thaumcraft.isLoaded()) {
            dumpFile(results, dir, generated, "aspects.json", ThaumcraftDump::aspects);
        }
        return results;
    }

    private static void dumpFile(Map<String, FileResult> results, File dir, String generated, String fileName,
        Function<DumpCollector, DumpCollector> reader) {
        DumpCollector collector = new DumpCollector(msg -> Logger.log(Level.WARN, "Dump " + fileName + ": " + msg));
        boolean written = false;
        try {
            reader.apply(collector);
            DumpWriter.write(dir, fileName, DumpFormat.file(generated, collector.entries()));
            written = true;
        } catch (Throwable t) {
            collector.fail(fileName, t);
        }
        results.put(
            fileName,
            new FileResult(
                fileName,
                collector.entries()
                    .size(),
                collector.failures(),
                written));
    }
}
