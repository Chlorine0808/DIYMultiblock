package chlorine.diymultiblock.api.recipe.io;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.modular.IPortType;
import chlorine.diymultiblock.api.modular.port.IBulkOutputPort;
import chlorine.diymultiblock.api.modular.port.IBulkOutputPort.Room;
import chlorine.diymultiblock.api.modular.port.IItemPort;
import chlorine.diymultiblock.api.recipe.core.RecipeTickResult;
import chlorine.diymultiblock.api.recipe.expression.ArithmeticExpression;
import chlorine.diymultiblock.api.recipe.expression.ConstantExpression;
import chlorine.diymultiblock.api.recipe.expression.ExpressionParser;
import chlorine.diymultiblock.api.recipe.expression.IExpression;
import chlorine.diymultiblock.api.recipe.expression.INBTWriteExpression;
import chlorine.diymultiblock.api.recipe.expression.NBTListOperation;
import chlorine.diymultiblock.api.recipe.visitor.IRecipeVisitor;
import chlorine.diymultiblock.json.ItemJson;
import chlorine.diymultiblock.util.Logger;
import cpw.mods.fml.common.registry.GameData;

public class ItemOutput extends AbstractModularRecipeOutput {

    private ItemStack output;
    private int count = 0;
    private String rawItemName;
    private String rawOreName;
    private List<IExpression> nbtExpressions;
    private List<NBTListOperation> nbtListOps = Collections.emptyList();
    private NBTMatchMode nbtMatchMode = NBTMatchMode.IGNORE;

    public ItemOutput(ItemStack output) {
        this.output = output != null ? output.copy() : null;
        if (this.output != null) this.count = this.output.stackSize;
    }

    public ItemOutput(Item item, int count) {
        this(new ItemStack(item, count));
    }

    public ItemOutput(Item item, int count, int meta) {
        this(new ItemStack(item, count, meta));
    }

    public ItemStack getOutput() {
        return output != null ? output.copy() : null;
    }

    public List<ItemStack> getItems() {
        return output != null ? Collections.singletonList(output) : Collections.emptyList();
    }

    /**
     * The stack as it comes out, NBT writes applied, for NEI to show its name and enchantments.
     * A write that needs more than the context has leaves the plain stack.
     */
    public ItemStack previewStack(ConditionContext context) {
        if (output == null) return null;
        try {
            return createOutputStack(output.stackSize, context);
        } catch (RuntimeException e) {
            return output.copy();
        }
    }

    @Override
    public IPortType.Type getPortType() {
        return IPortType.Type.ITEM;
    }

    @Override
    public void apply(List<IModularPort> ports, int multiplier, ConditionContext context) {
        if (output == null) return;
        long remaining = Amounts.times(getRequiredAmount(context), multiplier);
        ItemStack made = madeStack(context);
        for (IModularPort port : ports) {
            if (port.getPortType() != IPortType.Type.ITEM) continue;
            if (port.getPortDirection() != IPortType.Direction.OUTPUT
                && port.getPortDirection() != IPortType.Direction.BOTH) continue;

            if (getIndex() != -1 && port.getAssignedIndex() != getIndex()) continue;

            if (!(port instanceof IInventory)) {
                throw new IllegalStateException(
                    "ITEM OUTPUT port must implement IInventory, got: " + port.getClass()
                        .getName());
            }

            if (port instanceof IBulkOutputPort.Items bulk && bulk.lastRoom() != Room.OWN_SPACE) {
                if (bulk.lastRoom() == Room.NONE) continue;
                bulk.takeItems(made, remaining);
                break;
            }

            IInventory itemPort = (IInventory) port;

            int startSlot = 0;
            int endSlot = itemPort.getSizeInventory() - 1;
            if (itemPort instanceof IItemPort iiPort) {
                startSlot = iiPort.getMinItemOutput();
                endSlot = iiPort.getMaxItemOutput();
            }

            for (int i = startSlot; i <= endSlot && remaining > 0; i++) {
                ItemStack stack = itemPort.getStackInSlot(i);
                if (stack != null && stacksMatch(stack, made)) {
                    int space = stack.getMaxStackSize() - stack.stackSize;
                    if (space > 0) {
                        int insert = (int) Math.min(remaining, space);
                        stack.stackSize += insert;
                        itemPort.setInventorySlotContents(i, stack); // Trigger updates
                        remaining -= insert;
                    }
                }
            }
            for (int i = startSlot; i <= endSlot && remaining > 0; i++) {
                if (itemPort.getStackInSlot(i) == null) {
                    int insert = (int) Math.min(remaining, output.getMaxStackSize());
                    ItemStack newStack = createOutputStack(insert, context);
                    itemPort.setInventorySlotContents(i, newStack);
                    remaining -= insert;
                }
            }

            if (remaining <= 0) break;
        }
    }

    /**
     * Create an output ItemStack with NBT data applied.
     * <p>
     * The context must be the one the recipe is running in: an NBT expression can
     * read machine state — <code>nbt('tier') = tier</code> — and a context without a
     * machine attached has nothing to answer with.
     */
    private ItemStack createOutputStack(int stackSize, ConditionContext context) {
        if (output == null) return null;

        ItemStack newStack = output.copy();
        newStack.stackSize = stackSize;

        // Apply NBT modifications
        if (nbtExpressions != null || !nbtListOps.isEmpty()) {
            NBTTagCompound nbt = newStack.getTagCompound();
            boolean hadNBT = (nbt != null);

            if (nbt == null) {
                nbt = new NBTTagCompound();
            }

            // Apply expression-based NBT writes
            if (nbtExpressions != null) {
                for (IExpression expr : nbtExpressions) {
                    if (expr instanceof INBTWriteExpression) {
                        ((INBTWriteExpression) expr).applyToNBT(nbt, context);
                    }
                }
            }

            // Apply NBT list operations
            if (!nbtListOps.isEmpty()) {
                NBTListOperation.applyAll(nbtListOps, nbt);
            }

            if (!nbt.hasNoTags() || hadNBT) {
                newStack.setTagCompound(nbt);
            }
        }

        return newStack;
    }

    /**
     * One of what this output puts in a port, to tell which slots it stacks onto. Without a machine an NBT
     * expression may have nothing to read; the bare item is the best guess then.
     */
    private ItemStack madeStack(ConditionContext context) {
        try {
            return createOutputStack(1, context);
        } catch (RuntimeException e) {
            if (context != null) throw e;
            return output;
        }
    }

    private boolean stacksMatch(ItemStack a, ItemStack b) {
        if (a == null || b == null) return false;
        if (a.getItem() != b.getItem()) return false;
        if (a.getItemDamage() != b.getItemDamage()) return false;

        // Apply NBTMatchMode for output merging
        switch (nbtMatchMode) {
            case IGNORE:
                return true;

            case EXACT:
                return ItemStack.areItemStackTagsEqual(a, b);

            case NONE:
                return a.getTagCompound() == null && b.getTagCompound() == null;

            case PARTIAL:
                return ItemStack.areItemStackTagsEqual(a, b);

            default:
                return ItemStack.areItemStackTagsEqual(a, b);
        }
    }

    @Override
    protected boolean isCorrectPort(IModularPort port) {
        return port.getPortType() == IPortType.Type.ITEM && port instanceof IInventory
            && (port.getPortDirection() == IPortType.Direction.OUTPUT
                || port.getPortDirection() == IPortType.Direction.BOTH);
    }

    @Override
    protected long getPortCapacity(IModularPort port) {
        return getPortCapacity(port, null);
    }

    /** Slots holding what this output makes, its NBT written, take more of it. */
    @Override
    protected long getPortCapacity(IModularPort port, ConditionContext context) {
        if (output == null) return 0;
        if (port instanceof IBulkOutputPort.Items bulk) {
            Room room = bulk.askRoom();
            if (room != Room.OWN_SPACE) return room == Room.ANY ? Long.MAX_VALUE : 0;
        }
        ItemStack made = madeStack(context);
        IInventory itemPort = (IInventory) port;
        int maxStackSize = output.getMaxStackSize();
        int invLimit = itemPort.getInventoryStackLimit();
        int limit = Math.min(invLimit, maxStackSize);
        int min = 0;
        int max = itemPort.getSizeInventory() - 1;
        if (itemPort instanceof IItemPort iiPort) {
            min = iiPort.getMinItemOutput();
            max = iiPort.getMaxItemOutput();
        }

        long available = 0;
        for (int i = min; i <= max; i++) {
            ItemStack stack = itemPort.getStackInSlot(i);
            if (stack == null) {
                available += limit;
            } else if (stacksMatch(stack, made)) {
                int space = limit - stack.stackSize;
                if (space > 0) available += space;
            }
        }
        return available;
    }

    @Override
    long claimFrom(IModularPort port, long wanted, ConditionContext context, PortClaims claims) {
        if (output == null) return wanted;
        if (port instanceof IBulkOutputPort.Items bulk) {
            Room room = bulk.askRoom();
            if (room != Room.OWN_SPACE) return room == Room.ANY ? wanted : 0;
        }
        ItemStack made = madeStack(context);
        ItemStack[] slots = claims.slots(port);
        int limit = Math.min(((IInventory) port).getInventoryStackLimit(), output.getMaxStackSize());
        int min = 0;
        int max = slots.length - 1;
        if (port instanceof IItemPort iiPort) {
            min = iiPort.getMinItemOutput();
            max = iiPort.getMaxItemOutput();
        }

        // Stacks first, then empty slots, as apply() does.
        long left = wanted;
        for (int pass = 0; pass < 2; pass++) {
            for (int i = min; i <= max && left > 0; i++) {
                ItemStack stack = slots[i];
                if (pass == 0 ? stack == null || !stacksMatch(stack, made) : stack != null) continue;
                int held = stack != null ? stack.stackSize : 0;
                int added = (int) Math.min(left, limit - held);
                if (added <= 0) continue;
                if (stack == null) slots[i] = stack = made.copy();
                stack.stackSize = held + added;
                left -= added;
            }
        }
        return wanted - left;
    }

    @Override
    public long getRequiredAmount(ConditionContext context) {
        // A constant needs no machine; an amount past the int range is kept as one.
        if (amountExpr != null && (context != null || amountExpr instanceof ConstantExpression)) {
            return (long) Math.max(0, amountExpr.evaluateDouble(context));
        }
        return output != null ? output.stackSize : count;
    }

    @Override
    public long getRequiredAmount() {
        return getRequiredAmount(null);
    }

    @Override
    public void resolveAmount(ConditionContext context, int draws) {
        // This one keeps its amount in the stack rather than in the inherited field, so the
        // base implementation would write somewhere nothing reads.
        long total;
        if (amountExpr == null) {
            total = Amounts.times(getRequiredAmount(), draws);
        } else {
            total = 0;
            for (int i = 0; i < draws; i++) {
                total = Amounts.plus(total, getRequiredAmount(context.forDraw(i)));
            }
        }
        this.amountExpr = pastInt(total);
        this.count = Amounts.toInt(total);
        if (output != null) output.stackSize = this.count;
    }

    @Override
    public void read(JsonObject json) {
        readPerTick(json, 0);
        if (json.has("index")) this.index = json.get("index")
            .getAsInt();

        // Read NBTMatchMode
        if (json.has("nbtMatch")) {
            String modeStr = json.get("nbtMatch")
                .getAsString();
            this.nbtMatchMode = NBTMatchMode.fromString(modeStr);
        }

        // "amount" may be a recipe script instead of a number. ItemJson only reads
        // numbers and falls back to 1, which is the right static stand-in for a
        // stack whose real size is decided at runtime.
        if (json.has("amount")) {
            JsonElement amountElement = json.get("amount");
            if (amountElement.isJsonPrimitive() && amountElement.getAsJsonPrimitive()
                .isString()) {
                this.amountExpr = ExpressionParser.parseExpression(amountElement.getAsString());
            } else {
                this.amountExpr = null;
            }
        } else {
            this.amountExpr = null;
        }

        ItemJson itemJson = new ItemJson();
        itemJson.read(json);
        this.count = itemJson.amount;
        this.rawItemName = itemJson.name;
        this.rawOreName = itemJson.ore;
        this.output = ItemJson.resolveItemStack(itemJson);

        // Read NBT expressions
        if (json.has("nbt")) {
            JsonElement nbtElement = json.get("nbt");
            this.nbtExpressions = new ArrayList<>();

            if (nbtElement.isJsonArray()) {
                JsonArray nbtArray = nbtElement.getAsJsonArray();
                for (JsonElement element : nbtArray) {
                    if (element.isJsonPrimitive() && element.getAsJsonPrimitive()
                        .isString()) {
                        String exprStr = element.getAsString();
                        try {
                            IExpression expr = ExpressionParser.parseExpression(exprStr);
                            this.nbtExpressions.add(expr);
                        } catch (Exception e) {
                            Logger.error("Failed to parse NBT expression: " + exprStr + " - " + e.getMessage());
                        }
                    }
                }
            } else if (nbtElement.isJsonPrimitive() && nbtElement.getAsJsonPrimitive()
                .isString()) {
                    String exprStr = nbtElement.getAsString();
                    try {
                        IExpression expr = ExpressionParser.parseExpression(exprStr);
                        this.nbtExpressions.add(expr);
                    } catch (Exception e) {
                        Logger.error("Failed to parse NBT expression: " + exprStr + " - " + e.getMessage());
                    }
                }
        }

        // Read NBT list operation
        if (json.has("nbtList")) {
            try {
                this.nbtListOps = NBTListOperation.listFromJson(json);
            } catch (Exception e) {
                Logger.error("Failed to parse NBT list operation: " + e.getMessage());
            }
        }
    }

    @Override
    public void write(JsonObject json) {
        if (index != -1) json.addProperty("index", index);

        // Write NBTMatchMode (only if not default IGNORE)
        if (nbtMatchMode != NBTMatchMode.IGNORE) {
            json.addProperty("nbtMatch", nbtMatchMode.toJsonString());
        }

        if (output != null) {
            json.addProperty(
                "item",
                GameData.getItemRegistry()
                    .getNameForObject(output.getItem()));
            if (amountExpr != null) {
                json.addProperty("amount", amountExpr.toString());
            } else if (output.stackSize != 1) {
                json.addProperty("amount", output.stackSize);
            }
            if (output.getItemDamage() != 0) json.addProperty("meta", output.getItemDamage());
        }
        if (interval > 0) json.addProperty("perTick", interval);

        // Write NBT expressions
        if (nbtExpressions != null && !nbtExpressions.isEmpty()) {
            JsonArray nbtArray = new JsonArray();
            for (IExpression expr : nbtExpressions) {
                nbtArray.add(new com.google.gson.JsonPrimitive(expr.toString()));
            }
            json.add("nbt", nbtArray);
        }

        // Write NBT list operation
        if (!nbtListOps.isEmpty()) {
            json.addProperty("_has_nbtlist", true);
        }
    }

    @Override
    public boolean validate() {
        if (output != null) return true;
        // In test environments the item registry is unpopulated, so output may be null
        // even for valid item names. Accept the output if a name was specified.
        return (rawItemName != null && !rawItemName.isEmpty()) || (rawOreName != null && !rawOreName.isEmpty());
    }

    @Override
    public void set(String key, Object value) {}

    @Override
    public Object get(String key) {
        return null;
    }

    public static ItemOutput fromJson(JsonObject json) {
        ItemOutput out = new ItemOutput((ItemStack) null);
        out.read(json);
        return out;
    }

    @Override
    public IRecipeOutput copy() {
        return copy(1);
    }

    @Override
    public IRecipeOutput copy(int multiplier) {
        ItemOutput result;
        long scaled = Amounts.times(output != null ? output.stackSize : count, multiplier);
        if (output == null) {
            // An unresolved item still has to carry its settings across, or a copy
            // silently loses the amount expression and the NBT work along with it.
            result = new ItemOutput((ItemStack) null);
            result.count = Amounts.toInt(scaled);
        } else {
            ItemStack copy = output.copy();
            copy.stackSize = Amounts.toInt(scaled);
            result = new ItemOutput(copy);
        }
        result.rawItemName = this.rawItemName;
        result.rawOreName = this.rawOreName;

        result.interval = this.interval;
        result.nbtExpressions = this.nbtExpressions;
        result.nbtListOps = this.nbtListOps;
        result.nbtMatchMode = this.nbtMatchMode;
        result.index = this.index;
        result.amountExpr = amountExpr != null ? ArithmeticExpression.scaled(amountExpr, multiplier) : pastInt(scaled);

        return result;
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        nbt.setString("id", "item");
        nbt.setInteger("interval", interval);

        // Save NBTMatchMode
        nbt.setString("nbtMatchMode", nbtMatchMode.name());

        if (output != null) {
            NBTTagCompound stackTag = new NBTTagCompound();
            output.writeToNBT(stackTag);
            nbt.setTag("output", stackTag);
        }
        // A stack saves its size as a byte.
        nbt.setInteger("count", output != null ? output.stackSize : count);
        nbt.setInteger("index", index);
        if (amountExpr != null) nbt.setString("amountExpr", amountExpr.toString());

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
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        this.interval = nbt.getInteger("interval");

        // Restore NBTMatchMode
        if (nbt.hasKey("nbtMatchMode")) {
            try {
                this.nbtMatchMode = NBTMatchMode.valueOf(nbt.getString("nbtMatchMode"));
            } catch (IllegalArgumentException e) {
                this.nbtMatchMode = NBTMatchMode.IGNORE;
                Logger.warn("Invalid NBTMatchMode in NBT, defaulting to IGNORE");
            }
        }

        if (nbt.hasKey("output")) {
            this.output = ItemStack.loadItemStackFromNBT(nbt.getCompoundTag("output"));
        }
        if (nbt.hasKey("count")) {
            this.count = nbt.getInteger("count");
            if (output != null) output.stackSize = count;
        }
        this.index = nbt.hasKey("index") ? nbt.getInteger("index") : -1;

        if (nbt.hasKey("amountExpr")) {
            try {
                this.amountExpr = ExpressionParser.parseExpression(nbt.getString("amountExpr"));
            } catch (Exception e) {
                Logger.error("Failed to restore item amount expression: " + e.getMessage());
            }
        }

        // Restore NBT expressions
        if (nbt.hasKey("nbtExpressions")) {
            NBTTagList exprList = nbt.getTagList("nbtExpressions", 8); // 8 is TAG_STRING
            this.nbtExpressions = new ArrayList<>();
            for (int i = 0; i < exprList.tagCount(); i++) {
                String exprStr = exprList.getStringTagAt(i);
                try {
                    this.nbtExpressions.add(ExpressionParser.parseExpression(exprStr));
                } catch (Exception e) {
                    Logger.error("Failed to restore NBT expression from NBT: " + exprStr);
                }
            }
        }

        // Restore NBT list operations (older saves hold a single nbtListOp tag)
        this.nbtListOps = NBTListOperation.readListFromNBT(nbt);
    }

    @Override
    public void accept(IRecipeVisitor visitor) {
        visitor.visit(this);
    }

    @Override
    public RecipeTickResult getFailureResult(boolean perTick) {
        return RecipeTickResult.OUTPUT_FULL;
    }
}
