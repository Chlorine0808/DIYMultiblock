package chlorine.diymultiblock.common.tile;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import net.minecraft.block.Block;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

import com.gtnewhorizon.structurelib.structure.IStructureDefinition;

import chlorine.diymultiblock.api.enums.EnumIO;
import chlorine.diymultiblock.api.modular.IMachineController;
import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.modular.IPortType;
import chlorine.diymultiblock.api.recipe.visitor.PortRegistrationVisitor;
import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.core.ISymbolMapping;
import chlorine.diymultiblock.api.structure.core.TierStructureRef;
import chlorine.diymultiblock.api.structure.core.TieredBlockMapping;
import chlorine.diymultiblock.api.text.LangText;
import chlorine.diymultiblock.common.network.PacketHandler;
import chlorine.diymultiblock.common.network.PacketStructureTint;
import chlorine.diymultiblock.structure.CustomStructureRegistry;
import chlorine.diymultiblock.structure.SideAnchor;
import chlorine.diymultiblock.structure.StructureCellLocator;
import chlorine.diymultiblock.structure.StructureManager;
import chlorine.diymultiblock.structure.StructureSlices;
import chlorine.diymultiblock.util.Logger;

/**
 * Handles structure-related logic for {@link TEMachineController}.
 */
public class StructureAgent {

    private final TEMachineController controller;

    private String customStructureName = null;
    private Integer structureTintColor = null;
    private final Map<String, Integer> componentTiers = new HashMap<>();
    /** How many times the repeats stood at the last formation, all slices together; 0 without one. */
    private int sliceCount = 0;
    /** Slice name to how many times it stood at the last formation, in slice order. */
    private final Map<String, Integer> sliceCounts = new LinkedHashMap<>();
    private final Set<ChunkCoordinates> structureBlockPositions = new HashSet<>();
    /** Why the structure did not form, as keys; null when nothing is wrong. */
    private LangText lastValidationError = null;
    private boolean isPhysicallyValid = false;

    /** Shared by all agents; CustomStructureRegistry.registerAll resets it so a reload may log again. */
    static final MissingStructureLog MISSING = new MissingStructureLog();

    private final Map<Character, List<ChunkCoordinates>> symbolPositions = new HashMap<>();
    private final Map<ChunkCoordinates, Character> posToSymbol = new HashMap<>();

    /**
     * Which pattern cell each tracked position occupies, in structure-local (ABC) coordinates.
     * <p>
     * Derived state, rebuilt by every structure check alongside {@link #symbolPositions}. It is not
     * persisted for the same reason that map is not restored: the check repopulates both.
     */
    private final Map<ChunkCoordinates, int[]> symbolCells = new HashMap<>();

    /**
     * The controller's own cell in the pattern, as handed to the last structure check.
     * <p>
     * {@link #structureCheck} is the only place this arrives, and the scan runs underneath it, so
     * it has to be parked somewhere {@link #finalizeSymbolPosition} can read.
     */
    private final int[] structureOriginOffset = new int[3];

    public StructureAgent(TEMachineController controller) {
        this.controller = Objects.requireNonNull(controller, "controller");
    }

    // ========== Structure Definition ==========

    public IStructureDefinition<IMachineController> getStructureDefinition() {
        // Check for custom structure first
        if (customStructureName != null && !customStructureName.isEmpty()) {
            IStructureDefinition<IMachineController> customDef = CustomStructureRegistry
                .getDefinition(customStructureName);
            if (customDef != null) {
                return customDef;
            }
        }
        return null;
    }

    public int[][] getOffSet() {
        // Get offset from custom structure registry
        if (customStructureName != null && !customStructureName.isEmpty()) {
            int[] offset = CustomStructureRegistry.getControllerOffset(customStructureName);
            if (offset != null) {
                return new int[][] { offset };
            }
        }
        // Default offset (no structure)
        return new int[][] { { 0, 0, 0 } };
    }

    public String getStructurePieceName() {
        // CustomStructureRegistry registers shapes using the structure name
        return customStructureName != null ? customStructureName : "main";
    }

    // ========== Structure Parts Tracking ==========

    public void resetStructure() {
        if (controller.getWorldObj() == null) {
            clearInternalData();
            return;
        }

        // Clear cache ONLY on server-side
        if (!controller.getWorldObj().isRemote) {
            // Send packet to clients to clear color
            if (!structureBlockPositions.isEmpty()) {
                sendClearPacket(new ArrayList<>(structureBlockPositions));
            }
        }

        clearInternalData();
    }

    private void clearInternalData() {
        structureBlockPositions.clear();
        componentTiers.clear();
        sliceCount = 0;
        sliceCounts.clear();
        controller.getPortManager()
            .clear();
        clearSymbolPositions();
    }

    // ========== Symbol Tracking ==========

    /**
     * @return the {@code {a, b, c}} pattern cell at that position, or null if the position is not
     *         part of the currently formed structure. The array belongs to the caller.
     */
    public int[] getSymbolCell(int x, int y, int z) {
        int[] cell = symbolCells.get(new ChunkCoordinates(x, y, z));
        return cell == null ? null : cell.clone();
    }

    /**
     * The inverse of {@link #getSymbolCell}, and the reason structure IO can reach past the
     * machine: this resolves any cell, not only the ones the scan reported.
     * <p>
     * The same three values the scan was given -- facing, controller position, controller offset --
     * are all here, which is why the arithmetic is done on this side rather than handed out.
     */
    public int[] getCellPosition(int a, int b, int c) {
        return StructureCellLocator.toWorld(
            controller.getExtendedFacing(),
            controller.xCoord,
            controller.yCoord,
            controller.zCoord,
            structureOriginOffset,
            a,
            b,
            c);
    }

    public void clearSymbolPositions() {
        symbolPositions.clear();
        posToSymbol.clear();
        symbolCells.clear();
    }

    public void trackSymbolPosition(char symbol, int x, int y, int z) {
        posToSymbol.put(new ChunkCoordinates(x, y, z), symbol);
    }

    public void finalizeSymbolPosition(char symbol, int x, int y, int z) {
        ChunkCoordinates coord = new ChunkCoordinates(x, y, z);
        symbolPositions.computeIfAbsent(symbol, k -> new ArrayList<>())
            .add(coord);
        symbolCells.put(
            coord,
            StructureCellLocator.locate(
                controller.getExtendedFacing(),
                controller.xCoord,
                controller.yCoord,
                controller.zCoord,
                structureOriginOffset,
                x,
                y,
                z));
    }

    public Character getSymbolAt(int x, int y, int z) {
        return posToSymbol.get(new ChunkCoordinates(x, y, z));
    }

    public List<ChunkCoordinates> getSymbolPositions(char symbol) {
        return symbolPositions.getOrDefault(symbol, new ArrayList<>());
    }

    private void sendClearPacket(Collection<ChunkCoordinates> positions) {
        if (positions == null || positions.isEmpty()) return;

        StructureTintCache.clearAll(controller.getWorldObj(), positions);

        // Include controller position in clear list
        ArrayList<ChunkCoordinates> allPositions = new ArrayList<>(positions);
        allPositions.add(new ChunkCoordinates(controller.xCoord, controller.yCoord, controller.zCoord));

        PacketStructureTint clearPacket = PacketStructureTint
            .createClear(controller.getWorldObj().provider.dimensionId, allPositions);
        PacketHandler.sendToAllAround(clearPacket, controller);

        // Trigger block updates on server
        for (ChunkCoordinates pos : positions) {
            controller.getWorldObj()
                .markBlockForUpdate(pos.posX, pos.posY, pos.posZ);
        }
    }

    public boolean addToMachine(Block block, int meta, int x, int y, int z) {
        // Track all structure block positions
        structureBlockPositions.add(new ChunkCoordinates(x, y, z));

        TileEntity te = controller.getWorldObj()
            .getTileEntity(x, y, z);
        if (!(te instanceof IModularPort port)) {
            return false;
        }

        PortRegistrationVisitor visitor = new PortRegistrationVisitor(controller);
        visitor.register(port);
        return true;
    }

    /**
     * Add a position to the structure block positions list.
     * Used by addPortFromStructure to track port positions.
     */
    public void addStructurePosition(int x, int y, int z) {
        structureBlockPositions.add(new ChunkCoordinates(x, y, z));
    }

    public void setStructureBlockPositions(List<ChunkCoordinates> positions) {
        structureBlockPositions.clear();
        structureBlockPositions.addAll(positions);
    }

    // ========== Structure Validation ==========

    /**
     * Whether every chunk the formed structure stands in is loaded, judged without loading any. The cells of
     * the last check are exact; with none (a world just loaded) or with side structures, the square around the
     * controller that the structure sizes could reach stands in for them.
     */
    StructureLoadState.State loadState() {
        World world = controller.getWorldObj();
        IStructureEntry entry = getCustomProperties();
        boolean guess = structureBlockPositions.isEmpty() || (entry != null && entry.getTierStructures() != null
            && !entry.getTierStructures()
                .isEmpty());
        return StructureLoadState.of(
            structureBlockPositions,
            guess,
            controller.xCoord,
            controller.zCoord,
            guess ? reachOf(entry) : 0,
            (cx, cz) -> world.blockExists((cx << 4) + 8, 64, (cz << 4) + 8));
    }

    /** A generous reach: the sum of the sizes of the structure and its side structures, and their offsets. */
    private static int reachOf(IStructureEntry entry) {
        if (entry == null) return 32;
        int reach = sizeOf(entry);
        if (entry.getTierStructures() != null) {
            for (TierStructureRef ref : entry.getTierStructures()) {
                IStructureEntry sub = StructureManager.getInstance()
                    .getStructureEntry(ref.getStructureName());
                if (sub != null) reach += sizeOf(sub);
                for (TierStructureRef.OffsetPair pair : ref.getOffsetPairs()) {
                    for (int v : pair.target) reach += Math.abs(v);
                }
            }
        }
        return Math.min(reach, 96);
    }

    private static int sizeOf(IStructureEntry entry) {
        int rows = 0, width = 0;
        List<chlorine.diymultiblock.api.structure.core.IStructureLayer> layers = entry.getLayers();
        if (layers == null) return 16;
        for (chlorine.diymultiblock.api.structure.core.IStructureLayer layer : layers) {
            rows = Math.max(
                rows,
                layer.getRows()
                    .size());
            for (String row : layer.getRows()) width = Math.max(width, row.length());
        }
        return layers.size() + rows + width;
    }

    public boolean structureCheck(String piece, int ox, int oy, int oz) {
        lastValidationError = null;

        Set<ChunkCoordinates> oldPositions = new HashSet<>(structureBlockPositions);

        clearInternalData();

        IStructureDefinition<IMachineController> def = getStructureDefinition();
        if (def == null) {
            // No blueprint at all is the "insert blueprint" state, not a missing structure.
            boolean named = customStructureName != null && !customStructureName.isEmpty();
            if (named && MISSING.firstTime(customStructureName)) {
                Logger.error(
                    "StructureAgent: no structure named '{}' (JSON missing or failed to load); machines using it are unformed.",
                    customStructureName);
            }
            // A formed machine must not stay formed on a blueprint that no longer exists.
            dropFormation(oldPositions);
            if (named) lastValidationError = LangText.key("gui.status.structure_not_found", customStructureName);
            return false;
        }

        IStructureEntry entry = customStructureName != null ? StructureManager.getInstance()
            .getCustomStructure(customStructureName) : null;
        List<StructureSlices.Slice> slices = entry != null ? StructureSlices.slices(entry.getLayers())
            : Collections.emptyList();
        boolean valid;
        if (slices.isEmpty()) {
            valid = checkPiece(def, piece, ox, oy, oz);
        } else {
            // Each combination of counts is its own piece with its own controller offset. A failed
            // one leaves tracked positions and ports behind, so every attempt starts from a clean slate.
            int[] formed = StructureSlices.firstMatch(slices, counts -> {
                clearInternalData();
                String countPiece = StructureSlices.pieceName(customStructureName, counts);
                int[] offset = CustomStructureRegistry.getControllerOffset(countPiece);
                return checkPiece(def, countPiece, offset[0], offset[1], offset[2]);
            });
            valid = formed != null;
            if (valid) {
                sliceCounts.putAll(StructureSlices.named(slices, formed));
                for (int c : formed) sliceCount += c;
            }
        }

        if (valid) {
            // Physical structure matches!
            isPhysicallyValid = true;

            // Invalidate port caches to ensure we pick up any changes
            controller.invalidatePortCache();

            // Update visual and internal tracking data even if requirements are not met
            onFormed(); // Load tint, component tiers, etc.

            // Perform additional requirements check (IO ports count, etc.)
            if (!checkRequirements()) {
                lastValidationError = LangText.key("gui.status.requirements_not_met");
                controller.setFormed(false);
            } else {
                controller.setFormed(true);
            }

            // Send tint packet to update client rendering
            sendTintPacket(oldPositions);

        } else {
            // Physical structure does NOT match.
            dropFormation(oldPositions);

            if (customStructureName != null) {
                // Perform detailed scan to find the first error
                lastValidationError = checkStructureDetails();
            }
        }

        return controller.isFormed();
    }

    /** Unforms the machine and clears what the failed or missing structure left behind. */
    private void dropFormation(Set<ChunkCoordinates> oldPositions) {
        isPhysicallyValid = false;
        if (controller.isFormed()) {
            controller.setFormed(false);
            structureTintColor = null;
            // Full reset if it was formed but now invalid
            if (!controller.getWorldObj().isRemote) {
                sendClearPacket(oldPositions);
                controller.getWorldObj()
                    .markBlockForUpdate(controller.xCoord, controller.yCoord, controller.zCoord);
            }
        } else if (!controller.getWorldObj().isRemote && !oldPositions.isEmpty()) {
            // Not formed and still invalid - ensure bits are cleared if it was partially matched before
            sendClearPacket(oldPositions);
        }
        clearInternalData();
    }

    private boolean checkPiece(IStructureDefinition<IMachineController> def, String piece, int ox, int oy, int oz) {
        // The scan runs inside this call and reports world coordinates only, so park the offset
        // where finalizeSymbolPosition can reach it before starting.
        structureOriginOffset[0] = ox;
        structureOriginOffset[1] = oy;
        structureOriginOffset[2] = oz;
        return def.check(
            controller,
            piece,
            controller.getWorldObj(),
            controller.getExtendedFacing(),
            controller.xCoord,
            controller.yCoord,
            controller.zCoord,
            ox,
            oy,
            oz,
            false);
    }

    private LangText checkStructureDetails() {

        IStructureEntry entry = StructureManager.getInstance()
            .getCustomStructure(customStructureName);
        if (entry == null || entry.getLayers() == null) return LangText.key("gui.status.invalid_definition");

        // Retrieve definition to get mapped elements
        // This is a bit redundant but we need the exact elements used in validation
        IStructureDefinition<IMachineController> def = getStructureDefinition();
        if (def == null) return LangText.key("gui.status.missing_definition");

        return LangText.key("gui.status.block_mismatch");
    }

    /**
     * Force a structure check immediately, bypassing the periodic check.
     */
    public void forceStructureCheck() {
        if (controller.getWorldObj() == null || controller.getWorldObj().isRemote) return;

        // Calculate offsets
        int[][] offsets = getOffSet();
        int ox = 0, oy = 0, oz = 0;
        if (offsets != null && offsets.length > 0) {
            ox = offsets[0][0];
            oy = offsets[0][1];
            oz = offsets[0][2];
        }

        structureCheck(getStructurePieceName(), ox, oy, oz);
    }

    /**
     * Check if the formed structure meets the requirements defined in
     * CustomStructure.
     *
     * @return true if requirements are met or no requirements exist
     */
    private boolean checkRequirements() {
        if (customStructureName == null || customStructureName.isEmpty()) return true;

        IStructureEntry entry = StructureManager.getInstance()
            .getCustomStructure(customStructureName);
        return controller.getPortManager()
            .checkRequirements(entry);
    }

    public void onFormed() {
        // Load structure tint color
        structureTintColor = getStructureTintColor();
        updateComponentTiers();
        applyFixedPortConfigs();
    }

    private void applyFixedPortConfigs() {
        IStructureEntry entry = getCustomProperties();
        if (entry == null) return;

        Map<Character, EnumIO> fixedPorts = entry.getFixedExternalPorts();
        if (fixedPorts.isEmpty()) return;

        for (Map.Entry<Character, EnumIO> fixedEntry : fixedPorts.entrySet()) {
            char symbol = fixedEntry.getKey();
            EnumIO fixedIo = fixedEntry.getValue();

            List<ChunkCoordinates> positions = getSymbolPositionsMap().get(symbol);
            if (positions != null) {
                for (ChunkCoordinates pos : positions) {
                    Map<IPortType.Type, EnumIO> typeMap = controller.getExternalPortConfigs()
                        .computeIfAbsent(pos, k -> new HashMap<>());
                    for (IPortType.Type type : IPortType.Type.values()) {
                        typeMap.put(type, fixedIo);
                    }
                }
            }
        }
    }

    private void updateComponentTiers() {
        if (customStructureName == null || customStructureName.isEmpty()) {
            componentTiers.clear();
            return;
        }

        IStructureEntry entry = StructureManager.getInstance()
            .getCustomStructure(customStructureName);
        if (entry == null) return;

        updateComponentTiersFromBlocks(entry);
        checkTierStructures(entry);
    }

    /**
     * Updates component tiers based on the provided structure entry.
     * Package-private for testing purposes.
     */
    void updateComponentTiersFromBlocks(IStructureEntry entry) {
        if (entry == null) return;

        Map<Character, ISymbolMapping> mappings = entry.getMappings();
        for (Map.Entry<Character, List<ChunkCoordinates>> symbolEntry : getSymbolPositionsMap().entrySet()) {
            char symbol = symbolEntry.getKey();
            ISymbolMapping mapping = mappings.get(symbol);

            if (mapping instanceof TieredBlockMapping tiered) {
                String componentName = tiered.getComponentName();
                int minTierForSymbol = Integer.MAX_VALUE;

                for (ChunkCoordinates pos : symbolEntry.getValue()) {
                    Block block = getWorldObj().getBlock(pos.posX, pos.posY, pos.posZ);
                    int meta = getWorldObj().getBlockMetadata(pos.posX, pos.posY, pos.posZ);
                    String blockId = Block.blockRegistry.getNameForObject(block) + ":" + meta;

                    int tier = tiered.getTier(blockId);
                    if (tier == 0) {
                        tier = tiered.getTier(Block.blockRegistry.getNameForObject(block) + ":*");
                    }

                    minTierForSymbol = Math.min(minTierForSymbol, tier);
                }

                if (minTierForSymbol != Integer.MAX_VALUE) {
                    componentTiers.put(
                        componentName,
                        Math.min(componentTiers.getOrDefault(componentName, Integer.MAX_VALUE), minTierForSymbol));
                }
            }
        }
    }

    private void checkTierStructures(IStructureEntry baseEntry) {
        List<TierStructureRef> tierRefs = baseEntry.getTierStructures();
        if (tierRefs == null || tierRefs.isEmpty()) return;

        // Group by component name to calculate sum (count) or max
        Map<String, List<TierStructureRef>> byComponent = tierRefs.stream()
            .collect(Collectors.groupingBy(TierStructureRef::getComponentName));

        for (Map.Entry<String, List<TierStructureRef>> e : byComponent.entrySet()) {
            String compName = e.getKey();
            int totalValue = 0;

            for (TierStructureRef ref : e.getValue()) {
                IStructureEntry subDef = StructureManager.getInstance()
                    .getStructureEntry(ref.getStructureName());
                if (subDef == null) {
                    Logger.warn("Tier structure not found: " + ref.getStructureName());
                    continue;
                }

                int currentRefSuccessCount = 0;
                for (TierStructureRef.OffsetPair offsetPair : ref.getOffsetPairs()) {
                    if (checkSubStructure(subDef, offsetPair)) {
                        currentRefSuccessCount++;
                    }
                }

                if (ref.isCountMode()) {
                    // Count mode: Accumulate all successes for this component
                    totalValue += currentRefSuccessCount;
                } else {
                    // Tier mode: Take the max tier among successes
                    if (currentRefSuccessCount > 0) {
                        totalValue = Math.max(totalValue, ref.getTier());
                    }
                }
            }

            if (totalValue > 0) {
                componentTiers.put(compName, totalValue);
            }
        }
    }

    /**
     * Checks if a sub-structure matches at the given relative position.
     */
    private boolean checkSubStructure(IStructureEntry subDef, TierStructureRef.OffsetPair offsetPair) {
        IStructureDefinition<IMachineController> def = CustomStructureRegistry.getDefinition(subDef.getName());
        if (def == null) return false;

        // The anchor cell stands on the target, which counts [right, up, back] from the
        // controller's front; the machine's facing turns both together.
        int[] base = SideAnchor.baseOffset(subDef, offsetPair);
        if (base == null) return false;

        // The side structure's elements record cells, symbols and ports like the main one's. A
        // formed side structure belongs to the machine; one that matched part way must not.
        ScanRecord before = ScanRecord
            .capture(structureBlockPositions, symbolPositions, posToSymbol, symbolCells, controller.getPortManager());
        boolean formed = def.check(
            controller,
            SideAnchor.sidePiece(subDef.getName()),
            controller.getWorldObj(),
            controller.getExtendedFacing(),
            controller.xCoord,
            controller.yCoord,
            controller.zCoord,
            base[0],
            base[1],
            base[2],
            false);
        if (!formed) {
            before.restore(
                structureBlockPositions,
                symbolPositions,
                posToSymbol,
                symbolCells,
                controller.getPortManager());
        }
        return formed;
    }

    public int getSliceCount() {
        return sliceCount;
    }

    /** Slice name to its formed count; empty when unformed or without repeats. */
    public Map<String, Integer> getSliceCounts() {
        return Collections.unmodifiableMap(sliceCounts);
    }

    public int getComponentTier(String componentName) {
        return componentTiers.getOrDefault(componentName, 0);
    }

    public Map<String, Integer> getComponentTiers() {
        return Collections.unmodifiableMap(componentTiers);
    }

    public void setComponentTiers(Map<String, Integer> tiers) {
        this.componentTiers.clear();
        if (tiers != null) {
            this.componentTiers.putAll(tiers);
        }
    }

    /**
     * Send tint color to clients. Called after structure check is complete
     * and all callbacks have finished.
     */
    public void sendTintPacket(Set<ChunkCoordinates> oldPositions) {
        if (controller.getWorldObj() == null) return;

        // Only server-side handles cache and packet sending
        // Client cache is managed by packets received from server
        if (controller.getWorldObj().isRemote) return;

        // 1. Calculate removed blocks
        Set<ChunkCoordinates> removedPositions = new HashSet<>(oldPositions);
        removedPositions.removeAll(structureBlockPositions);

        // 2. Clear removed blocks
        if (!removedPositions.isEmpty()) {
            sendClearPacket(removedPositions);
        }

        // 3. Update new blocks with tint

        // Cache tint color for all structure blocks
        if (structureTintColor != null) {
            for (ChunkCoordinates pos : structureBlockPositions) {
                StructureTintCache.put(controller.getWorldObj(), pos.posX, pos.posY, pos.posZ, structureTintColor);
            }
            // Add controller itself to cache
            StructureTintCache.put(
                controller.getWorldObj(),
                controller.xCoord,
                controller.yCoord,
                controller.zCoord,
                structureTintColor);
        }

        // Send packet to clients to set color
        if (structureTintColor != null && !structureBlockPositions.isEmpty()) {
            // Include controller position
            ArrayList<ChunkCoordinates> allPositions = new ArrayList<>(structureBlockPositions);
            allPositions.add(new ChunkCoordinates(controller.xCoord, controller.yCoord, controller.zCoord));

            PacketStructureTint colorPacket = new PacketStructureTint(
                controller.getWorldObj().provider.dimensionId,
                structureTintColor,
                allPositions);
            PacketHandler.sendToAllAround(colorPacket, controller);
        }

        // Trigger block updates
        updateStructureBlocksRendering();
    }

    // Overload for backward compatibility / external calls if any
    public void sendTintPacket() {
        sendTintPacket(new HashSet<>());
    }

    // ========== CustomStructure ==========

    public void setCustomStructureName(String name) {
        this.customStructureName = name;
    }

    public String getCustomStructureName() {
        return customStructureName;
    }

    public IStructureEntry getCustomProperties() {
        if (customStructureName == null || customStructureName.isEmpty()) return null;
        return StructureManager.getInstance()
            .getStructureEntry(customStructureName);
    }

    // ========== Structure Tinting ==========

    public Integer getCachedStructureTintColor() {
        return structureTintColor;
    }

    public Integer getStructureTintColor() {
        if (!controller.isFormed() || customStructureName == null) {
            return null;
        }

        IStructureEntry props = getCustomProperties();

        if (props != null && props.getTintColor() != null) {
            try {
                String hex = props.getTintColor()
                    .replace("#", "");
                return (int) Long.parseLong(hex, 16) | 0xFF000000;
            } catch (Exception e) {
                Logger.error(e.getMessage());
                return null;
            }
        }
        return null;
    }

    public void updateStructureBlocksRendering() {
        if (controller.getWorldObj() == null || controller.getWorldObj().isRemote) return;

        // Update all structure blocks
        for (ChunkCoordinates pos : structureBlockPositions) {
            controller.getWorldObj()
                .markBlockForUpdate(pos.posX, pos.posY, pos.posZ);
        }

        // Update controller itself
        controller.getWorldObj()
            .markBlockForUpdate(controller.xCoord, controller.yCoord, controller.zCoord);
    }

    public static void resetMissingLog() {
        MISSING.reset();
    }

    public LangText getLastValidationError() {
        return lastValidationError;
    }

    public void setLastValidationError(LangText error) {
        this.lastValidationError = error;
    }

    public boolean isPhysicallyValid() {
        return isPhysicallyValid;
    }

    public void setPhysicallyValid(boolean valid) {
        this.isPhysicallyValid = valid;
    }

    public void writeToNBT(NBTTagCompound nbt) {
        if (customStructureName != null) {
            nbt.setString("customStructureName", customStructureName);
        }
        if (structureTintColor != null) {
            nbt.setInteger("structureTintColor", structureTintColor);
        }
        if (!componentTiers.isEmpty()) {
            NBTTagCompound tiersTag = new NBTTagCompound();
            for (Map.Entry<String, Integer> entry : componentTiers.entrySet()) {
                tiersTag.setInteger(entry.getKey(), entry.getValue());
            }
            nbt.setTag("componentTiers", tiersTag);
        }
        if (sliceCount > 0) {
            nbt.setInteger("sliceCount", sliceCount);
        }
        if (!sliceCounts.isEmpty()) {
            NBTTagCompound countsTag = new NBTTagCompound();
            sliceCounts.forEach(countsTag::setInteger);
            nbt.setTag("sliceCounts", countsTag);
        }

        NBTTagList list = new NBTTagList();
        for (ChunkCoordinates pos : structureBlockPositions) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("x", pos.posX);
            tag.setInteger("y", pos.posY);
            tag.setInteger("z", pos.posZ);
            list.appendTag(tag);
        }
        nbt.setTag("structureBlocks", list);

        // Symbol positions are deliberately not written. They are rebuilt by every structure
        // check, and restoring them would mean trusting coordinates recorded before the chunk
        // unloaded -- blocks can have been broken since, and only the check looks at the world.
    }

    public boolean readFromNBT(NBTTagCompound nbt) {
        if (nbt.hasKey("customStructureName")) {
            customStructureName = nbt.getString("customStructureName");
        }
        if (nbt.hasKey("structureTintColor")) {
            structureTintColor = nbt.getInteger("structureTintColor");
        }
        if (nbt.hasKey("componentTiers")) {
            componentTiers.clear();
            NBTTagCompound tiersTag = nbt.getCompoundTag("componentTiers");
            for (Object keyObj : tiersTag.func_150296_c()) {
                String key = (String) keyObj;
                componentTiers.put(key, tiersTag.getInteger(key));
            }
        }

        sliceCount = nbt.getInteger("sliceCount");
        sliceCounts.clear();
        NBTTagCompound countsTag = nbt.getCompoundTag("sliceCounts");
        for (Object key : countsTag.func_150296_c()) {
            sliceCounts.put((String) key, countsTag.getInteger((String) key));
        }

        structureBlockPositions.clear();

        boolean loadedBlocks = false;
        if (nbt.hasKey("structureBlocks")) {
            NBTTagList list = nbt.getTagList("structureBlocks", 10);
            for (int i = 0; i < list.tagCount(); i++) {
                NBTTagCompound tag = list.getCompoundTagAt(i);
                structureBlockPositions
                    .add(new ChunkCoordinates(tag.getInteger("x"), tag.getInteger("y"), tag.getInteger("z")));
            }
            loadedBlocks = !structureBlockPositions.isEmpty();
        }

        // Left empty for the structure check to fill. The old restore here only reached
        // posToSymbol, whose one consumer -- the port index lookup in BlockResolver -- runs inside
        // the element check, and trackSymbolPosition fires immediately before that same element.
        // Every check re-resolves it, so nothing was gained by carrying stale coordinates across a
        // reload.
        clearSymbolPositions();

        // Restore color cache from loaded structure name
        if (loadedBlocks && customStructureName != null) {
            structureTintColor = getStructureTintColor();
        }

        return loadedBlocks;
    }

    // ========== Internal Hooks for Testing ==========

    public Map<Character, List<ChunkCoordinates>> getSymbolPositionsMap() {
        return symbolPositions;
    }

    public World getWorldObj() {
        return controller.getWorldObj();
    }

}
