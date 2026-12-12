package chlorine.diymultiblock.client.gui.blueprint;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.utils.fakeworld.BlockInfo;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.gtnewhorizon.gtnhlib.blockpos.BlockPos;
import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;
import com.gtnewhorizon.structurelib.alignment.enumerable.Flip;
import com.gtnewhorizon.structurelib.alignment.enumerable.Rotation;

import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.core.StructureSymbols;
import chlorine.diymultiblock.common.init.MachineryBlocks;
import chlorine.diymultiblock.common.item.ItemMachineBlueprint;
import chlorine.diymultiblock.common.tile.TEMachineController;
import chlorine.diymultiblock.structure.BlockResolver;
import chlorine.diymultiblock.structure.BlueprintPlan;
import chlorine.diymultiblock.structure.BuildSettings;
import chlorine.diymultiblock.structure.StructureManager;

/**
 * The blueprint GUI's 3D view of the chosen form (C6 P5): drag to turn, scroll to zoom, and the
 * buttons below cut the top layers away one at a time.
 */
public final class BlueprintPreview {

    private BlueprintPreview() {}

    public static ParentWidget<?> create(Supplier<ItemStack> blueprint, int width, int height) {
        ReplaceableSchema schema = new ReplaceableSchema();
        int[] top = { Integer.MAX_VALUE, 0 }; // shown top layer, layer count
        String[] shown = { null };
        schema.setRenderFilter((pos, info) -> pos.getY() <= top[0]);

        BlueprintSceneWidget view = new BlueprintSceneWidget(schema).size(width, height)
            .pos(0, 0);
        view.onUpdateListener(w -> {
            ItemStack stack = blueprint.get();
            String key = key(stack);
            if (key.equals(shown[0])) return;
            shown[0] = key;
            top[1] = fill(schema, stack);
            top[0] = Integer.MAX_VALUE;
            view.fit(schema.extent());
        });

        ButtonWidget<?> lower = new ButtonWidget<>().size(12, 12)
            .pos(0, height + 2)
            .overlay(IKey.str("<"))
            .onMousePressed(b -> {
                int current = top[0] == Integer.MAX_VALUE ? top[1] - 1 : top[0];
                top[0] = Math.max(0, current - 1);
                return true;
            });
        ButtonWidget<?> raise = new ButtonWidget<>().size(12, 12)
            .pos(width - 12, height + 2)
            .overlay(IKey.str(">"))
            .onMousePressed(b -> {
                if (top[0] != Integer.MAX_VALUE) top[0] = top[0] + 1 >= top[1] - 1 ? Integer.MAX_VALUE : top[0] + 1;
                return true;
            });
        IWidget label = IKey
            .dynamic(
                () -> IKey
                    .lang("gui.diymultiblock.blueprint.cut", top[0] == Integer.MAX_VALUE ? top[1] : top[0] + 1, top[1])
                    .get())
            .asWidget()
            .pos(16, height + 4);

        return new ParentWidget<>().size(width, height + 14)
            .child(view)
            .child(lower)
            .child(label)
            .child(raise);
    }

    private static String key(ItemStack stack) {
        if (stack == null || !stack.hasTagCompound()) return "";
        return stack.getTagCompound()
            .toString();
    }

    /** Puts the chosen form into the schema: the first layer on top, rows along z. Returns the layer count. */
    private static int fill(ReplaceableSchema schema, ItemStack stack) {
        Map<BlockPos, BlockInfo> blocks = new LinkedHashMap<>();
        String name = ItemMachineBlueprint.getStructureName(stack);
        IStructureEntry entry = name == null ? null
            : StructureManager.getInstance()
                .getCustomStructure(name);
        if (entry == null) {
            schema.replace(blocks);
            return 0;
        }
        BuildSettings settings = ItemMachineBlueprint.getBuildSettings(stack)
            .clampTo(entry);
        String[][] shape = BlueprintPlan.shape(entry, settings);
        BlockPos controller = null;
        for (int layer = 0; layer < shape.length; layer++) {
            int y = shape.length - 1 - layer; // layers are written top first
            for (int z = 0; z < shape[layer].length; z++) {
                String row = shape[layer][z];
                for (int x = 0; x < row.length(); x++) {
                    BlockInfo info = infoFor(entry, settings, row.charAt(x));
                    if (info != null) blocks.put(new BlockPos(x, y, z), info);
                    if (row.charAt(x) == StructureSymbols.CONTROLLER) controller = new BlockPos(x, y, z);
                }
            }
        }
        schema.replace(blocks);
        if (controller != null) faceFront(schema, controller, entry.getDefaultFacing());
        return shape.length;
    }

    /** A new controller faces north, the back row here; turn it to the front the player builds from. */
    private static void faceFront(ReplaceableSchema schema, BlockPos at, String defaultFacing) {
        TileEntity te = schema.getWorld()
            .getTileEntity(at.getX(), at.getY(), at.getZ());
        if (te instanceof TEMachineController controller) {
            controller.setExtendedFacing(
                ExtendedFacing.of(BlueprintPlan.previewFront(defaultFacing), Rotation.NORMAL, Flip.NONE));
        }
    }

    private static BlockInfo infoFor(IStructureEntry entry, BuildSettings settings, char symbol) {
        if (symbol == StructureSymbols.CONTROLLER) {
            return new BlockInfo(MachineryBlocks.MACHINE_CONTROLLER.getBlock());
        }
        BlockResolver.ResolvedBlock resolved = BlockResolver.resolve(BlueprintPlan.blockFor(entry, settings, symbol));
        if (resolved == null || resolved.block == null) return null;
        return new BlockInfo(resolved.block, resolved.anyMeta ? 0 : resolved.meta);
    }
}
