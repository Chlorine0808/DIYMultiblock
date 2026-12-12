package chlorine.diymultiblock.json;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.common.fluid.EnumFluidMaterial;
import chlorine.diymultiblock.util.Logger;
import chlorine.diymultiblock.util.ShownPath;

/**
 * Reads block and item ids from before the rename (okmodular:, and OmoshiroiKamo's machinery under
 * omoshiroikamo:) as their diymultiblock: ids. Loaders call {@link #upgrade(JsonElement)} on each
 * file right after parsing it.
 */
public final class LegacyIds {

    private static final String OK_MODULAR = "okmodular";
    private static final String OMOSHIROIKAMO = "omoshiroikamo";

    static final String BACKUP_SUFFIX = ".pre-rename";

    /** An old domain, a colon, and a name; the meta suffix after it is left alone. */
    private static final Pattern ID = Pattern
        .compile("(?<![A-Za-z0-9_])(" + OK_MODULAR + "|" + OMOSHIROIKAMO + "):([A-Za-z0-9_.]*[A-Za-z0-9_])");

    /** Names that changed beyond the modid. */
    private static final Map<String, String> RENAMED = new HashMap<>();

    /** OmoshiroiKamo's machinery names (its last release before the split); its other modules stay. */
    private static final Set<String> OMOSHIROIKAMO_MACHINERY = new HashSet<>();

    static {
        List<String> ports = Arrays.asList(
            "item_input",
            "item_output",
            "item_output_me",
            "energy_input",
            "energy_output",
            "fluid_input",
            "fluid_output",
            "fluid_output_me",
            "mana_input",
            "mana_output",
            "gas_input",
            "gas_output",
            "essentia_input",
            "essentia_output",
            "essentia_input_me",
            "vis_input",
            "vis_output",
            "redstone_output",
            "machine_controller");
        for (String port : ports) {
            RENAMED.put("modular_" + port, port);
        }
        RENAMED.put("modular_machine_casing", "casing_plain");
        RENAMED.put("machineBlueprint", "machine_blueprint");
        for (EnumFluidMaterial fluid : EnumFluidMaterial.values()) {
            RENAMED.put("tile.gas." + fluid.getName(), "fluid_" + fluid.getName());
            RENAMED.put("tile.liquid." + fluid.getName(), "fluid_" + fluid.getName());
        }

        OMOSHIROIKAMO_MACHINERY.addAll(RENAMED.keySet());
        OMOSHIROIKAMO_MACHINERY.removeIf(name -> name.startsWith("tile.") || name.equals("modular_redstone_output"));
        OMOSHIROIKAMO_MACHINERY.addAll(Arrays.asList("vis_bridge", "structure_wand", "wrench"));
    }

    /** Receives each warning; tests replace it to count them. */
    static Consumer<String> sink = msg -> Logger.warn(msg);

    private static final Set<String> warned = Collections.synchronizedSet(new HashSet<>());

    private LegacyIds() {}

    /**
     * Rewrites the old ids in the file itself and keeps the original as {@code <name>.pre-rename}
     * (an earlier backup is left as it is). Read and written as ISO-8859-1, so every byte but the
     * ids, which are ASCII, comes back unchanged whatever the file's encoding.
     *
     * @return true when the file changed
     */
    public static boolean rewriteFile(File file) throws IOException {
        Path path = file.toPath();
        String text = new String(Files.readAllBytes(path), StandardCharsets.ISO_8859_1);
        String upgraded = upgrade(text, false);
        if (upgraded.equals(text)) return false;
        Path backup = path.resolveSibling(file.getName() + BACKUP_SUFFIX);
        if (!Files.exists(backup)) Files.copy(path, backup);
        Files.write(path, upgraded.getBytes(StandardCharsets.ISO_8859_1));
        sink.accept(
            "Renamed the ids from before the rename to " + Reference.MOD_NAME
                + " in "
                + ShownPath.forLog(file)
                + "; the original is kept as "
                + backup.getFileName()
                + ".");
        return true;
    }

    /** {@link #rewriteFile} for loaders: a file that cannot be written is still read, with the ids upgraded. */
    public static void tryRewriteFile(File file) {
        try {
            rewriteFile(file);
        } catch (IOException e) {
            Logger.warn("Could not rename the old ids in " + ShownPath.forLog(file) + ": " + e.getMessage());
        }
    }

    /** Rewrites every old id inside {@code text}, warning once per old id. */
    public static String upgrade(String text) {
        return upgrade(text, true);
    }

    private static String upgrade(String text, boolean warn) {
        if (text == null || (!text.contains(OK_MODULAR + ":") && !text.contains(OMOSHIROIKAMO + ":"))) return text;

        Matcher m = ID.matcher(text);
        StringBuffer out = new StringBuffer();
        while (m.find()) {
            String domain = m.group(1);
            String name = m.group(2);
            String replacement = m.group();
            if (domain.equals(OK_MODULAR) || OMOSHIROIKAMO_MACHINERY.contains(name)) {
                replacement = Reference.PREFIX_MOD + RENAMED.getOrDefault(name, name);
                if (warn) warnOnce(m.group(), replacement);
            }
            m.appendReplacement(out, Matcher.quoteReplacement(replacement));
        }
        m.appendTail(out);
        return out.toString();
    }

    /** Rewrites the old ids in every string value of {@code json}, in place. Keys are left alone. */
    // Sticks to the Gson 2.2.4 API that Minecraft 1.7.10 ships: no JsonArray.set or remove.
    public static void upgrade(JsonElement json) {
        if (json == null) return;
        if (json.isJsonObject()) {
            JsonObject object = json.getAsJsonObject();
            List<String> keys = new ArrayList<>();
            for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
                keys.add(entry.getKey());
            }
            for (String key : keys) {
                object.add(key, upgraded(object.get(key)));
            }
        } else if (json.isJsonArray()) {
            JsonArray array = json.getAsJsonArray();
            List<JsonElement> values = new ArrayList<>();
            for (Iterator<JsonElement> it = array.iterator(); it.hasNext();) {
                values.add(upgraded(it.next()));
                it.remove();
            }
            for (JsonElement value : values) {
                array.add(value);
            }
        }
    }

    private static JsonElement upgraded(JsonElement value) {
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive()
            .isString()) {
            return new JsonPrimitive(upgrade(value.getAsString()));
        }
        upgrade(value);
        return value;
    }

    /** Called where a reload starts, so each reload warns again. */
    public static void resetWarnings() {
        warned.clear();
    }

    private static void warnOnce(String oldId, String newId) {
        if (warned.add(oldId)) {
            sink.accept(
                "Id \"" + oldId
                    + "\" is from before the rename to "
                    + Reference.MOD_NAME
                    + ". Read as \""
                    + newId
                    + "\"; rename it in the file.");
        }
    }
}
