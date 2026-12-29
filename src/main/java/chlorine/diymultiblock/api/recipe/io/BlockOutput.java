package chlorine.diymultiblock.api.recipe.io;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.modular.IPortType;
import chlorine.diymultiblock.api.recipe.context.IRecipeContext;
import chlorine.diymultiblock.api.recipe.core.RecipeTickResult;
import chlorine.diymultiblock.api.recipe.expression.ArithmeticExpression;
import chlorine.diymultiblock.api.recipe.expression.ConstantExpression;
import chlorine.diymultiblock.api.recipe.expression.ExpressionParser;
import chlorine.diymultiblock.api.recipe.expression.ExpressionsParser;
import chlorine.diymultiblock.api.recipe.expression.IExpression;
import chlorine.diymultiblock.api.recipe.expression.INBTWriteExpression;
import chlorine.diymultiblock.api.recipe.expression.NBTListOperation;
import chlorine.diymultiblock.api.recipe.parser.JsonKeyRenames;
import chlorine.diymultiblock.api.recipe.visitor.IRecipeVisitor;
import chlorine.diymultiblock.api.structure.core.StructureSymbols;
import chlorine.diymultiblock.util.Logger;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Recipe output that changes blocks at structure positions.
 * Can optionally set TileEntity NBT data.
 */
public class BlockOutput extends AbstractRecipeOutput implements IModularRecipeOutput {

    private char symbol;
    private String block; // The block to set (New / Result)
    private String replace; // The block to find (Old / Filter)
    private int amount;
    private IExpression amountExpr;
    private boolean optional;
    private final Map<String, IExpression> dynamicNbt; // Legacy NBT system
    private List<IExpression> nbtExpressions; // New NBT system
    private List<NBTListOperation> nbtListOps = Collections.emptyList();
    private NBTMatchMode nbtMatchMode = NBTMatchMode.IGNORE;
    /** The NBT of the output's cells when the run started, for {@code +=} on a cell the inputs emptied. */
    private final Map<ChunkCoordinates, NBTTagCompound> startedCells = new HashMap<>();
    private int index = -1;

    @Override
    public int getIndex() {
        return index;
    }

    public void setIndex(int index) {
        this.index = index;
    }

    public BlockOutput(char symbol, String block, String replace, int amount, boolean optional,
        Map<String, IExpression> dynamicNbt) {
        this.symbol = symbol;
        this.block = block;
        this.replace = replace;
        this.amount = amount;
        this.amountExpr = new ConstantExpression(amount);
        this.optional = optional;
        this.dynamicNbt = dynamicNbt != null ? dynamicNbt : new HashMap<>();
    }

    /**
     * NBT reconstruction constructor
     */
    public BlockOutput() {
        this('\0', null, null, 0, false, null);
    }

    public BlockOutput(char symbol, String block, String replace, int amount) {
        this(symbol, block, replace, amount, false, null);
    }

    @Override
    public IPortType.Type getPortType() {
        return IPortType.Type.BLOCK;
    }

    @Override
    public boolean checkCapacity(List<IModularPort> ports, int multiplier, ConditionContext context) {
        if (optional) return true;

        IRecipeContext recipeContext = (context != null) ? context.getRecipeContext() : IRecipeContext.findIn(ports);
        if (recipeContext == null) return false;

        if (recipeContext.getSymbolPositions(symbol) == null) return false;

        return targets(recipeContext, multiplier, context).size()
            >= Amounts.toInt(Amounts.times(getRequiredAmount(context), multiplier));
    }

    @Override
    public void apply(List<IModularPort> ports, int multiplier, ConditionContext context) {
        // Find IRecipeContext from ports
        IRecipeContext recipeContext = (context != null) ? context.getRecipeContext() : IRecipeContext.findIn(ports);
        if (recipeContext == null) {
            return;
        }

        apply(recipeContext, multiplier, context);
    }

    @Override
    public void apply(List<IModularPort> ports, int multiplier) {
        apply(ports, multiplier, null);
    }

    /**
     * Apply block changes to the structure.
     *
     * @param context    Recipe context with structure information
     * @param multiplier The batch size multiplier
     */
    public void apply(IRecipeContext context, int multiplier, ConditionContext condContext) {
        World world = context.getWorld();
        if (context.getSymbolPositions(symbol) == null) return;

        ConditionContext nbtContext = condContext != null ? condContext : context.getConditionContext();
        boolean perCell = readsCellNbt();
        NBTTagCompound shared = perCell ? null : resolveNbt(null, nbtContext);
        List<ChunkCoordinates> changedPositions = new ArrayList<>();
        for (ChunkCoordinates pos : targets(context, multiplier, condContext)) {
            NBTTagCompound nbt = perCell ? resolveNbt(cellNbt(world, pos), nbtContext) : shared;
            if (setBlockAt(world, pos, getBlock(), nbt)) {
                changedPositions.add(new ChunkCoordinates(pos.posX, pos.posY, pos.posZ));
            }
        }

        // Defer neighbor notifications until all blocks are placed to prevent recursion
        // loops
        for (ChunkCoordinates pos : changedPositions) {
            Block b = world.getBlock(pos.posX, pos.posY, pos.posZ);
            world.func_147453_f(pos.posX, pos.posY, pos.posZ, b);
        }
    }

    /**
     * The cells this output writes: up to its amount times {@code multiplier}, taking cells
     * that hold {@code replace}, or with no replace, empty cells to place into (or, with no
     * block either, filled cells to clear). Placing and harvesting both read this.
     */
    public List<ChunkCoordinates> targets(IRecipeContext context, int multiplier, ConditionContext condContext) {
        return CellSelection.firstMatching(
            context.getSymbolPositions(symbol),
            pos -> acceptsAt(context, pos),
            Amounts.toInt(Amounts.times(getRequiredAmount(condContext), multiplier)));
    }

    /**
     * Whether this output may write the cell: it holds {@code replace}, or with no replace it
     * is empty (or, with no block either, filled).
     */
    public boolean acceptsAt(IRecipeContext context, ChunkCoordinates pos) {
        World world = context.getWorld();
        if (index != -1) {
            TileEntity te = world.getTileEntity(pos.posX, pos.posY, pos.posZ);
            if (te instanceof IModularPort mp && mp.getAssignedIndex() != index) return false;
        }
        Block currentBlock = world.getBlock(pos.posX, pos.posY, pos.posZ);
        String replace = getReplace();
        if (replace != null) {
            return matchesBlockId(
                getBlockId(currentBlock, world.getBlockMetadata(pos.posX, pos.posY, pos.posZ)),
                replace);
        }
        boolean empty = currentBlock.isReplaceable(world, pos.posX, pos.posY, pos.posZ)
            || currentBlock.isAir(world, pos.posX, pos.posY, pos.posZ);
        return getBlock() != null ? empty : !currentBlock.isAir(world, pos.posX, pos.posY, pos.posZ);
    }

    /**
     * Apply this output to a specific position (used by decorators).
     */
    public void applyAt(IRecipeContext context, ChunkCoordinates pos, ConditionContext condContext) {
        World world = context.getWorld();
        NBTTagCompound before = readsCellNbt() ? cellNbt(world, pos) : null;
        ConditionContext nbtContext = condContext != null ? condContext : context.getConditionContext();
        setBlockAt(world, pos, block, resolveNbt(before, nbtContext));
    }

    /** Whether any line adds to a value ({@code +=} and the like) instead of setting it. */
    boolean readsCellNbt() {
        if (nbtExpressions == null) return false;
        for (IExpression expr : nbtExpressions) {
            if (expr instanceof INBTWriteExpression write && !"=".equals(write.getOperation())) return true;
        }
        return false;
    }

    /**
     * The NBT in the cells this output will add to, or an empty map when it adds to none. Read
     * before the inputs are consumed, and handed to the cached copy with {@link #rememberCells}.
     */
    public Map<ChunkCoordinates, NBTTagCompound> readCells(IRecipeContext context) {
        Map<ChunkCoordinates, NBTTagCompound> cells = new HashMap<>();
        List<ChunkCoordinates> positions = readsCellNbt() ? context.getSymbolPositions(symbol) : null;
        if (positions == null) return cells;
        for (ChunkCoordinates pos : positions) {
            NBTTagCompound nbt = standingNbt(context.getWorld(), pos);
            if (nbt != null) cells.put(new ChunkCoordinates(pos), nbt);
        }
        return cells;
    }

    /** Keep what {@link #readCells} found. It is saved with this output. */
    public void rememberCells(Map<ChunkCoordinates, NBTTagCompound> cells) {
        if (readsCellNbt()) startedCells.putAll(cells);
    }

    NBTTagCompound startedWith(ChunkCoordinates pos) {
        return startedCells.get(pos);
    }

    /** The NBT of the block in the cell, or of the one an input took from it at the start. */
    private NBTTagCompound cellNbt(World world, ChunkCoordinates pos) {
        NBTTagCompound standing = standingNbt(world, pos);
        return standing != null ? standing : startedWith(pos);
    }

    private static NBTTagCompound standingNbt(World world, ChunkCoordinates pos) {
        TileEntity te = world.getTileEntity(pos.posX, pos.posY, pos.posZ);
        if (te == null) return null;
        NBTTagCompound nbt = new NBTTagCompound();
        te.writeToNBT(nbt);
        return nbt;
    }

    @Override
    public boolean isPerTick() {
        return interval > 0;
    }

    @Override
    public int getInterval() {
        return interval;
    }

    public void setInterval(int interval) {
        this.interval = interval;
    }

    @Override
    public IRecipeOutput copy() {
        return copy(1);
    }

    @Override
    public IRecipeOutput copy(int multiplier) {
        BlockOutput result = new BlockOutput(
            symbol,
            block,
            replace,
            Amounts.toInt((long) amount * multiplier),
            optional,
            dynamicNbt);
        result.nbtExpressions = this.nbtExpressions;
        result.nbtListOps = this.nbtListOps;
        result.nbtMatchMode = this.nbtMatchMode;
        // These were being dropped: a copy lost its amount expression, its per-tick
        // interval and its port index, so a batched or per-tick block output silently
        // reverted to a plain one-shot at the base amount.
        result.amountExpr = ArithmeticExpression.scaled(this.amountExpr, multiplier);
        result.interval = this.interval;
        result.index = this.index;
        result.startedCells.putAll(this.startedCells);
        return result;
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        nbt.setString("id", "block");
        nbt.setString("symbol", String.valueOf(symbol));
        if (block != null) nbt.setString("block", block);
        if (replace != null) nbt.setString("replace", replace);
        if (amountExpr instanceof ConstantExpression) {
            nbt.setInteger("amount", amount);
        } else {
            nbt.setString("amountExpr", amountExpr.toString());
        }
        nbt.setBoolean("optional", optional);
        nbt.setInteger("interval", interval);
        nbt.setInteger("index", index);

        // Save NBTMatchMode
        nbt.setString("nbtMatchMode", nbtMatchMode.name());

        // Save NBT expressions
        if (nbtExpressions != null && !nbtExpressions.isEmpty()) {
            NBTTagList exprList = new NBTTagList();
            for (IExpression expr : nbtExpressions) {
                exprList.appendTag(new NBTTagString(expr.toString()));
            }
            nbt.setTag("nbtExpressions", exprList);
        }

        // Save NBT list operations
        NBTListOperation.writeListToNBT(nbtListOps, nbt);

        if (!startedCells.isEmpty()) {
            NBTTagList cells = new NBTTagList();
            for (Map.Entry<ChunkCoordinates, NBTTagCompound> entry : startedCells.entrySet()) {
                NBTTagCompound cell = new NBTTagCompound();
                cell.setInteger("x", entry.getKey().posX);
                cell.setInteger("y", entry.getKey().posY);
                cell.setInteger("z", entry.getKey().posZ);
                cell.setTag("nbt", entry.getValue());
                cells.appendTag(cell);
            }
            nbt.setTag("startedCells", cells);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        this.interval = nbt.getInteger("interval");
        this.index = nbt.hasKey("index") ? nbt.getInteger("index") : -1;
        String s = nbt.getString("symbol");
        this.symbol = (s != null && !s.isEmpty()) ? s.charAt(0) : 0;
        this.block = nbt.hasKey("block") ? nbt.getString("block") : null;
        this.replace = nbt.hasKey("replace") ? nbt.getString("replace") : null;
        this.amount = nbt.getInteger("amount");
        this.optional = nbt.getBoolean("optional");

        // Restore NBTMatchMode
        if (nbt.hasKey("nbtMatchMode")) {
            try {
                this.nbtMatchMode = NBTMatchMode.valueOf(nbt.getString("nbtMatchMode"));
            } catch (IllegalArgumentException e) {
                this.nbtMatchMode = NBTMatchMode.IGNORE;
                Logger.warn("Invalid NBTMatchMode in NBT, defaulting to IGNORE");
            }
        }

        // Restore NBT expressions
        if (nbt.hasKey("nbtExpressions")) {
            NBTTagList exprList = nbt.getTagList("nbtExpressions", 8);
            this.nbtExpressions = new ArrayList<>();
            for (int i = 0; i < exprList.tagCount(); i++) {
                String exprStr = exprList.getStringTagAt(i);
                try {
                    this.nbtExpressions.add(ExpressionParser.parseExpression(exprStr));
                } catch (Exception e) {
                    Logger.error("Failed to restore NBT expression: " + exprStr);
                }
            }
        }

        // Restore NBT list operations (older saves hold a single nbtListOp tag)
        this.nbtListOps = NBTListOperation.readListFromNBT(nbt);

        startedCells.clear();
        NBTTagList cells = nbt.getTagList("startedCells", 10);
        for (int i = 0; i < cells.tagCount(); i++) {
            NBTTagCompound cell = cells.getCompoundTagAt(i);
            startedCells.put(
                new ChunkCoordinates(cell.getInteger("x"), cell.getInteger("y"), cell.getInteger("z")),
                cell.getCompoundTag("nbt"));
        }

        // Restore amount expression
        this.amount = nbt.getInteger("amount");
        if (nbt.hasKey("amountExpr")) {
            this.amountExpr = ExpressionParser.parseExpression(nbt.getString("amountExpr"));
        } else {
            this.amountExpr = new ConstantExpression(amount);
        }
    }

    @Override
    public long getRequiredAmount(ConditionContext context) {
        return amountExpr != null ? (long) amountExpr.evaluateDouble(context) : amount;
    }

    @Override
    public long getRequiredAmount() {
        return amount;
    }

    @Override
    public void resolveAmount(ConditionContext context, int draws) {
        // This one always holds an expression - the constructor wraps the plain amount in a
        // ConstantExpression - so it is rebuilt rather than dropped, which is also what
        // writeToNBT keys on.
        long total = 0;
        for (int i = 0; i < draws; i++) {
            total = Amounts.plus(total, getRequiredAmount(context.forDraw(i)));
        }
        this.amount = Amounts.toInt(total);
        this.amountExpr = new ConstantExpression(amount);
    }

    @Override
    public void read(JsonObject json) {
        readPerTick(json, 0);
        if (json.has("index")) {
            this.index = json.get("index")
                .getAsInt();
        }

        // Read NBTMatchMode
        if (json.has("nbtMatch")) {
            String modeStr = json.get("nbtMatch")
                .getAsString();
            this.nbtMatchMode = NBTMatchMode.fromString(modeStr);
        }

        if (json.has("amount")) {
            if (json.get("amount")
                .isJsonNull()) {
                throw new IllegalArgumentException(
                    "A block output's \"amount\" is null. Give a number or drop the key.");
            }
            this.amountExpr = ExpressionsParser.parse(json.get("amount"));
            if (amountExpr instanceof ConstantExpression) {
                this.amount = (int) amountExpr.evaluateDouble(null);
            }
        } else {
            this.amount = 1;
            this.amountExpr = new ConstantExpression(1);
        }
    }

    @Override
    public void write(JsonObject json) {
        json.addProperty("type", "block");
        json.addProperty("symbol", String.valueOf(symbol));
        if (block != null) json.addProperty("block", block);
        if (replace != null) json.addProperty("replace", replace);
        if (amountExpr instanceof ConstantExpression) {
            json.addProperty("amount", amount);
        } else {
            json.addProperty("amount", amountExpr.toString());
        }
        if (optional) json.addProperty("optional", true);
        if (index != -1) json.addProperty("index", index);

        // Write NBTMatchMode (only if not default IGNORE)
        if (nbtMatchMode != NBTMatchMode.IGNORE) {
            json.addProperty("nbtMatch", nbtMatchMode.toJsonString());
        }

        // Write new NBT system (preferred)
        if (nbtExpressions != null && !nbtExpressions.isEmpty()) {
            JsonArray nbtArray = new JsonArray();
            for (IExpression expr : nbtExpressions) {
                nbtArray.add(new com.google.gson.JsonPrimitive(expr.toString()));
            }
            json.add("nbt", nbtArray);
        } else if (!dynamicNbt.isEmpty()) {
            // Write legacy NBT system
            JsonObject nbtJson = new JsonObject();
            // Note: Expression serialization not implemented here for brevity
            json.add("nbt", nbtJson);
        }

        // Write NBT list operation
        if (!nbtListOps.isEmpty()) {
            json.addProperty("_has_nbtlist", true);
        }
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        write(json);
        return json;
    }

    /**
     * Create BlockOutput from JSON.
     */
    public static BlockOutput fromJson(JsonObject json) {
        // Decorators call this directly, so it does not pass through OutputParserRegistry.
        JsonKeyRenames.upgrade(json, JsonKeyRenames.Scope.IO);
        if (!json.has("symbol") || json.get("symbol")
            .isJsonNull()
            || json.get("symbol")
                .getAsString()
                .isEmpty()) {
            throw new IllegalArgumentException(
                "A block output needs a \"symbol\": the structure symbol of the cells it writes to.");
        }
        char symbol = StructureSymbols.requireAddressable(
            json.get("symbol")
                .getAsString()
                .charAt(0),
            "a block output");
        String block = json.has("block") ? json.get("block")
            .getAsString() : null;
        requireNumericMeta(block);
        String replace = json.has("replace") ? json.get("replace")
            .getAsString() : null;
        boolean optional = json.has("optional") && json.get("optional")
            .getAsBoolean();

        Map<String, IExpression> dynamicNbt = new HashMap<>();
        List<IExpression> nbtExpressions = null;
        List<NBTListOperation> nbtListOps = Collections.emptyList();

        // Check NBT format: array (new) vs object (legacy)
        if (json.has("nbt")) {
            JsonElement nbtElement = json.get("nbt");

            if (nbtElement.isJsonArray()) {
                // New system: Expression array
                nbtExpressions = new ArrayList<>();
                JsonArray nbtArray = nbtElement.getAsJsonArray();
                for (JsonElement element : nbtArray) {
                    if (element.isJsonPrimitive() && element.getAsJsonPrimitive()
                        .isString()) {
                        String exprStr = element.getAsString();
                        try {
                            IExpression expr = ExpressionParser.parseExpression(exprStr);
                            nbtExpressions.add(expr);
                        } catch (Exception e) {
                            Logger.error("Failed to parse NBT expression: " + exprStr + " - " + e.getMessage());
                        }
                    }
                }
            } else if (nbtElement.isJsonPrimitive() && nbtElement.getAsJsonPrimitive()
                .isString()) {
                    // New system: Single expression string
                    nbtExpressions = new ArrayList<>();
                    String exprStr = nbtElement.getAsString();
                    try {
                        IExpression expr = ExpressionParser.parseExpression(exprStr);
                        nbtExpressions.add(expr);
                    } catch (Exception e) {
                        Logger.error("Failed to parse NBT expression: " + exprStr + " - " + e.getMessage());
                    }
                } else if (nbtElement.isJsonObject()) {
                    // Legacy system: Map<String, IExpression>
                    JsonObject nbtObj = nbtElement.getAsJsonObject();
                    for (Map.Entry<String, JsonElement> entry : nbtObj.entrySet()) {
                        dynamicNbt.put(entry.getKey(), ExpressionsParser.parse(entry.getValue()));
                    }
                }
        }

        // Read NBT list operation
        if (json.has("nbtList")) {
            try {
                nbtListOps = NBTListOperation.listFromJson(json);
            } catch (Exception e) {
                Logger.error("Failed to parse NBT list operation: " + e.getMessage());
            }
        }

        BlockOutput output = new BlockOutput(symbol, block, replace, 1, optional, dynamicNbt);
        // read() takes the amount (an expression too), index, perTick and nbtMatch, as the other kinds do.
        output.read(json);
        output.nbtExpressions = nbtExpressions;
        output.nbtListOps = nbtListOps;
        return output;
    }

    /**
     * Placing parses the meta as a number when the recipe finishes, so a wildcard ("modid:name:*") has to be
     * refused here instead. The wildcard is only meaningful for replace, BlockInput and StructureOutput.
     * A negative meta names no block either.
     */
    private static void requireNumericMeta(String block) {
        if (block == null) return;
        String[] parts = block.split(":");
        if (parts.length < 3) return;
        try {
            if (Integer.parseInt(parts[2]) >= 0) return;
        } catch (NumberFormatException e) {
            // Not a number: refused below.
        }
        throw new IllegalArgumentException(
            "A block output's \"block\" needs a number of 0 or more for the meta, but got \"" + block
                + "\". A wildcard such as \"*\" only works in \"replace\", block inputs and structure outputs.");
    }

    /**
     * Evaluate dynamic NBT once per apply.
     * Supports both legacy dynamicNbt and new nbtExpressions/nbtListOps systems.
     *
     * @param before what the cell held, which {@code +=} and the like add to; null for nothing
     */
    NBTTagCompound resolveNbt(NBTTagCompound before, ConditionContext condContext) {
        boolean hasLegacy = !dynamicNbt.isEmpty();
        boolean hasNew = (nbtExpressions != null && !nbtExpressions.isEmpty()) || !nbtListOps.isEmpty();

        if (!hasLegacy && !hasNew) return null;

        NBTTagCompound nbtResult = new NBTTagCompound();

        // Legacy system: Map<String, IExpression>
        if (hasLegacy) {
            for (Map.Entry<String, IExpression> entry : dynamicNbt.entrySet()) {
                double val = entry.getValue()
                    .evaluateDouble(condContext);
                nbtResult.setDouble(entry.getKey(), val);
            }
        }

        // New system: nbtExpressions
        if (nbtExpressions != null) {
            for (IExpression expr : nbtExpressions) {
                if (expr instanceof INBTWriteExpression write) {
                    if (before != null && !"=".equals(write.getOperation())) {
                        carryOver(before, nbtResult, write.getNBTKey());
                    }
                    write.applyToNBT(nbtResult, condContext);
                }
            }
        }

        // New system: nbtListOps
        if (!nbtListOps.isEmpty()) {
            NBTListOperation.applyAll(nbtListOps, nbtResult);
        }

        return nbtResult.hasNoTags() ? null : nbtResult;
    }

    /** Copy one dotted key across, unless {@code to} already holds it from an earlier line. */
    private static void carryOver(NBTTagCompound from, NBTTagCompound to, String key) {
        String[] path = key.split("\\.");
        for (int i = 0; i < path.length - 1; i++) {
            if (!from.hasKey(path[i], 10)) return;
            from = from.getCompoundTag(path[i]);
            if (!to.hasKey(path[i], 10)) to.setTag(path[i], new NBTTagCompound());
            to = to.getCompoundTag(path[i]);
        }
        String leaf = path[path.length - 1];
        if (from.hasKey(leaf) && !to.hasKey(leaf)) {
            to.setTag(
                leaf,
                from.getTag(leaf)
                    .copy());
        }
    }

    @Override
    public void accept(IRecipeVisitor visitor) {
        visitor.visit(this);
    }

    @Override
    public RecipeTickResult getFailureResult(boolean perTick) {
        return RecipeTickResult.BLOCK_OUTPUT_FULL;
    }

    /**
     * Sets a block at the given position.
     * 
     * @return true if block was changed (or at least attempted)
     */
    private boolean setBlockAt(World world, ChunkCoordinates pos, String blockId, NBTTagCompound nbt) {
        if (blockId == null) {
            world.setBlockToAir(pos.posX, pos.posY, pos.posZ);
            return true;
        }

        String[] parts = blockId.split(":");
        if (parts.length < 2) return false;

        Block blockObj = GameRegistry.findBlock(parts[0], parts[1]);
        if (blockObj == null) return false;

        int meta = parts.length >= 3 ? Integer.parseInt(parts[2]) : 0;

        // Optimization: If no NBT and not a TileEntity, use simple flag 3
        if (nbt == null && !blockObj.hasTileEntity(meta)) {
            world.setBlock(pos.posX, pos.posY, pos.posZ, blockObj, meta, 3);
            return true;
        }

        // Use flag 2 (Send to clients, no neighbor notify) to prevent recursive
        // StackOverflow
        // especially important for blocks like Beacons that trigger updates in
        // invalidate()
        world.setBlock(pos.posX, pos.posY, pos.posZ, blockObj, meta, 2);

        if (nbt != null) {
            // BE CAREFUL: accessing TE immediately can trigger recursion in some mods (like
            // Et Futurum/Angelica)
            TileEntity te = world.getTileEntity(pos.posX, pos.posY, pos.posZ);
            if (te != null && world.getBlock(pos.posX, pos.posY, pos.posZ) == blockObj) {
                NBTTagCompound baseNbt = new NBTTagCompound();
                te.writeToNBT(baseNbt);

                // Merge dynamic NBT into base
                for (Object keyObj : nbt.func_150296_c()) {
                    String key = (String) keyObj;
                    baseNbt.setTag(key, nbt.getTag(key));
                }

                // Set coordinates to ensure TE stays at correct position
                baseNbt.setInteger("x", pos.posX);
                baseNbt.setInteger("y", pos.posY);
                baseNbt.setInteger("z", pos.posZ);

                te.readFromNBT(baseNbt);
            }
        }

        // Always send update to client if we used flag 2
        world.markBlockForUpdate(pos.posX, pos.posY, pos.posZ);
        return true;
    }

    /**
     * Get all positions for this output's symbol.
     * Used by decorators for random selection.
     */
    public List<ChunkCoordinates> getPositions(IRecipeContext context) {
        return new ArrayList<>(context.getSymbolPositions(symbol));
    }

    // Getters
    public char getSymbol() {
        return symbol;
    }

    public String getReplace() {
        return replace;
    }

    public String getBlock() {
        return block;
    }

    public int getAmount() {
        return amount;
    }

    private String getBlockId(Block block, int meta) {
        return BlockIdMatcher.idOf(block, meta);
    }

    private boolean matchesBlockId(String blockId, String pattern) {
        return BlockIdMatcher.matches(blockId, pattern);
    }

    public boolean isOptional() {
        return optional;
    }
}
