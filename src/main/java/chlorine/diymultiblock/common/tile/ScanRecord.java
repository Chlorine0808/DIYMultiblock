package chlorine.diymultiblock.common.tile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.util.ChunkCoordinates;

import chlorine.diymultiblock.api.modular.IModularPort;

/** A copy of what a structure scan records, so a side structure that fails can be taken back. */
final class ScanRecord {

    private final Set<ChunkCoordinates> blocks;
    private final Map<Character, List<ChunkCoordinates>> symbols = new HashMap<>();
    private final Map<ChunkCoordinates, Character> posToSymbol;
    private final Map<ChunkCoordinates, int[]> cells;
    private final List<IModularPort> inputPorts;
    private final List<IModularPort> outputPorts;

    private ScanRecord(Set<ChunkCoordinates> blocks, Map<Character, List<ChunkCoordinates>> symbols,
        Map<ChunkCoordinates, Character> posToSymbol, Map<ChunkCoordinates, int[]> cells, PortManager ports) {
        this.blocks = new HashSet<>(blocks);
        symbols.forEach((symbol, positions) -> this.symbols.put(symbol, new ArrayList<>(positions)));
        this.posToSymbol = new HashMap<>(posToSymbol);
        this.cells = new HashMap<>(cells);
        this.inputPorts = new ArrayList<>(ports.getInputPorts());
        this.outputPorts = new ArrayList<>(ports.getOutputPorts());
    }

    static ScanRecord capture(Set<ChunkCoordinates> blocks, Map<Character, List<ChunkCoordinates>> symbols,
        Map<ChunkCoordinates, Character> posToSymbol, Map<ChunkCoordinates, int[]> cells, PortManager ports) {
        return new ScanRecord(blocks, symbols, posToSymbol, cells, ports);
    }

    void restore(Set<ChunkCoordinates> blocks, Map<Character, List<ChunkCoordinates>> symbols,
        Map<ChunkCoordinates, Character> posToSymbol, Map<ChunkCoordinates, int[]> cells, PortManager ports) {
        blocks.clear();
        blocks.addAll(this.blocks);
        symbols.clear();
        this.symbols.forEach((symbol, positions) -> symbols.put(symbol, new ArrayList<>(positions)));
        posToSymbol.clear();
        posToSymbol.putAll(this.posToSymbol);
        cells.clear();
        cells.putAll(this.cells);
        ports.clear();
        for (IModularPort port : inputPorts) ports.addPort(port, true);
        for (IModularPort port : outputPorts) ports.addPort(port, false);
    }
}
