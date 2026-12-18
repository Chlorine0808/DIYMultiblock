package chlorine.diymultiblock.api.structure.io;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.condition.ICondition;
import chlorine.diymultiblock.api.enums.EnumIO;
import chlorine.diymultiblock.api.recipe.core.DurationPolicy;
import chlorine.diymultiblock.api.recipe.expression.ExpressionsParser;
import chlorine.diymultiblock.api.structure.core.BlockMapping;
import chlorine.diymultiblock.api.structure.core.ConditionPolicy;
import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.core.IStructureLayer;
import chlorine.diymultiblock.api.structure.core.ISymbolMapping;
import chlorine.diymultiblock.api.structure.core.LayerGroup;
import chlorine.diymultiblock.api.structure.core.LayerRepeat;
import chlorine.diymultiblock.api.structure.core.MachineLogic;
import chlorine.diymultiblock.api.structure.core.StructureEntryBuilder;
import chlorine.diymultiblock.api.structure.core.StructureLayer;
import chlorine.diymultiblock.api.structure.core.TierStructureRef;
import chlorine.diymultiblock.api.structure.core.TieredBlockMapping;
import chlorine.diymultiblock.json.AbstractJsonReader;
import chlorine.diymultiblock.json.LegacyIds;
import chlorine.diymultiblock.json.ParsingContext;
import chlorine.diymultiblock.structure.migration.StructureMigrationRegistry;
import chlorine.diymultiblock.util.Logger;

/**
 * Reader that parses JSON into IStructureEntry.
 * Implements AbstractJsonReader for consistency with other JSON loaders.
 */
public class StructureJsonReader extends AbstractJsonReader<StructureJsonReader.FileData> {

    /**
     * Data returned by the reader.
     */
    public static class FileData {

        public final Map<String, IStructureEntry> structures = new LinkedHashMap<>();
        public final Map<Character, ISymbolMapping> defaultMappings = new LinkedHashMap<>();
        /** How many entries of this file carry each name; more than 1 means one was overwritten. */
        public final Map<String, Integer> nameCounts = new LinkedHashMap<>();
        /** Entries of the file that could not be read, each left out on its own. */
        public final List<RuntimeException> failures = new ArrayList<>();
        public boolean dirty = false; // Set to true if migration was applied

        void add(IStructureEntry entry) {
            structures.put(entry.getName(), entry);
            nameCounts.merge(entry.getName(), 1, Integer::sum);
        }

        public void merge(FileData other) {
            if (other == null) return;
            this.structures.putAll(other.structures);
            this.defaultMappings.putAll(other.defaultMappings);
            other.nameCounts.forEach((name, count) -> this.nameCounts.merge(name, count, Integer::sum));
            this.failures.addAll(other.failures);
            this.dirty |= other.dirty; // Merge dirty flag
        }
    }

    public StructureJsonReader(File path) {
        super(path);
    }

    /**
     * Static helper to read FileData from a JsonElement.
     * Useful for testing and cases where the JSON is already parsed.
     */
    public static FileData readFile(JsonElement root) {
        return new StructureJsonReader(null).readFile(root, null);
    }

    /**
     * Reads the structure data from the input stream.
     * This handles both single structure objects and arrays of structures.
     *
     * @param is the input stream to read from
     * @return FileData containing structures and default mappings
     * @throws IOException if an I/O error occurs
     */
    public FileData readStream(InputStream is) throws IOException {
        FileData fileData = new FileData();
        try (Reader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
            JsonElement root = new JsonParser().parse(reader);
            LegacyIds.upgrade(root);

            // Apply migrations
            fileData.dirty = StructureMigrationRegistry.migrate(root);

            // Directly use the existing readFile method which handles
            // both Object and Array formats.
            FileData parsedData = readFile(root, null);
            fileData.structures.putAll(parsedData.structures);
            fileData.defaultMappings.putAll(parsedData.defaultMappings);
            fileData.nameCounts.putAll(parsedData.nameCounts);
            fileData.failures.addAll(parsedData.failures);
            // dirty flag is handled by the migrate call above
        } catch (Exception e) {
            throw new IOException("Failed to parse structure JSON", e);
        }
        return fileData;
    }

    /**
     * Overrides the base readFile to apply migrations before parsing.
     */
    @Override
    public FileData readFile(File file) {
        ParsingContext.setCurrentFile(file);
        try {
            JsonElement root = readJsonElement(file);
            if (root == null) return null;
            boolean migrationApplied = StructureMigrationRegistry.migrate(root);
            FileData data = readFile(root, file);
            if (data != null && migrationApplied) {
                data.dirty = true;
            }
            return data;
        } catch (IOException e) {
            Logger.error("Failed to read JSON file: " + file.getName(), e);
            return null;
        } finally {
            ParsingContext.clear();
        }
    }

    @Override
    public FileData read() throws IOException {
        FileData data = new FileData();
        if (path.isDirectory()) {
            List<File> files = listJsonFiles(path);
            for (File file : files) {
                data.merge(readFile(file));
            }
        } else if (path.exists()) {
            data.merge(readFile(path));
        }
        this.cache = data;
        return data;
    }

    @Override
    protected FileData readFile(JsonElement root, File file) {
        FileData data = new FileData();

        if (root.isJsonObject()) {
            JsonObject obj = root.getAsJsonObject();
            if (obj.has("layers")) {
                data.add(readEntry(obj));
            } else if (obj.has("mappings")) {
                parseDefaultMappings(obj, data.defaultMappings);
            }
        } else if (root.isJsonArray()) {
            JsonArray array = root.getAsJsonArray();
            // The defaults come first, wherever the file writes them, so every structure in it can take them.
            JsonObject defaults = new JsonObject();
            for (JsonElement element : array) {
                if (element.isJsonObject() && isDefaults(element.getAsJsonObject())) {
                    JsonObject obj = element.getAsJsonObject();
                    parseDefaultMappings(obj, data.defaultMappings);
                    if (obj.has("mappings")) {
                        for (Map.Entry<String, JsonElement> m : obj.getAsJsonObject("mappings")
                            .entrySet()) defaults.add(m.getKey(), m.getValue());
                    }
                }
            }
            for (JsonElement element : array) {
                if (element.isJsonObject()) {
                    JsonObject obj = element.getAsJsonObject();
                    if (!isDefaults(obj) && obj.has("layers")) {
                        try {
                            data.add(readEntry(withDefaults(obj, defaults)));
                        } catch (RuntimeException e) {
                            data.failures.add(e);
                        }
                    }
                }
            }
        }

        return data;
    }

    private static boolean isDefaults(JsonObject obj) {
        String name = obj.has("name") ? obj.get("name")
            .getAsString() : "";
        return "default".equals(name) || "defaults".equals(name);
    }

    /** A copy of the structure with each default mapping it does not map itself. */
    private static JsonObject withDefaults(JsonObject structure, JsonObject defaults) {
        if (defaults.entrySet()
            .isEmpty()) return structure;
        JsonObject copy = new JsonObject();
        for (Map.Entry<String, JsonElement> e : structure.entrySet()) copy.add(e.getKey(), e.getValue());
        JsonObject mappings = new JsonObject();
        for (Map.Entry<String, JsonElement> e : defaults.entrySet()) mappings.add(e.getKey(), e.getValue());
        if (structure.has("mappings")) {
            for (Map.Entry<String, JsonElement> e : structure.getAsJsonObject("mappings")
                .entrySet()) mappings.add(e.getKey(), e.getValue());
        }
        copy.add("mappings", mappings);
        return copy;
    }

    private void parseDefaultMappings(JsonObject obj, Map<Character, ISymbolMapping> target) {
        if (obj.has("mappings")) {
            JsonObject mappingsObj = obj.getAsJsonObject("mappings");
            for (Map.Entry<String, JsonElement> entry : mappingsObj.entrySet()) {
                if (entry.getKey()
                    .isEmpty()) continue;
                char symbol = entry.getKey()
                    .charAt(0);
                ISymbolMapping mapping = parseMapping(symbol, entry.getValue());
                if (mapping != null) target.put(symbol, mapping);
            }
        }
    }

    public static IStructureEntry readEntry(JsonObject json) {
        StructureEntryBuilder builder = new StructureEntryBuilder();

        // 1. Basic Info
        String name = json.has("name") ? json.get("name")
            .getAsString() : null;
        builder.setName(name);
        if (json.has("displayName")) {
            builder.setDisplayName(
                json.get("displayName")
                    .getAsString());
        }
        if (json.has("icon")) {
            builder.setIcon(
                json.get("icon")
                    .getAsString());
        }

        // 1.5. externalPorts
        if (json.has("externalPorts")) {
            JsonArray portsArray = json.getAsJsonArray("externalPorts");
            for (JsonElement el : portsArray) {
                String str = el.getAsString();
                if (!str.isEmpty()) {
                    builder.addExternalPort(str.charAt(0));
                }
            }
        }

        if (json.has("inputOnly")) {
            JsonArray portsArray = json.getAsJsonArray("inputOnly");
            for (JsonElement el : portsArray) {
                String str = el.getAsString();
                if (!str.isEmpty()) {
                    builder.addFixedExternalPort(str.charAt(0), EnumIO.INPUT);
                }
            }
        }

        if (json.has("outputOnly")) {
            JsonArray portsArray = json.getAsJsonArray("outputOnly");
            for (JsonElement el : portsArray) {
                String str = el.getAsString();
                if (!str.isEmpty()) {
                    builder.addFixedExternalPort(str.charAt(0), EnumIO.OUTPUT);
                }
            }
        }

        if (json.has("bothOnly")) {
            JsonArray portsArray = json.getAsJsonArray("bothOnly");
            for (JsonElement el : portsArray) {
                String str = el.getAsString();
                if (!str.isEmpty()) {
                    builder.addFixedExternalPort(str.charAt(0), EnumIO.BOTH);
                }
            }
        }

        // 2. recipeGroup
        if (json.has("recipeGroup")) {
            JsonElement groupElement = json.get("recipeGroup");
            if (groupElement.isJsonArray()) {
                for (JsonElement ge : groupElement.getAsJsonArray()) {
                    builder.addRecipeGroup(ge.getAsString());
                }
            } else {
                builder.addRecipeGroup(groupElement.getAsString());
            }
        }

        // 3. Mappings
        if (json.has("mappings")) {
            JsonObject mappingsObj = json.getAsJsonObject("mappings");
            for (Map.Entry<String, JsonElement> entry : mappingsObj.entrySet()) {
                if (entry.getKey()
                    .isEmpty()) continue;
                char symbol = entry.getKey()
                    .charAt(0);
                ISymbolMapping mapping = parseMapping(symbol, entry.getValue());
                if (mapping != null) {
                    builder.addMapping(symbol, mapping);
                }
            }
        }

        // 3. Layers
        if (json.has("layers")) {
            JsonArray layersArray = json.getAsJsonArray("layers");
            for (int i = 0; i < layersArray.size(); i++) {
                JsonElement layerEl = layersArray.get(i);
                if (layerEl.isJsonObject()) {
                    for (IStructureLayer layer : parseLayers(layerEl.getAsJsonObject(), null)) {
                        builder.addLayer(layer);
                    }
                } else if (layerEl.isJsonArray()) {
                    JsonArray rowsArray = layerEl.getAsJsonArray();
                    List<String> rows = new ArrayList<>();
                    for (JsonElement rowEl : rowsArray) {
                        rows.add(rowEl.getAsString());
                    }
                    builder.addLayer(new StructureLayer("y" + (layersArray.size() - 1 - i), rows));
                }
            }
        }

        // 4. controllerOffset
        int[] finalOffset = null;
        if (json.has("controllerOffset")) {
            JsonArray offsetArray = json.getAsJsonArray("controllerOffset");
            if (offsetArray.size() >= 3) {
                finalOffset = new int[3];
                finalOffset[0] = offsetArray.get(0)
                    .getAsInt();
                finalOffset[1] = offsetArray.get(1)
                    .getAsInt();
                finalOffset[2] = offsetArray.get(2)
                    .getAsInt();
                builder.setControllerOffset(finalOffset);
            }
        }

        // 5. properties (tintColor, multipliers, batch limits)
        if (json.has("tintColor")) {
            builder.setTintColor(
                json.get("tintColor")
                    .getAsString());
        }
        if (json.has("speedMultiplier")) {
            JsonElement el = json.get("speedMultiplier");
            if (el.isJsonPrimitive() && el.getAsJsonPrimitive()
                .isNumber()) {
                builder.setSpeedMultiplier(el.getAsDouble());
            } else {
                builder.setSpeedMultiplier(ExpressionsParser.parse(el));
            }
        }
        if (json.has("energyMultiplier")) {
            JsonElement el = json.get("energyMultiplier");
            if (el.isJsonPrimitive() && el.getAsJsonPrimitive()
                .isNumber()) {
                builder.setEnergyMultiplier(el.getAsDouble());
            } else {
                builder.setEnergyMultiplier(ExpressionsParser.parse(el));
            }
        }
        if (json.has("batchMin")) {
            JsonElement el = json.get("batchMin");
            if (el.isJsonPrimitive() && el.getAsJsonPrimitive()
                .isNumber()) {
                builder.setBatchMin(el.getAsDouble());
            } else {
                builder.setBatchMin(ExpressionsParser.parse(el));
            }
        }
        if (json.has("batchMax")) {
            JsonElement el = json.get("batchMax");
            if (el.isJsonPrimitive() && el.getAsJsonPrimitive()
                .isNumber()) {
                // As a double, so a number past the int range is held at the top of it when
                // evaluated rather than wrapped by getAsInt.
                builder.setBatchMax(el.getAsDouble());
            } else {
                builder.setBatchMax(ExpressionsParser.parse(el));
            }
        }

        if (json.has("dynamic")) {
            builder.setDynamic(
                json.get("dynamic")
                    .getAsBoolean());
        }

        // The machine's own conditions and what happens to a running recipe when they stop
        // holding. Both optional, so a definition that says nothing keeps its old meaning.
        if (json.has("conditions")) {
            for (ICondition condition : MachineConditionsParser.parse(json.get("conditions"), name)) {
                builder.addCondition(condition);
            }
        }
        if (json.has("conditionPolicy")) {
            builder.setConditionPolicy(
                MachineConditionsParser.parsePolicy(json.get("conditionPolicy"), ConditionPolicy.PAUSE));
        }

        builder.setMachineLogic(
            MachineLogic
                .fromJson(json, message -> Logger.error("{} in {}", message, ParsingContext.getCurrentFileName())));

        if (json.has("durationPolicy")) {
            String policyName = json.get("durationPolicy")
                .getAsString();
            DurationPolicy policy = DurationPolicy.fromString(policyName, null);
            if (policy != null) {
                builder.setDurationPolicy(policy);
            } else {
                Logger.warn(
                    "Unknown durationPolicy '{}' in {}. Keeping onStart.",
                    policyName,
                    ParsingContext.getCurrentFileName());
            }
        }

        // 6. tier
        if (json.has("tier")) {
            builder.setTier(
                json.get("tier")
                    .getAsInt());
        }

        // 7. defaultFacing
        if (json.has("defaultFacing")) {
            builder.setDefaultFacing(
                json.get("defaultFacing")
                    .getAsString());
        }

        // 8. Requirements
        if (json.has("requirements")) {
            JsonElement reqsElement = json.get("requirements");
            if (reqsElement.isJsonArray()) {
                JsonArray reqsArray = reqsElement.getAsJsonArray();
                for (int i = 0; i < reqsArray.size(); i++) {
                    JsonObject reqObj = reqsArray.get(i)
                        .getAsJsonObject();
                    String type = reqObj.has("type") ? reqObj.get("type")
                        .getAsString() : null;
                    if (type != null) addRequirement(builder, type, reqObj);
                }
            } else if (reqsElement.isJsonObject()) {
                JsonObject reqsObj = reqsElement.getAsJsonObject();
                for (Map.Entry<String, JsonElement> entry : reqsObj.entrySet()) {
                    String type = entry.getKey();
                    JsonElement value = entry.getValue();
                    JsonObject data = null;
                    if (value.isJsonObject()) {
                        data = value.getAsJsonObject();
                    } else if (value.isJsonPrimitive() && value.getAsJsonPrimitive()
                        .isNumber()) {
                            // "itemOutput": 1 is short for { "min": 1 }.
                            data = new JsonObject();
                            data.add("min", value);
                        }
                    if (data != null) addRequirement(builder, type, data);
                }
            }
        }

        // 9. tierStructures
        if (json.has("tierStructures")) {
            JsonArray tierArray = json.getAsJsonArray("tierStructures");
            for (JsonElement el : tierArray) {
                if (el.isJsonObject()) {
                    JsonObject tierObj = el.getAsJsonObject();
                    String tName = tierObj.has("name") ? tierObj.get("name")
                        .getAsString() : null;
                    if (tName == null) continue;

                    int tTier = tierObj.has("tier") ? tierObj.get("tier")
                        .getAsInt() : 1;
                    String tComponent = tierObj.has("component") ? tierObj.get("component")
                        .getAsString() : "structure";
                    String tMode = tierObj.has("mode") ? tierObj.get("mode")
                        .getAsString() : "tier";
                    boolean isCount = "count".equalsIgnoreCase(tMode);

                    List<TierStructureRef.OffsetPair> offsetPairs = new ArrayList<>();
                    if (tierObj.has("offsets")) {
                        JsonArray offsetsArray = tierObj.getAsJsonArray("offsets");
                        for (JsonElement offEl : offsetsArray) {
                            if (offEl.isJsonArray()) {
                                JsonArray ja = offEl.getAsJsonArray();
                                if (ja.size() >= 3) {
                                    int[] target = { ja.get(0)
                                        .getAsInt(),
                                        ja.get(1)
                                            .getAsInt(),
                                        ja.get(2)
                                            .getAsInt() };
                                    offsetPairs.add(new TierStructureRef.OffsetPair(target, null));
                                }
                            } else if (offEl.isJsonObject()) {
                                JsonObject offObj = offEl.getAsJsonObject();
                                int[] target = null;
                                String anchor = null;
                                if (offObj.has("target")) {
                                    JsonArray ja = offObj.getAsJsonArray("target");
                                    if (ja.size() >= 3) {
                                        target = new int[] { ja.get(0)
                                            .getAsInt(),
                                            ja.get(1)
                                                .getAsInt(),
                                            ja.get(2)
                                                .getAsInt() };
                                    }
                                }
                                if (offObj.has("anchor")) {
                                    // A symbol of the side structure. Anything else is kept as
                                    // written so validation can say how to write it.
                                    JsonElement anchorEl = offObj.get("anchor");
                                    anchor = anchorEl.isJsonPrimitive() && anchorEl.getAsJsonPrimitive()
                                        .isString() ? anchorEl.getAsString() : anchorEl.toString();
                                }
                                if (target != null) {
                                    offsetPairs.add(new TierStructureRef.OffsetPair(target, anchor));
                                }
                            }
                        }
                    } else {
                        offsetPairs.add(new TierStructureRef.OffsetPair(null, null));
                    }

                    builder.addTierStructure(new TierStructureRef(tName, tTier, tComponent, offsetPairs, isCount));
                }
            }
        }

        return builder.build();
    }

    private static void addRequirement(StructureEntryBuilder builder, String type, JsonObject data) {
        IStructureRequirement req = RequirementRegistry.parse(type, data);
        if (req != null) {
            builder.addRequirement(req);
        } else {
            Logger.warn("Unknown requirement type '{}' in {} is ignored", type, ParsingContext.getCurrentFileName());
        }
    }

    private static ISymbolMapping parseMapping(char symbol, JsonElement element) {
        if (element.isJsonPrimitive()) {
            return new BlockMapping(symbol, element.getAsString());
        } else if (element.isJsonArray()) {
            JsonArray blocksArray = element.getAsJsonArray();
            List<String> blocks = new ArrayList<>();
            for (JsonElement blockEl : blocksArray) {
                if (blockEl.isJsonObject()) {
                    JsonObject blockObj = blockEl.getAsJsonObject();
                    if (blockObj.has("id")) {
                        blocks.add(
                            blockObj.get("id")
                                .getAsString());
                    }
                } else {
                    blocks.add(blockEl.getAsString());
                }
            }
            return new BlockMapping(symbol, blocks);
        } else if (element.isJsonObject()) {
            JsonObject obj = element.getAsJsonObject();
            ISymbolMapping mapping = null;
            if (obj.has("block") || obj.has("id")) {
                mapping = new BlockMapping(symbol, (obj.has("block") ? obj.get("block") : obj.get("id")).getAsString());
            } else if (obj.has("blocks")) {
                JsonArray blocksArray = obj.getAsJsonArray("blocks");
                List<String> blocks = new ArrayList<>();
                for (JsonElement blockEl : blocksArray) {
                    if (blockEl.isJsonObject()) {
                        JsonObject blockObj = blockEl.getAsJsonObject();
                        if (blockObj.has("id")) {
                            blocks.add(
                                blockObj.get("id")
                                    .getAsString());
                        }
                    } else {
                        blocks.add(blockEl.getAsString());
                    }
                }
                mapping = new BlockMapping(symbol, blocks);
            } else if (obj.has("component") || obj.has("tiers")) {
                String componentName = obj.has("component") ? obj.get("component")
                    .getAsString() : "default";
                Map<String, Integer> tiers = new HashMap<>();
                if (obj.has("tiers")) {
                    JsonObject tiersObj = obj.getAsJsonObject("tiers");
                    for (Map.Entry<String, JsonElement> tierEntry : tiersObj.entrySet()) {
                        tiers.put(
                            tierEntry.getKey(),
                            tierEntry.getValue()
                                .getAsInt());
                    }
                }
                mapping = new TieredBlockMapping(symbol, componentName, tiers);
            }

            if (mapping != null && obj.has("index")) {
                int index = obj.get("index")
                    .getAsInt();
                if (mapping instanceof BlockMapping bm) {
                    bm.setPortIndex(index);
                } else if (mapping instanceof TieredBlockMapping tbm) {
                    tbm.setPortIndex(index);
                }
            }
            return mapping;
        }
        return null;
    }

    /**
     * One layer, or a set's members flattened. A set inside a set joins the outer one, which is
     * marked nested so validation refuses it; an empty set stands as one layer without rows.
     */
    private static List<IStructureLayer> parseLayers(JsonObject obj, LayerGroup outer) {
        String name = obj.has("name") ? obj.get("name")
            .getAsString() : null;
        LayerRepeat repeat = obj.has("repeat") ? LayerRepeat.fromJson(obj.getAsJsonObject("repeat")) : null;
        List<IStructureLayer> out = new ArrayList<>();
        if (obj.has("layers") && obj.get("layers")
            .isJsonArray()) {
            LayerGroup group = outer;
            if (outer != null) outer.markNested();
            else group = new LayerGroup(name, repeat);
            for (JsonElement member : obj.getAsJsonArray("layers")) {
                if (member.isJsonObject()) out.addAll(parseLayers(member.getAsJsonObject(), group));
            }
            if (out.isEmpty()) out.add(new StructureLayer(name, new ArrayList<>(), null, group));
            return out;
        }
        List<String> rows = new ArrayList<>();
        if (obj.has("rows")) {
            for (JsonElement rowEl : obj.getAsJsonArray("rows")) {
                rows.add(rowEl.getAsString());
            }
        }
        out.add(new StructureLayer(name, rows, repeat, outer));
        return out;
    }
}
