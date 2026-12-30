package chlorine.diymultiblock.common.config;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import chlorine.diymultiblock.structure.pattern.StructurePatternLoader;
import chlorine.diymultiblock.util.Logger;
import chlorine.diymultiblock.util.ShownPath;

/** Writes the bundled example machines into config on the first launch, when config/diymultiblock/ did not exist. */
public final class DefaultConfigWriter {

    public static final String STRUCTURES = "structures";
    public static final String RECIPES = "recipes";
    public static final String STRUCTURE_IO = "structure_io";

    /** Bundled files per directory. A jar cannot be listed, so the names are spelled out. */
    public static final Map<String, List<String>> MANIFEST;

    static {
        Map<String, List<String>> manifest = new LinkedHashMap<>();
        manifest.put(
            STRUCTURES,
            Arrays.asList(
                "blueprint_maker.json",
                "generator.json",
                "assembler.json",
                "metal_former.json",
                "pressurized_crusher.json",
                "ore_transformer.json",
                "phased_alloy_forge.json",
                "spatial_shifter.json",
                "tall_smelter.json",
                "dye_mixer.json"));
        manifest.put(
            RECIPES,
            Arrays.asList(
                "blueprint_maker.json",
                "generator.json",
                "assembler.json",
                "metal_former.json",
                "pressurized_crusher.json",
                "ore_transformer.json",
                "phased_alloy_forge.json",
                "spatial_shifter.json",
                "tall_smelter.json",
                "dye_mixer.json"));
        manifest.put(STRUCTURE_IO, Arrays.asList("spatial_shifter.json"));
        MANIFEST = Collections.unmodifiableMap(manifest);
    }

    /** Opens a bundled resource, or returns null when it is absent. */
    @FunctionalInterface
    public interface ResourceOpener {

        InputStream open(String path) throws IOException;
    }

    /** Whether config/diymultiblock/ existed when the mod was loaded; true until told otherwise. */
    private static boolean configExisted = true;

    private DefaultConfigWriter() {}

    public static String resourcePath(String directory, String file) {
        return "/assets/diymultiblock/defaults/" + directory + "/" + file;
    }

    /**
     * Records whether {@code config/diymultiblock/} exists. Call it before anything writes there: registering
     * the config files creates the folder.
     */
    public static void noteConfigState(File modConfigDir) {
        configExisted = modConfigDir.exists();
    }

    public static void writeOnFirstLaunch(File configDir) {
        writeExamples(
            configExisted,
            configDir,
            StructurePatternLoader.resolveDir(configDir),
            MANIFEST,
            DefaultConfigWriter.class::getResourceAsStream);
    }

    /**
     * Writes every example when the config did not exist; otherwise nothing, even into a missing folder.
     * A file already there is kept.
     *
     * @param patternDir where structure IO patterns live; its leaf is a config value
     * @return files written, per folder
     */
    public static Map<String, Integer> writeExamples(boolean configExisted, File configDir, File patternDir,
        Map<String, List<String>> manifest, ResourceOpener opener) {
        Map<String, Integer> written = new LinkedHashMap<>();
        if (configExisted) return written;
        for (Map.Entry<String, List<String>> entry : manifest.entrySet()) {
            File target = STRUCTURE_IO.equals(entry.getKey()) ? patternDir : new File(configDir, entry.getKey());
            if (!target.isDirectory() && !target.mkdirs()) {
                Logger.warn("Could not create " + ShownPath.forLog(target) + "; example machines not written there");
                continue;
            }
            int count = 0;
            for (String file : entry.getValue()) {
                File destination = new File(target, file);
                if (destination.exists()) continue;
                if (copy(opener, resourcePath(entry.getKey(), file), destination)) count++;
            }
            written.put(entry.getKey(), count);
            Logger.info("Wrote " + count + " example file(s) to " + ShownPath.forLog(target));
        }
        return written;
    }

    private static boolean copy(ResourceOpener opener, String path, File destination) {
        try (InputStream in = opener.open(path)) {
            if (in == null) {
                Logger.warn("Bundled example missing from the jar: " + path);
                return false;
            }
            Files.copy(in, destination.toPath());
            return true;
        } catch (IOException e) {
            Logger.error("Failed to write example " + ShownPath.forLog(destination), e);
            return false;
        }
    }
}
