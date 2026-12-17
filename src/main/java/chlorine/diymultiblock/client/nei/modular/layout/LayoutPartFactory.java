package chlorine.diymultiblock.client.nei.modular.layout;

import java.awt.Rectangle;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import net.minecraft.item.ItemStack;

import chlorine.diymultiblock.api.recipe.io.BlockInput;
import chlorine.diymultiblock.api.recipe.io.BlockOutput;
import chlorine.diymultiblock.api.recipe.io.EnergyInput;
import chlorine.diymultiblock.api.recipe.io.EnergyOutput;
import chlorine.diymultiblock.api.recipe.io.EssentiaInput;
import chlorine.diymultiblock.api.recipe.io.EssentiaOutput;
import chlorine.diymultiblock.api.recipe.io.FluidInput;
import chlorine.diymultiblock.api.recipe.io.FluidOutput;
import chlorine.diymultiblock.api.recipe.io.GasInput;
import chlorine.diymultiblock.api.recipe.io.GasOutput;
import chlorine.diymultiblock.api.recipe.io.ItemInput;
import chlorine.diymultiblock.api.recipe.io.ItemOutput;
import chlorine.diymultiblock.api.recipe.io.ManaInput;
import chlorine.diymultiblock.api.recipe.io.ManaOutput;
import chlorine.diymultiblock.api.recipe.io.RedstoneInput;
import chlorine.diymultiblock.api.recipe.io.RedstoneOutput;
import chlorine.diymultiblock.api.recipe.io.StructureInput;
import chlorine.diymultiblock.api.recipe.io.StructureOutput;
import chlorine.diymultiblock.api.recipe.io.VisInput;
import chlorine.diymultiblock.api.recipe.io.VisOutput;
import chlorine.diymultiblock.client.nei.base.PositionedFluidTank;
import chlorine.diymultiblock.client.nei.base.PositionedStackAdv;
import chlorine.diymultiblock.client.nei.modular.renderer.INEIPositionedRenderer;
import chlorine.diymultiblock.client.nei.modular.renderer.NEIRendererFactory;
import chlorine.diymultiblock.client.nei.modular.renderer.PositionedEnergy;

public class LayoutPartFactory {

    private static final Map<Class<?>, Function<Object, RecipeLayoutPart<?>>> REGISTRY = new HashMap<>();

    static {
        // --- Items ---
        register(ItemInput.class, in -> {
            ItemInput itemIn = (ItemInput) in;
            if (itemIn.getItems()
                .isEmpty()) return null;
            List<String> notes = IoNotes.of(itemIn.getInterval(), itemIn.isConsume());
            return new LayoutPartItem(new PositionedStackAdv(itemIn.getItems(), 0, 0, notes));
        });
        register(ItemOutput.class, out -> {
            ItemOutput itemOut = (ItemOutput) out;
            if (itemOut.getItems()
                .isEmpty()) return null;
            List<String> notes = IoNotes.of(itemOut.getInterval(), true);
            return new LayoutPartItem(new PositionedStackAdv(itemOut.getItems(), 0, 0, notes));
        });

        // --- Blocks in structure cells ---
        register(BlockInput.class, LayoutPartBlock::of);
        register(BlockOutput.class, LayoutPartBlock::of);

        // --- Structure patterns ---
        register(StructureInput.class, LayoutPartStructure::of);
        register(StructureOutput.class, LayoutPartStructure::of);
        register(RedstoneInput.class, LayoutPartRedstone::of);
        register(RedstoneOutput.class, LayoutPartRedstone::of);

        // --- Fluids ---
        register(FluidInput.class, in -> {
            FluidInput fluidIn = (FluidInput) in;
            return new LayoutPartFluid(
                new PositionedFluidTank(fluidIn.getFluid(), new Rectangle(0, 0, 16, 16))
                    .addToTooltip(IoNotes.of(fluidIn.getInterval(), fluidIn.isConsume())));
        });
        register(FluidOutput.class, out -> {
            FluidOutput fluidOut = (FluidOutput) out;
            return new LayoutPartFluid(
                new PositionedFluidTank(fluidOut.getFluid(), new Rectangle(0, 0, 16, 16))
                    .addToTooltip(IoNotes.of(fluidOut.getInterval(), true)));
        });

        // --- Energy ---
        register(EnergyInput.class, in -> {
            EnergyInput energyIn = (EnergyInput) in;
            return new LayoutPartEnergy(
                new PositionedEnergy(energyIn.getAmount(), energyIn.isPerTick(), new Rectangle(0, 0, 16, 64)));
        });
        register(EnergyOutput.class, out -> {
            EnergyOutput energyOut = (EnergyOutput) out;
            return new LayoutPartEnergy(
                new PositionedEnergy(energyOut.getAmount(), energyOut.isPerTick(), new Rectangle(0, 0, 16, 64)));
        });

        // --- Mana ---
        register(ManaInput.class, in -> {
            INEIPositionedRenderer r = NEIRendererFactory.createManaRenderer(in, null, new Rectangle(0, 0, 100, 8));
            return r != null ? new LayoutPartMana(r) : null;
        });
        register(ManaOutput.class, out -> {
            INEIPositionedRenderer r = NEIRendererFactory.createManaRenderer(null, out, new Rectangle(0, 0, 100, 8));
            return r != null ? new LayoutPartMana(r) : null;
        });

        // --- Gas ---
        register(GasInput.class, in -> {
            INEIPositionedRenderer r = NEIRendererFactory.createGasRenderer(in, null, new Rectangle(0, 0, 16, 16));
            return r != null ? new LayoutPartGas(r) : null;
        });
        register(GasOutput.class, out -> {
            INEIPositionedRenderer r = NEIRendererFactory.createGasRenderer(null, out, new Rectangle(0, 0, 16, 16));
            return r != null ? new LayoutPartGas(r) : null;
        });

        // --- Vis ---
        register(VisInput.class, in -> {
            INEIPositionedRenderer r = NEIRendererFactory.createAspectRenderer(in, null, new Rectangle(0, 0, 16, 16));
            return r != null ? new LayoutPartVis(r) : null;
        });
        register(VisOutput.class, out -> {
            INEIPositionedRenderer r = NEIRendererFactory.createAspectRenderer(null, out, new Rectangle(0, 0, 16, 16));
            return r != null ? new LayoutPartVis(r) : null;
        });

        // --- Essentia ---
        register(EssentiaInput.class, in -> {
            EssentiaInput essIn = (EssentiaInput) in;
            ItemStack aspectStack = NEIRendererFactory.createEssentiaItemStack(essIn.getAspectTag());
            if (aspectStack != null) {
                aspectStack.stackSize = Math.max(1, essIn.getAmount());
                return new LayoutPartItem(aspectStack);
            }
            INEIPositionedRenderer r = NEIRendererFactory.createAspectRenderer(in, null, new Rectangle(0, 0, 16, 16));
            return r != null ? new LayoutPartEssentia(r) : null;
        });
        register(EssentiaOutput.class, out -> {
            EssentiaOutput essOut = (EssentiaOutput) out;
            ItemStack aspectStack = NEIRendererFactory.createEssentiaItemStack(essOut.getAspectTag());
            if (aspectStack != null) {
                aspectStack.stackSize = Math.max(1, essOut.getAmount());
                return new LayoutPartItem(aspectStack);
            }
            INEIPositionedRenderer r = NEIRendererFactory.createAspectRenderer(null, out, new Rectangle(0, 0, 16, 16));
            return r != null ? new LayoutPartEssentia(r) : null;
        });
    }

    @SuppressWarnings("unchecked")
    private static <T> void register(Class<T> clazz, Function<T, RecipeLayoutPart<?>> creator) {
        REGISTRY.put(clazz, (Function<Object, RecipeLayoutPart<?>>) creator);
    }

    public static RecipeLayoutPart<?> create(Object inputOrOutput) {
        if (inputOrOutput == null) return null;
        Class<?> clazz = inputOrOutput.getClass();

        // Fast exact match lookup
        Function<Object, RecipeLayoutPart<?>> creator = REGISTRY.get(clazz);
        if (creator != null) {
            return creator.apply(inputOrOutput);
        }

        // Fallback for subclasses
        for (Map.Entry<Class<?>, Function<Object, RecipeLayoutPart<?>>> entry : REGISTRY.entrySet()) {
            if (entry.getKey()
                .isAssignableFrom(clazz)) {
                return entry.getValue()
                    .apply(inputOrOutput);
            }
        }

        return null; // Unsupported type
    }
}
