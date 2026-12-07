package chlorine.diymultiblock.common.dump;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.StatCollector;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import com.google.gson.JsonObject;

/** Reads the registries Forge and vanilla own: fluids, oredict, biomes, dimensions, enchantments, potion effects. */
final class VanillaDump {

    private VanillaDump() {}

    static DumpCollector fluids(DumpCollector out) {
        for (Map.Entry<String, Fluid> e : FluidRegistry.getRegisteredFluids()
            .entrySet()) {
            final String name = e.getKey();
            final Fluid fluid = e.getValue();
            out.attempt(name, () -> {
                JsonObject row = new JsonObject();
                row.addProperty("name", name);
                row.addProperty("displayName", fluid.getLocalizedName(new FluidStack(fluid, 1)));
                String owner = registeringName(fluid);
                if (owner == null) {
                    Block block = fluid.getBlock();
                    owner = block == null ? null : Block.blockRegistry.getNameForObject(block);
                }
                if (owner != null) row.addProperty("mod", DumpFormat.modOf(owner));
                row.addProperty("temperature", fluid.getTemperature());
                row.addProperty("gaseous", fluid.isGaseous());
                return row;
            });
        }
        return out;
    }

    /** "modid:name" under the mod that registered the fluid; null when Forge lost track of it. */
    private static String registeringName(Fluid fluid) {
        try {
            return FluidRegistry.getDefaultFluidName(fluid);
        } catch (IllegalStateException e) {
            return null;
        }
    }

    static DumpCollector oredict(DumpCollector out) {
        for (final String name : OreDictionary.getOreNames()) {
            out.attempt(name, () -> {
                List<String> entries = new ArrayList<>();
                for (ItemStack stack : OreDictionary.getOres(name)) {
                    String id = Item.itemRegistry.getNameForObject(stack.getItem());
                    if (id != null) entries.add(DumpFormat.oreEntry(id, stack.getItemDamage()));
                }
                return DumpFormat.oreRow(name, entries);
            });
        }
        return out;
    }

    static DumpCollector biomes(DumpCollector out) {
        for (final BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) {
            if (biome == null) continue;
            out.attempt("biome " + biome.biomeID, () -> {
                JsonObject row = new JsonObject();
                row.addProperty("name", biome.biomeName);
                row.addProperty("id", biome.biomeID);
                row.addProperty("temperature", biome.temperature);
                row.addProperty("rainfall", biome.rainfall);
                List<String> types = new ArrayList<>();
                for (BiomeDictionary.Type type : BiomeDictionary.getTypesForBiome(biome)) {
                    types.add(type.name());
                }
                row.add("types", DumpFormat.stringArray(types));
                return row;
            });
        }
        return out;
    }

    static DumpCollector dimensions(DumpCollector out) {
        List<Integer> ids = new ArrayList<>(Arrays.asList(DimensionManager.getStaticDimensionIDs()));
        Collections.sort(ids);
        for (final int id : ids) {
            out.attempt("dimension " + id, () -> {
                JsonObject row = new JsonObject();
                row.addProperty("id", id);
                // The provider can throw while constructing; the id alone is still worth listing.
                try {
                    WorldProvider provider = WorldProvider.getProviderForDimension(id);
                    row.addProperty("name", provider.getDimensionName());
                    row.addProperty(
                        "provider",
                        provider.getClass()
                            .getName());
                } catch (Throwable t) {
                    row.add("name", com.google.gson.JsonNull.INSTANCE);
                }
                return row;
            });
        }
        return out;
    }

    static DumpCollector enchantments(DumpCollector out) {
        for (final Enchantment enchantment : Enchantment.enchantmentsList) {
            if (enchantment == null) continue;
            out.attempt("enchantment " + enchantment.effectId, () -> {
                JsonObject row = new JsonObject();
                row.addProperty("id", enchantment.effectId);
                row.addProperty("name", enchantment.getName());
                row.addProperty("displayName", StatCollector.translateToLocal(enchantment.getName()));
                // The enchantment list keeps no owner; the class's jar is the best clue.
                String mod = ModOwner.ofClass(enchantment.getClass());
                if (mod != null) row.addProperty("mod", mod);
                row.addProperty("maxLevel", enchantment.getMaxLevel());
                return row;
            });
        }
        return out;
    }

    /** Every potion effect, mods' included (Thaumcraft's warp effects and the like). */
    static DumpCollector potions(DumpCollector out) {
        for (final Potion potion : Potion.potionTypes) {
            if (potion == null) continue;
            out.attempt("potion " + potion.id, () -> {
                JsonObject row = new JsonObject();
                row.addProperty("id", potion.id);
                row.addProperty("name", potion.getName());
                row.addProperty("displayName", StatCollector.translateToLocal(potion.getName()));
                String mod = ModOwner.ofClass(potion.getClass());
                if (mod != null) row.addProperty("mod", mod);
                return row;
            });
        }
        return out;
    }
}
