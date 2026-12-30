package chlorine.diymultiblock.common.init;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.ShapedOreRecipe;

import chlorine.diymultiblock.common.item.ItemMachineBlueprint;
import chlorine.diymultiblock.structure.StructureManager;
import chlorine.diymultiblock.util.Logger;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Crafting-table recipes for what survival needs before its first machines run.
 */
public final class MachineryRecipes {

    /** A shaped recipe as plain strings, so it can be checked without a running game. */
    public static final class Shape {

        public final String output;
        public final int meta;
        public final int count;
        public final String[] rows;
        /** Symbol to material: an ore dictionary name, or {@code mod:name[:meta]}. */
        public final Map<Character, String> key;
        /** The structure a blueprint output is made for; null for every other output. */
        public final String structure;

        Shape(String output, int meta, int count, String[] rows, Object... key) {
            this(null, output, meta, count, rows, key);
        }

        private Shape(String structure, String output, int meta, int count, String[] rows, Object... key) {
            this.structure = structure;
            this.output = output;
            this.meta = meta;
            this.count = count;
            this.rows = rows;
            Map<Character, String> map = new LinkedHashMap<>();
            for (int i = 0; i < key.length; i += 2) map.put((Character) key[i], (String) key[i + 1]);
            this.key = Collections.unmodifiableMap(map);
        }
    }

    /** The machine that makes the blueprints of the others, so its own comes from a crafting table. */
    public static final String FIRST_MACHINE = "BlueprintMaker";

    private static final String CASING = "diymultiblock:casing_plain:0";

    // spotless:off
    public static final List<Shape> SHAPES = Collections.unmodifiableList(Arrays.asList(
        new Shape("diymultiblock:machine_controller", 0, 1, new String[] { "IRI", "RTR", "IRI" },
            'I', "ingotIron", 'R', "minecraft:redstone", 'T', "minecraft:crafting_table"),
        new Shape("diymultiblock:casing_plain", 0, 4, new String[] { "ISI", "S S", "ISI" },
            'I', "ingotIron", 'S', "minecraft:stone"),
        new Shape("diymultiblock:item_input", 0, 1, new String[] { " H ", " C ", " T " },
            'H', "minecraft:hopper", 'C', CASING, 'T', "minecraft:chest"),
        new Shape("diymultiblock:item_output", 0, 1, new String[] { " T ", " C ", " H " },
            'H', "minecraft:hopper", 'C', CASING, 'T', "minecraft:chest"),
        new Shape("diymultiblock:energy_input", 0, 1, new String[] { " R ", "ICI", " R " },
            'R', "minecraft:redstone_block", 'I', "ingotIron", 'C', CASING),
        new Shape("diymultiblock:energy_output", 0, 1, new String[] { " I ", "RCR", " I " },
            'R', "minecraft:redstone_block", 'I', "ingotIron", 'C', CASING),
        new Shape("diymultiblock:redstone_output", 0, 1, new String[] { " Q ", "RCR", " Q " },
            'Q', "minecraft:comparator", 'R', "minecraft:redstone", 'C', CASING),
        new Shape("diymultiblock:redstone_input", 0, 1, new String[] { " Q ", "RCR", " Q " },
            'Q', "minecraft:repeater", 'R', "minecraft:redstone", 'C', CASING),
        new Shape("diymultiblock:wrench", 0, 1, new String[] { "I I", " I ", " I " },
            'I', "ingotIron"),
        new Shape("diymultiblock:port_painter", 0, 1, new String[] { "RGB", " I ", " S " },
            'R', "dyeRed", 'G', "dyeGreen", 'B', "dyeBlue", 'I', "ingotIron", 'S', "stickWood"),
        new Shape("diymultiblock:scanner", 0, 1, new String[] { " G ", "ICI", " R " },
            'G', "paneGlass", 'I', "ingotIron", 'C', "minecraft:compass", 'R', "minecraft:redstone"),
        new Shape(FIRST_MACHINE, "diymultiblock:machine_blueprint", 0, 1, new String[] { " F ", " D ", " P " },
            'F', "minecraft:feather", 'D', "dyeBlue", 'P', "minecraft:paper")));
    // spotless:on

    private MachineryRecipes() {}

    public static void init() {
        for (Shape shape : SHAPES) {
            // A pack may have deleted the example machine; its blueprint would then be of nothing.
            if (shape.structure != null && StructureManager.getInstance()
                .getCustomStructure(shape.structure) == null) continue;
            ItemStack output = stack(shape.output, shape.meta, shape.count);
            if (output == null) {
                Logger.warn("Crafting recipe skipped, no such item: " + shape.output);
                continue;
            }
            if (shape.structure != null) ItemMachineBlueprint.setStructureName(output, shape.structure);
            List<Object> args = new ArrayList<>(Arrays.asList((Object[]) shape.rows));
            boolean resolved = true;
            for (Map.Entry<Character, String> entry : shape.key.entrySet()) {
                Object ingredient = ingredient(entry.getValue());
                if (ingredient == null) {
                    Logger.warn("Crafting recipe for " + shape.output + " skipped, no such item: " + entry.getValue());
                    resolved = false;
                    break;
                }
                args.add(entry.getKey());
                args.add(ingredient);
            }
            if (resolved) GameRegistry.addRecipe(new ShapedOreRecipe(output, args.toArray()));
        }
    }

    /** An ore name stays a string for ShapedOreRecipe; an item ID becomes a stack. */
    private static Object ingredient(String material) {
        if (!material.contains(":")) return material;
        String[] parts = material.split(":");
        return stack(parts[0] + ":" + parts[1], parts.length > 2 ? Integer.parseInt(parts[2]) : 0, 1);
    }

    private static ItemStack stack(String id, int meta, int count) {
        String[] parts = id.split(":");
        Item item = GameRegistry.findItem(parts[0], parts[1]);
        return item == null ? null : new ItemStack(item, count, meta);
    }
}
