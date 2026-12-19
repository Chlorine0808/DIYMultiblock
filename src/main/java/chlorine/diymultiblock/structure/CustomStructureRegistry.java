package chlorine.diymultiblock.structure;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.isAir;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.World;

import com.gtnewhorizon.structurelib.structure.AutoPlaceEnvironment;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.IStructureElementChain;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import chlorine.diymultiblock.api.modular.IMachineController;
import chlorine.diymultiblock.api.structure.core.BlockMapping;
import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.core.IStructureLayer;
import chlorine.diymultiblock.api.structure.core.ISymbolMapping;
import chlorine.diymultiblock.api.structure.core.StructureSymbols;
import chlorine.diymultiblock.api.structure.core.TieredBlockMapping;
import chlorine.diymultiblock.util.Logger;

/**
 * Registers CustomStructures with StructureLib using the new IStructureEntry API.
 */
public class CustomStructureRegistry {

    private static final Map<String, IStructureDefinition<IMachineController>> structureDefinitions = new HashMap<>();
    private static final Map<String, int[]> controllerOffsets = new HashMap<>();

    // Registered by MachineryModule.preInit()
    private static Block controllerBlock = null;

    public static void registerControllerBlock(Block block) {
        controllerBlock = block;
    }

    public static void registerAll() {
        chlorine.diymultiblock.common.tile.StructureAgent.resetMissingLog();
        structureDefinitions.clear();
        controllerOffsets.clear();

        StructureManager manager = StructureManager.getInstance();
        if (!manager.isInitialized()) {
            Logger.warn("CustomStructureRegistry: StructureManager not initialized!");
            return;
        }

        for (String name : manager.getCustomStructureNames()) {
            IStructureEntry entry = manager.getCustomStructure(name);
            if (entry != null) {
                registerStructure(entry);
            }
        }

        Logger.info("CustomStructureRegistry: Registered " + structureDefinitions.size() + " custom structure(s)");
    }

    private static void registerStructure(IStructureEntry entry) {
        if (entry.getLayers()
            .isEmpty()) {
            Logger.warn("CustomStructureRegistry: Structure '" + entry.getName() + "' has no layers!");
            return;
        }

        try {
            StructureDefinition.Builder<IMachineController> builder = StructureDefinition.builder();
            List<IStructureLayer> layers = entry.getLayers();
            List<StructureSlices.Slice> slices = StructureSlices.slices(layers);
            // The plain name keeps the shortest form, so the hologram, the auto-build, NEI and
            // sub-structure checks, which all look the structure up by name, show the minimum.
            addPiece(builder, entry, entry.getName(), StructureSlices.expand(layers, StructureSlices.mins(slices)));
            // As a tierStructures side structure it is matched and built in the min form too, and a
            // Q there only marks which cell stands on the spot.
            builder.addShape(
                SideAnchor.sidePiece(entry.getName()),
                transpose(SideAnchor.sideShape(SideAnchor.processedMinShape(entry))));
            if (!slices.isEmpty()) {
                for (int[] counts : StructureSlices.combinationsToTry(slices)) {
                    addPiece(
                        builder,
                        entry,
                        StructureSlices.pieceName(entry.getName(), counts),
                        StructureSlices.expand(layers, counts));
                }
            }

            if (controllerBlock == null) {
                Logger.warn(
                    "CustomStructureRegistry: no controller block registered — call registerControllerBlock() in preInit");
            } else {
                builder.addElement(
                    StructureSymbols.CONTROLLER,
                    wrapTracking(StructureSymbols.CONTROLLER, ofBlock(controllerBlock, 0)));
            }
            // The controller's cell and the empty ones are wrapped like any other symbol.
            // Neither holds a block worth taking, which is why they were left bare, but an
            // effect placed at a cell wants the position whatever the cell holds.
            OwnBlockSwapElement.OwnBlock own = ownBlocks(entry);
            builder.addElement(
                StructureSymbols.AIR,
                wrapTracking(StructureSymbols.AIR, new OwnBlockSwapElement<>(isAir(), true, own)));

            // Add dynamic mappings
            for (Map.Entry<Character, ISymbolMapping> mapEntry : entry.getMappings()
                .entrySet()) {
                char symbol = mapEntry.getKey();
                if (StructureSymbols.isReserved(symbol)) continue;

                IStructureElement<IMachineController> element = createElementFromMapping(mapEntry.getValue());
                if (element != null) {
                    builder.addElement(symbol, wrapTracking(symbol, new OwnBlockSwapElement<>(element, false, own)));
                } else {
                    Logger.warn(
                        "CustomStructureRegistry: Failed to create element for symbol '" + symbol
                            + "' in structure '"
                            + entry.getName()
                            + "'");
                }
            }

            IStructureDefinition<IMachineController> definition = builder.build();
            structureDefinitions.put(entry.getName(), definition);
            Logger.info("CustomStructureRegistry: SUCCESS - Structure '" + entry.getName() + "' registered!");

        } catch (Exception e) {
            Logger.error("CustomStructureRegistry: Failed to register structure '" + entry.getName() + "'", e);
        }
    }

    private static void addPiece(StructureDefinition.Builder<IMachineController> builder, IStructureEntry entry,
        String piece, String[][] shape) {
        // Orientation lives in StructureShape so structure IO patterns, which reuse this
        // same layers/rows vocabulary, land the same way up.
        String[][] processedShape = StructureShape.process(shape, entry.getDefaultFacing());

        // {col, layer, row} -> {A, B, C} of the PROCESSED shape
        controllerOffsets.put(piece, StructureShape.findControllerOffset(processedShape));
        builder.addShape(piece, transpose(processedShape));
    }

    public static IStructureDefinition<IMachineController> getDefinition(String name) {
        return structureDefinitions.get(name);
    }

    public static boolean hasDefinition(String name) {
        return structureDefinitions.containsKey(name);
    }

    public static int[] getControllerOffset(String name) {
        return controllerOffsets.getOrDefault(name, new int[] { 0, 0, 0 });
    }

    /**
     * The offset to show or build a structure at: where Q stands once it is registered, otherwise the JSON
     * controllerOffset, otherwise {@code fallback}.
     */
    public static int[] displayOffset(String name, int[] fromJson, int[] fallback) {
        int[] fromQ = controllerOffsets.get(name);
        return chooseOffset(fromQ != null ? fromQ.clone() : null, fromJson, fallback);
    }

    /** {0,0,0} from Q is a real offset (Q at the shape's corner), not "unknown". */
    static int[] chooseOffset(int[] fromQ, int[] fromJson, int[] fallback) {
        if (fromQ != null) return fromQ;
        return fromJson != null ? fromJson : fallback;
    }

    /**
     * StructureLib's "Missing block" line, said per cell. It names every candidate a cell lacked, even when a later
     * one was placed, so a click reports the open cells once through the blueprint's own list instead.
     */
    private static boolean perCell(IChatComponent message) {
        return message instanceof ChatComponentTranslation translation
            && "structurelib.autoplace.missing_block".equals(translation.getKey());
    }

    private static IStructureElement<IMachineController> wrapTracking(char symbol,
        IStructureElement<IMachineController> element) {
        return new IStructureElementChain<IMachineController>() {

            @Override
            public boolean check(IMachineController t, World world, int x, int y, int z) {
                t.trackSymbolPosition(symbol, x, y, z);
                boolean result = element.check(t, world, x, y, z);
                if (result) {
                    t.finalizeSymbolPosition(symbol, x, y, z);
                }
                return result;
            }

            @Override
            public boolean spawnHint(IMachineController t, World world, int x, int y, int z, ItemStack trigger) {
                return element.spawnHint(t, world, x, y, z, trigger);
            }

            @Override
            public boolean placeBlock(IMachineController t, World world, int x, int y, int z, ItemStack trigger) {
                return element.placeBlock(t, world, x, y, z, trigger);
            }

            @Override
            public BlocksToPlace getBlocksToPlace(IMachineController t, World world, int x, int y, int z,
                ItemStack trigger, AutoPlaceEnvironment env) {
                return element.getBlocksToPlace(t, world, x, y, z, trigger, env);
            }

            /**
             * One fallback, so the chain's own loop adds nothing; this is where a click's chat is filtered and where
             * a counting walk learns the open cells (SH2).
             */
            @Override
            public PlaceResult survivalPlaceBlock(IMachineController t, World world, int x, int y, int z,
                ItemStack trigger, AutoPlaceEnvironment env) {
                if (OpenCells.counting()) {
                    if (!element.check(t, world, x, y, z)) {
                        OpenCells.add(element.getBlocksToPlace(t, world, x, y, z, trigger, env));
                    }
                    return PlaceResult.REJECT_CONTINUE;
                }
                Consumer<IChatComponent> chatter = env.getChatter();
                if (chatter == null) return element.survivalPlaceBlock(t, world, x, y, z, trigger, env);
                return element.survivalPlaceBlock(
                    t,
                    world,
                    x,
                    y,
                    z,
                    trigger,
                    env.withChatter(
                        ClickChat
                            .filter(chatter, IChatComponent::getUnformattedText, CustomStructureRegistry::perCell)));
            }

            @Override
            @SuppressWarnings("unchecked")
            public IStructureElement<IMachineController>[] fallbacks() {
                return new IStructureElement[] { element };
            }
        };
    }

    /**
     * The blocks the structure is built from, ports and other blocks with a TileEntity left out, so a
     * blueprint's survival build may move them aside (BG11) but never takes a port's contents apart.
     */
    private static OwnBlockSwapElement.OwnBlock ownBlocks(IStructureEntry entry) {
        Map<Block, Set<Integer>> metas = new HashMap<>();
        Set<Block> anyMeta = new HashSet<>();
        for (ISymbolMapping mapping : entry.getMappings()
            .values()) {
            List<String> ids = new ArrayList<>();
            if (mapping instanceof TieredBlockMapping tiered) {
                ids.addAll(
                    tiered.getTiers()
                        .keySet());
            } else if (mapping instanceof BlockMapping block) {
                if (block.getBlockId() != null) ids.add(block.getBlockId());
                if (block.getBlockIds() != null) ids.addAll(block.getBlockIds());
            }
            for (String id : ids) {
                BlockResolver.ResolvedBlock resolved = BlockResolver.resolve(id);
                if (resolved == null || resolved.block == null || resolved.isAir || resolved.isAny) continue;
                if (resolved.anyMeta) anyMeta.add(resolved.block);
                else metas.computeIfAbsent(resolved.block, b -> new HashSet<>())
                    .add(resolved.meta);
            }
        }
        return (world, x, y, z) -> {
            Block block = world.getBlock(x, y, z);
            int meta = world.getBlockMetadata(x, y, z);
            if (block.hasTileEntity(meta)) return false;
            if (anyMeta.contains(block)) return true;
            Set<Integer> known = metas.get(block);
            return known != null && known.contains(meta);
        };
    }

    private static IStructureElement<IMachineController> createElementFromMapping(ISymbolMapping mapping) {
        if (mapping instanceof BlockMapping) {
            BlockMapping bm = (BlockMapping) mapping;
            if (bm.getBlockId() != null) {
                return BlockResolver.createElement(bm.getBlockId());
            } else if (bm.getBlockIds() != null) {
                return BlockResolver.createChainElementWithTileAdder(bm.getBlockIds());
            }
        } else if (mapping instanceof TieredBlockMapping) {
            TieredBlockMapping tm = (TieredBlockMapping) mapping;
            return BlockResolver.createTieredElementWithTileAdder(tm.getComponentName(), tm.getTiers());
        }
        return null;
    }

    public static Set<String> getRegisteredNames() {
        return new HashSet<>(structureDefinitions.keySet());
    }
}
