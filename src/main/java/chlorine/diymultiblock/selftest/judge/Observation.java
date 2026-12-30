package chlorine.diymultiblock.selftest.judge;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import chlorine.diymultiblock.selftest.grid.BlockGrid;

/** Mutable bag of everything observed while a scenario ran; the Minecraft glue fills it, the judge reads it. */
public final class Observation {

    public List<MachineSample> samples = new ArrayList<>();
    public Map<String, BlockGrid> snapshots = new LinkedHashMap<>();
    public Map<String, Integer> outputItems = new HashMap<>();
    public Map<String, Integer> inputItems = new HashMap<>();
    public Map<String, Integer> droppedItems = new HashMap<>();
    /** What the survival builder holds once the build is done, by item id. */
    public Map<String, Integer> carriedItems = new HashMap<>();
    /** What a survival build said to its builder, one list per click; empty when nothing was built in survival. */
    public List<List<String>> builderChat = new ArrayList<>();
    /** The status id the controller ended on, as gui.status.<id> names it; null without a machine. */
    public String errorReason;
    /** Label to key to value. */
    public Map<String, Map<String, String>> nbt = new HashMap<>();
    public boolean chunkReloaded;
    public String validationError;
    public Map<String, Integer> componentTiers = new HashMap<>();
    public List<String> logLines = new ArrayList<>();
    /** What the scenario's commands answered in chat, in order. */
    public List<String> chatLines = new ArrayList<>();
    /** Relative path to file content. */
    public Map<String, String> files = new HashMap<>();
    public String conditionFailure;
    /** The condition text as the GUI sync sends it: JSON keys and arguments. */
    public String conditionWire;
}
