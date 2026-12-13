package chlorine.diymultiblock.common.configcheck;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

import chlorine.diymultiblock.config.MachineryConfig;
import chlorine.diymultiblock.util.Logger;

/**
 * Which files under config/diymultiblock both sides read and so must match. The one place to add a file to the
 * check (aspects.json, say).
 */
public final class ConfigScope {

    public static final String DEFAULT_STRUCTURE_IO = "structure_io";

    private ConfigScope() {}

    /** A folder whose {@code *.json} files are read, or a single file when {@code file} is set. */
    static final class Root {

        final String path;
        final boolean recursive, file;

        Root(String path, boolean recursive, boolean file) {
            this.path = path;
            this.recursive = recursive;
            this.file = file;
        }
    }

    static List<Root> roots(String structureIo) {
        return Arrays.asList(
            // TierConfigLoader
            new Root("tiers.json", false, true),
            // StructureManager: listFiles, no subfolders
            new Root("structures", false, false),
            // MachineryJsonReader: every subfolder, recipes/captured included
            new Root("recipes", true, false),
            // StructurePatternLoader: listFiles, no subfolders
            new Root(structureIoFolder(structureIo), false, false));
    }

    /** The structure IO folder as StructurePatternLoader resolves it, written with forward slashes. */
    static String structureIoFolder(String configured) {
        String leaf = configured == null ? "" : configured.trim();
        if (leaf.isEmpty()) leaf = DEFAULT_STRUCTURE_IO;
        leaf = leaf.replace('\\', '/');
        while (leaf.endsWith("/")) leaf = leaf.substring(0, leaf.length() - 1);
        return leaf;
    }

    /** Entry names for general.cfg values: {@code general.cfg#itemPortSlots}. */
    public static final String GENERAL_PREFIX = "general.cfg#";

    /**
     * The general.cfg values both sides use, as the game uses them (the parsed arrays, not the raw text). Left out:
     * the auto reload, IC2 and this check's own switch (server only), and defaultTintColor and showAllCanisters
     * (client only).
     */
    public static Map<String, String> generalValues() {
        Map<String, String> v = new LinkedHashMap<>();
        // Container size of the item ports: a mismatch can crash the client's GUI.
        v.put("itemPortSlots", Arrays.toString(MachineryConfig.getItemPortSlots()));
        v.put("fluidPortCapacity", Arrays.toString(MachineryConfig.getFluidPortCapacity()));
        v.put("gasPortCapacity", Arrays.toString(MachineryConfig.getGasPortCapacity()));
        v.put("energyPortCapacity", Arrays.toString(MachineryConfig.getEnergyPortCapacity()));
        v.put("energyPortTransfer", Arrays.toString(MachineryConfig.getEnergyPortTransfer()));
        v.put("manaPortCapacity", Arrays.toString(MachineryConfig.getManaPortCapacity()));
        v.put("manaPortTransfer", Arrays.toString(MachineryConfig.getManaPortTransfer()));
        v.put("essentiaPortCapacity", Arrays.toString(MachineryConfig.getEssentiaPortCapacity()));
        v.put("visPortCapacity", Arrays.toString(MachineryConfig.getVisPortCapacity()));
        // Which multi port blocks exist.
        v.put("multiPortTankCounts", Arrays.toString(MachineryConfig.getMultiPortTankCounts()));
        v.put("enabledTierCount", Integer.toString(MachineryConfig.enabledTierCount));
        v.put("structureIoDirectory", structureIoFolder(MachineryConfig.structureIoDirectory));
        v.put("painterDyeCapacity", Integer.toString(MachineryConfig.painterDyeCapacity));
        v.put("painterDyePerPaint", Integer.toString(MachineryConfig.painterDyePerPaint));
        v.put("painterDyePerDyeItem", Integer.toString(MachineryConfig.painterDyePerDyeItem));
        return v;
    }

    /** Everything compared: the files in {@link #scan} and the {@link #generalValues}. */
    public static SortedMap<String, Long> fingerprint(Map<String, Long> files) {
        SortedMap<String, Long> out = new TreeMap<>(files);
        for (Map.Entry<String, String> e : generalValues().entrySet()) {
            out.put(GENERAL_PREFIX + e.getKey(), ContentHash.ofText(e.getValue()));
        }
        return out;
    }

    /** Path below {@code configDir} (forward slashes) to content hash, sorted by path. */
    public static SortedMap<String, Long> scan(File configDir, String structureIo) {
        SortedMap<String, Long> out = new TreeMap<>();
        for (Root root : roots(structureIo)) {
            File f = new File(configDir, root.path);
            if (root.file) {
                if (f.isFile()) put(out, root.path, f);
            } else {
                walk(out, root.path, f, root.recursive);
            }
        }
        return Collections.unmodifiableSortedMap(out);
    }

    private static void walk(SortedMap<String, Long> out, String path, File dir, boolean recursive) {
        File[] found = dir.listFiles();
        if (found == null) return;
        for (File f : found) {
            String child = path + "/" + f.getName();
            if (f.isDirectory()) {
                if (recursive) walk(out, child, f, true);
            } else if (f.isFile() && f.getName()
                .endsWith(".json")) {
                    put(out, child, f);
                }
        }
    }

    private static void put(SortedMap<String, Long> out, String path, File f) {
        try {
            out.put(path, ContentHash.of(Files.readAllBytes(f.toPath())));
        } catch (IOException e) {
            // The loader could not read it either; a hash of nothing still tells the two sides apart.
            Logger.warn("[Config check] Could not read {}: {}", path, e.getMessage());
            out.put(path, 0L);
        }
    }
}
