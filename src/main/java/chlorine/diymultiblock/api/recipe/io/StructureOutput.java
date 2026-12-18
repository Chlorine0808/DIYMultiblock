package chlorine.diymultiblock.api.recipe.io;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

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
import chlorine.diymultiblock.api.recipe.visitor.IRecipeVisitor;
import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.core.StructureSymbols;
import chlorine.diymultiblock.structure.pattern.CellMapping;
import chlorine.diymultiblock.structure.pattern.PlacementDraw;
import chlorine.diymultiblock.structure.pattern.StructurePattern;
import chlorine.diymultiblock.structure.pattern.StructurePatternLoader;
import chlorine.diymultiblock.util.Logger;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Writes a whole arrangement of blocks, the mirror of {@link StructureInput}.
 * <p>
 * The named pattern is laid over each block recorded for {@code symbol} and every cell is set to
 * what the pattern's mappings say, {@code _} included -- so the same file both builds an
 * arrangement and, drawn as air, clears one.
 * <p>
 * <b>It overwrites.</b> There is no per-cell "only if replaceable" filter, because a pattern is
 * placed as a unit: refusing half of it would leave the machine having produced something that is
 * not the arrangement the recipe promised. Guard with a {@link StructureInput} when the recipe
 * should only run against particular ground.
 */
public class StructureOutput extends AbstractRecipeOutput implements IModularRecipeOutput {

    /** The JSON {@code type}, the NBT {@code id} and the parser registry key. All one word. */
    public static final String TYPE = "structure";

    /** How the anchors to write at are chosen from the usable ones. */
    public enum Pick {

        /** In the order the formation check recorded the symbol's blocks. */
        FIRST,
        /** Drawn from the machine's evaluation seed, so a run always draws the same ones. */
        RANDOM;

        public String key() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        /** An unknown value falls back to {@link #FIRST} with a warning. */
        public static Pick fromKey(String key) {
            for (Pick pick : values()) {
                if (pick.key()
                    .equals(key)) return pick;
            }
            Logger.warn("A structure output has an unknown 'pick': {} (expected first or random)", key);
            return FIRST;
        }
    }

    private char symbol;
    private String patternName;
    private int amount;
    private IExpression amountExpr;
    private boolean optional;
    private int index = -1;
    private Pick pick = Pick.FIRST;

    public StructureOutput(char symbol, String patternName, int amount, boolean optional) {
        this.symbol = symbol;
        this.patternName = patternName;
        this.amount = amount;
        this.amountExpr = new ConstantExpression(amount);
        this.optional = optional;
    }

    /** NBT reconstruction constructor. */
    public StructureOutput() {
        this('\0', null, 1, false);
    }

    @Override
    public IPortType.Type getPortType() {
        return IPortType.Type.BLOCK;
    }

    @Override
    public int getIndex() {
        return index;
    }

    public void setIndex(int index) {
        this.index = index;
    }

    public char getSymbol() {
        return symbol;
    }

    public String getPatternName() {
        return patternName;
    }

    public int getAmount() {
        return amount;
    }

    public boolean isOptional() {
        return optional;
    }

    public Pick getPick() {
        return pick;
    }

    public void setPick(Pick pick) {
        this.pick = pick;
    }

    /**
     * Whether enough usable anchors exist to write the pattern at.
     * <p>
     * The pattern always fits where it is allowed to go -- it overwrites -- so what is checked is
     * that the machine has anchors whose cells all land somewhere this output may write. A recipe
     * with nowhere to put its output would otherwise start, consume its inputs and place nothing.
     */
    @Override
    public boolean checkCapacity(List<IModularPort> ports, int multiplier, ConditionContext context) {
        if (optional) return true;

        IRecipeContext recipeContext = (context != null) ? context.getRecipeContext() : IRecipeContext.findIn(ports);
        if (recipeContext == null) return false;

        return checkCapacity(recipeContext, multiplier, context);
    }

    public boolean checkCapacity(IRecipeContext context, int multiplier, ConditionContext condContext) {
        if (optional) return true;

        int required = Amounts.toInt(Amounts.times(getRequiredAmount(condContext), multiplier));
        return anchors(context, required, condContext).size() >= required;
    }

    @Override
    public void apply(List<IModularPort> ports, int multiplier, ConditionContext context) {
        IRecipeContext recipeContext = (context != null) ? context.getRecipeContext() : IRecipeContext.findIn(ports);
        if (recipeContext == null) return;

        apply(recipeContext, multiplier, context);
    }

    @Override
    public void apply(List<IModularPort> ports, int multiplier) {
        apply(ports, multiplier, null);
    }

    public void apply(IRecipeContext context, int multiplier, ConditionContext condContext) {
        World world = context.getWorld();
        String facing = machineFacing(context);
        List<int[]> written = new ArrayList<>();

        for (Placement placement : anchors(
            context,
            Amounts.toInt(Amounts.times(getRequiredAmount(condContext), multiplier)),
            condContext)) {
            int[] anchorCell = placement.cell;
            // An anchor that does not resolve to a block has nowhere to put the pattern.
            int[] anchorPos = context.getCellPosition(anchorCell[0], anchorCell[1], anchorCell[2]);
            if (anchorPos == null) continue;

            List<StructurePattern.Cell> cells = placement.pattern.cellsFor(facing);
            Map<CellMapping, CellMapping.Resolved> settled = StructurePattern.settle(cells, condContext);

            List<int[]> positions = new ArrayList<>();
            for (StructurePattern.Cell cell : cells) {
                positions.add(
                    context.getCellPosition(anchorCell[0] + cell.a, anchorCell[1] + cell.b, anchorCell[2] + cell.c));
            }

            // Asked here rather than read off the cell: a mapping may answer per position, and a
            // capped one has to count what the whole placement puts down.
            String[] blocks = PlacementDraw
                .blocksFor(cells, positions, settled, condContext != null ? condContext.getEvaluationSeed() : 0L);
            for (int i = 0; i < blocks.length; i++) {
                int[] pos = positions.get(i);
                if (pos != null && blocks[i] != null && setBlockAt(world, pos, blocks[i])) written.add(pos);
            }
        }

        // Neighbour notifications are held back until the whole arrangement is down. Notifying
        // as each block lands lets a half-written pattern trigger updates against itself, which
        // is how BlockOutput ended up recursing through blocks that react in invalidate().
        for (int[] pos : written) {
            world.func_147453_f(pos[0], pos[1], pos[2], world.getBlock(pos[0], pos[1], pos[2]));
        }
    }

    /** The anchor cells this output will write at, up to {@code limit}; visible for tests. */
    List<int[]> chosenAnchors(IRecipeContext context, int limit, ConditionContext condContext) {
        List<int[]> cells = new ArrayList<>();
        for (Placement placement : anchors(context, limit, condContext)) cells.add(placement.cell);
        return cells;
    }

    /** An anchor cell and the pattern to write there, which differs per anchor for alternatives. */
    private static final class Placement {

        final int[] cell;
        final StructurePattern pattern;

        Placement(int[] cell, StructurePattern pattern) {
            this.cell = cell;
            this.pattern = pattern;
        }
    }

    /**
     * The anchor cells this output will write at, up to {@code limit}.
     * <p>
     * Every usable anchor is gathered before any is chosen, so a random pick draws from all of
     * them rather than from the first few.
     */
    private List<Placement> anchors(IRecipeContext context, int limit, ConditionContext condContext) {
        List<Placement> usable = usableAnchors(context, condContext);
        if (pick == Pick.RANDOM) {
            return SeededSample.take(usable, limit, condContext != null ? condContext.getEvaluationSeed() : 0L);
        }
        return usable.size() > limit ? new ArrayList<>(usable.subList(0, Math.max(limit, 0))) : usable;
    }

    private List<Placement> usableAnchors(IRecipeContext context, ConditionContext condContext) {
        List<Placement> found = new ArrayList<>();
        List<ChunkCoordinates> positions = context.getSymbolPositions(symbol);
        if (positions == null) return found;

        StructurePattern pattern = StructurePatternLoader.getInstance()
            .get(patternName);
        if (pattern == null) return found;

        String facing = machineFacing(context);
        World world = context.getWorld();

        for (ChunkCoordinates pos : positions) {
            if (!indexMatches(world, pos)) continue;

            int[] cell = context.getSymbolCell(pos.posX, pos.posY, pos.posZ);
            if (cell == null) continue;
            // Drawn before the fit test, so a candidate that would break the machine makes
            // this anchor unusable for this run instead of being swapped for a smaller one.
            StructurePattern chosen = pattern.choose(condContext, pos.posX, pos.posY, pos.posZ);
            if (chosen != null && clearOfMachine(context, chosen.cellsFor(facing), cell)) {
                found.add(new Placement(cell, chosen));
            }
        }
        return found;
    }

    /**
     * Whether writing the pattern at this anchor would leave the machine intact.
     * <p>
     * A symbol usually names many blocks -- a floor is one symbol repeated -- so <b>which</b> anchor
     * gets written is chosen by this class, not by the recipe author. That makes it this class's
     * job not to pick one that destroys the structure running the recipe: a pattern anchored near
     * an edge reaches through the wall, replaces it, and nothing raises.
     * <p>
     * Any position the formation check recorded belongs to the machine, and
     * {@link IRecipeContext#getSymbolCell} answers exactly that. It doubles as a fit test, because a
     * pattern can only leave the machine's inside by crossing its shell.
     * <p>
     * The input side needs no equivalent. It consumes only what the author drew and what actually
     * matched, so eating a wall means having written the wall's block into the pattern on purpose.
     */
    private boolean clearOfMachine(IRecipeContext context, List<StructurePattern.Cell> cells, int[] anchorCell) {
        for (StructurePattern.Cell cell : cells) {
            int[] pos = context.getCellPosition(anchorCell[0] + cell.a, anchorCell[1] + cell.b, anchorCell[2] + cell.c);
            if (pos == null) return false;
            if (context.getSymbolCell(pos[0], pos[1], pos[2]) != null) return false;
        }
        return true;
    }

    private boolean setBlockAt(World world, int[] pos, String blockId) {
        String[] parts = blockId.split(":");
        if (parts.length < 2) return false;

        Block block = GameRegistry.findBlock(parts[0], parts[1]);
        if (block == null) return false;

        int meta = 0;
        if (parts.length >= 3 && !parts[2].equals("*")) {
            try {
                meta = Integer.parseInt(parts[2]);
            } catch (NumberFormatException ignored) {}
        }

        // Flag 2: send to clients without notifying neighbours. The notification happens once the
        // whole pattern is placed.
        world.setBlock(pos[0], pos[1], pos[2], block, meta, 2);
        world.markBlockForUpdate(pos[0], pos[1], pos[2]);
        return true;
    }

    /**
     * The pattern is transformed with the <b>machine's</b> facing, never one of its own, so a
     * placed arrangement lines up with the machine that placed it.
     */
    private String machineFacing(IRecipeContext context) {
        IStructureEntry entry = context.getCurrentStructure();
        return entry == null ? null : entry.getDefaultFacing();
    }

    private boolean indexMatches(World world, ChunkCoordinates pos) {
        if (index == -1) return true;
        TileEntity te = world.getTileEntity(pos.posX, pos.posY, pos.posZ);
        return !(te instanceof IModularPort) || ((IModularPort) te).getAssignedIndex() == index;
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
    public IRecipeOutput copy() {
        return copy(1);
    }

    @Override
    public IRecipeOutput copy(int multiplier) {
        StructureOutput result = new StructureOutput(
            symbol,
            patternName,
            Amounts.toInt((long) amount * multiplier),
            optional);
        result.amountExpr = ArithmeticExpression.scaled(this.amountExpr, multiplier);
        result.interval = this.interval;
        result.index = this.index;
        result.pick = this.pick;
        return result;
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        nbt.setString("id", TYPE);
        nbt.setString("symbol", String.valueOf(symbol));
        if (patternName != null) nbt.setString("pattern", patternName);
        if (amountExpr instanceof ConstantExpression) {
            nbt.setInteger("amount", amount);
        } else {
            nbt.setString("amountExpr", amountExpr.toString());
        }
        nbt.setBoolean("optional", optional);
        nbt.setInteger("interval", interval);
        nbt.setInteger("index", index);
        nbt.setString("pick", pick.key());
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        this.symbol = nbt.getString("symbol")
            .isEmpty() ? '\0'
                : nbt.getString("symbol")
                    .charAt(0);
        this.patternName = nbt.hasKey("pattern") ? nbt.getString("pattern") : null;
        this.optional = nbt.getBoolean("optional");
        this.interval = nbt.getInteger("interval");
        this.index = nbt.hasKey("index") ? nbt.getInteger("index") : -1;
        this.pick = nbt.hasKey("pick") ? Pick.fromKey(nbt.getString("pick")) : Pick.FIRST;

        this.amount = nbt.getInteger("amount");
        this.amountExpr = nbt.hasKey("amountExpr") ? ExpressionParser.parseExpression(nbt.getString("amountExpr"))
            : new ConstantExpression(amount);
    }

    @Override
    public void read(JsonObject json) {
        readPerTick(json, 0);
        if (json.has("pick")) {
            this.pick = Pick.fromKey(
                json.get("pick")
                    .getAsString());
        }
        if (json.has("index")) {
            this.index = json.get("index")
                .getAsInt();
        }
        if (json.has("amount")) {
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
        json.addProperty("type", TYPE);
        json.addProperty("symbol", String.valueOf(symbol));
        if (patternName != null) json.addProperty("pattern", patternName);
        if (amountExpr instanceof ConstantExpression) {
            json.addProperty("amount", amount);
        } else {
            json.addProperty("amount", amountExpr.toString());
        }
        if (optional) json.addProperty("optional", true);
        if (index != -1) json.addProperty("index", index);
        if (pick != Pick.FIRST) json.addProperty("pick", pick.key());
        if (interval > 0) json.addProperty("perTick", interval);
    }

    public static IRecipeOutput fromJson(JsonObject json) {
        char symbol = json.has("symbol") ? StructureSymbols.requireAddressable(
            json.get("symbol")
                .getAsString()
                .charAt(0),
            "a structure output") : '\0';
        String pattern = json.has("pattern") ? json.get("pattern")
            .getAsString() : null;
        boolean optional = json.has("optional") && json.get("optional")
            .getAsBoolean();

        StructureOutput output = new StructureOutput(symbol, pattern, 1, optional);
        output.read(json);

        if (pattern == null) {
            Logger.error("A structure output has no 'pattern' - it can never place anything");
        } else if (StructurePatternLoader.getInstance()
            .get(pattern) == null) {
                Logger.warn("Structure output references an unknown pattern: {}", pattern);
            }
        return output;
    }

    @Override
    public void accept(IRecipeVisitor visitor) {
        visitor.visit(this);
    }

    @Override
    public RecipeTickResult getFailureResult(boolean perTick) {
        return RecipeTickResult.BLOCK_OUTPUT_FULL;
    }
}
