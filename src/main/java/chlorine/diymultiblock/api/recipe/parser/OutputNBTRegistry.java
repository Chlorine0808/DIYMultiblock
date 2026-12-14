package chlorine.diymultiblock.api.recipe.parser;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import chlorine.diymultiblock.api.recipe.io.BlockOutput;
import chlorine.diymultiblock.api.recipe.io.EnergyOutput;
import chlorine.diymultiblock.api.recipe.io.EssentiaOutput;
import chlorine.diymultiblock.api.recipe.io.FluidOutput;
import chlorine.diymultiblock.api.recipe.io.GasOutput;
import chlorine.diymultiblock.api.recipe.io.IRecipeOutput;
import chlorine.diymultiblock.api.recipe.io.ItemOutput;
import chlorine.diymultiblock.api.recipe.io.ManaOutput;
import chlorine.diymultiblock.api.recipe.io.RedstoneOutput;
import chlorine.diymultiblock.api.recipe.io.StructureOutput;
import chlorine.diymultiblock.api.recipe.io.VisOutput;
import chlorine.diymultiblock.util.Logger;

/**
 * Registry to reconstruct IRecipeOutput from NBT.
 */
public class OutputNBTRegistry {

    private static final Map<String, Supplier<IRecipeOutput>> REGISTRY = new HashMap<>();

    static {
        register("item", () -> new ItemOutput((ItemStack) null));
        register("fluid", () -> new FluidOutput("", 0));
        register("energy", () -> new EnergyOutput(0, true));
        register("mana", () -> new ManaOutput(0, true));
        register("gas", () -> new GasOutput("", 0));
        register("essentia", () -> new EssentiaOutput("", 0));
        register("vis", () -> new VisOutput("", 0));
        register("block", () -> new BlockOutput());
        register(StructureOutput.TYPE, () -> new StructureOutput());
        register(RedstoneOutput.KEY, RedstoneOutput::new);
        // Add more integrations here as needed
    }

    public static void register(String id, Supplier<IRecipeOutput> supplier) {
        REGISTRY.put(id, supplier);
    }

    public static IRecipeOutput read(NBTTagCompound nbt) {
        String id = nbt.getString("id");
        Supplier<IRecipeOutput> supplier = REGISTRY.get(id);
        if (supplier != null) {
            IRecipeOutput output = supplier.get();
            output.readFromNBT(nbt);
            return output;
        }
        Logger.warn("Unknown output type in NBT: {}", id);
        return null;
    }
}
