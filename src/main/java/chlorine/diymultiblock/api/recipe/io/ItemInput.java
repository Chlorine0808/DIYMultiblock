package chlorine.diymultiblock.api.recipe.io;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.oredict.OreDictionary;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.modular.IPortType;
import chlorine.diymultiblock.api.modular.port.IItemPort;
import chlorine.diymultiblock.api.recipe.core.RecipeTickResult;
import chlorine.diymultiblock.api.recipe.expression.ArithmeticExpression;
import chlorine.diymultiblock.api.recipe.expression.ArrayLiteralExpression;
import chlorine.diymultiblock.api.recipe.expression.ConstantExpression;
import chlorine.diymultiblock.api.recipe.expression.ExpressionParser;
import chlorine.diymultiblock.api.recipe.expression.IExpression;
import chlorine.diymultiblock.api.recipe.expression.INBTWriteExpression;
import chlorine.diymultiblock.api.recipe.expression.NBTAssignmentExpression;
import chlorine.diymultiblock.api.recipe.expression.NBTListOperation;
import chlorine.diymultiblock.api.recipe.expression.NbtLiteralExpression;
import chlorine.diymultiblock.api.recipe.expression.StringLiteralExpression;
import chlorine.diymultiblock.api.recipe.visitor.IRecipeVisitor;
import chlorine.diymultiblock.json.ItemJson;
import chlorine.diymultiblock.util.Logger;

public class ItemInput extends AbstractModularRecipeInput {

    private String oreDict;
    private ItemStack required;
    private int count = 1;
    private int metaData = 0; // Static meta fallback
    private IExpression countExpr;
    private IExpression metaExpr;
    private List<IExpression> nbtExpressions;
    private List<NBTListOperation> nbtListOps = Collections.emptyList();
    private NBTMatchMode nbtMatchMode = NBTMatchMode.IGNORE;
    /** The tag the nbt assignments build, for exact matching; built on first use. */
    private NBTTagCompound exactReference;

    public ItemInput(ItemStack required) {
        this.required = required != null ? required.copy() : null;
        this.oreDict = null;
        if (this.required != null) this.count = this.required.stackSize;
    }

    public ItemInput(String oreDict, int count) {
        this.required = null;
        this.oreDict = oreDict;
        this.count = count;
    }

    public ItemInput(Item item, int count) {
        this(new ItemStack(item, count));
    }

    public ItemInput(Item item, int count, int meta) {
        this(new ItemStack(item, count, meta));
    }

    public ItemStack getRequired() {
        return required != null ? required.copy() : null;
    }

    public List<ItemStack> getItems() {
        if (required != null) {
            return Collections.singletonList(required);
        } else if (oreDict != null) {
            try {
                List<ItemStack> ores = OreDictionary.getOres(oreDict);
                if (ores == null) return Collections.emptyList();
                List<ItemStack> result = new ArrayList<>();
                for (ItemStack ore : ores) {
                    if (ore == null) continue;
                    ItemStack copy = ore.copy();
                    copy.stackSize = count;
                    result.add(copy);
                }
                return result;
            } catch (Exception e) {
                Logger.error("Error getting ores for: " + oreDict + " - " + e.getMessage());
                return Collections.emptyList();
            }
        }
        return Collections.emptyList();
    }

    @Override
    public IPortType.Type getPortType() {
        return IPortType.Type.ITEM;
    }

    @Override
    public long getRequiredAmount(ConditionContext context) {
        if (countExpr != null && context != null) {
            return Math.max(0, (long) countExpr.evaluateDouble(context));
        }
        return Math.max(0, required != null ? required.stackSize : count);
    }

    @Override
    public IExpression getAmountExpression() {
        return countExpr instanceof ConstantExpression ? null : countExpr;
    }

    @Override
    public long getRequiredAmount() {
        return getRequiredAmount(null);
    }

    @Override
    protected boolean isCorrectPort(IModularPort port) {
        return port.getPortType() == IPortType.Type.ITEM && port instanceof IInventory;
    }

    @Override
    protected long consume(IModularPort port, long remaining, boolean simulate, ConditionContext context) {
        IInventory itemPort = (IInventory) port;
        return take(
            itemPort,
            itemPort::getStackInSlot,
            i -> itemPort.setInventorySlotContents(i, null),
            remaining,
            simulate,
            context);
    }

    @Override
    long claimFrom(IModularPort port, long wanted, ConditionContext context, PortClaims claims) {
        ItemStack[] slots = claims.slots(port);
        return take((IInventory) port, i -> slots[i], i -> slots[i] = null, wanted, false, context);
    }

    /** Takes from the slots as {@code slot} shows them, which are the port's own or a claim's copies. */
    private long take(IInventory itemPort, IntFunction<ItemStack> slot, IntConsumer clear, long remaining,
        boolean simulate, ConditionContext context) {
        long consumed = 0;

        int min = 0;
        int max = itemPort.getSizeInventory() - 1;

        if (itemPort instanceof IItemPort iiPort) {
            min = iiPort.getMinItemInput();
            max = iiPort.getMaxItemInput();
        }

        if (min < 0) return 0;

        for (int i = min; i <= max && remaining > 0; i++) {
            ItemStack stack = slot.apply(i);
            if (stack != null && stacksMatch(stack, context)) {
                int consume = (int) Math.min(stack.stackSize, remaining);
                if (!simulate) {
                    // Apply NBT modifications before consuming
                    applyNBTModifications(stack, context);

                    stack.stackSize -= consume;
                    if (stack.stackSize <= 0) {
                        clear.accept(i);
                    }
                }
                remaining -= consume;
                consumed += consume;
            }
        }
        return consumed;
    }

    /**
     * Apply NBT write operations to the ItemStack. A stack nothing was written to keeps having no
     * tag, so that what is left of it still stacks.
     */
    private void applyNBTModifications(ItemStack stack, ConditionContext context) {
        if (!writesNBT()) return;

        NBTTagCompound nbt = stack.getTagCompound();
        if (nbt == null) nbt = new NBTTagCompound();

        // Apply expression-based NBT writes; the right-hand sides read the item as it was
        if (nbtExpressions != null) {
            ConditionContext ctx = askingAbout((NBTTagCompound) nbt.copy(), context);
            for (IExpression expr : nbtExpressions) {
                if (expr instanceof INBTWriteExpression nbtWriteExpr) {
                    nbtWriteExpr.applyToNBT(nbt, ctx);
                }
            }
        }

        // Apply NBT list operations
        if (!nbtListOps.isEmpty()) {
            NBTListOperation.applyAll(nbtListOps, nbt);
        }

        stack.setTagCompound(nbt.hasNoTags() ? null : nbt);
    }

    private boolean writesNBT() {
        if (!nbtListOps.isEmpty()) return true;
        if (nbtExpressions == null) return false;
        for (IExpression expr : nbtExpressions) {
            if (expr instanceof INBTWriteExpression) return true;
        }
        return false;
    }

    /** The caller's context, with nbt() reading the item's tag instead of the machine. */
    private static ConditionContext askingAbout(NBTTagCompound itemTag, ConditionContext context) {
        ConditionContext base = context != null ? context : new ConditionContext(null, 0, 0, 0);
        return base.withNbtSubject(itemTag);
    }

    protected boolean stacksMatch(ItemStack input, ConditionContext context) {
        if (input == null) return false;

        // Check item/metadata/oredict matching
        if (oreDict != null) {
            int[] ids = OreDictionary.getOreIDs(input);
            int targetId = OreDictionary.getOreID(oreDict);
            boolean found = false;
            for (int id : ids) {
                if (id == targetId) {
                    found = true;
                    break;
                }
            }
            if (!found) return false;
        } else {
            if (required == null) return false;
            if (required.getItem() != input.getItem()) return false;

            int targetMeta = 32767;
            if (metaExpr != null && context != null) {
                targetMeta = (int) metaExpr.evaluateDouble(context);
            } else if (required.getItemDamage() != 32767) {
                targetMeta = required.getItemDamage();
            }

            // 32767 is wildcard
            if (targetMeta != 32767 && targetMeta != input.getItemDamage()) return false;
        }

        // Check NBT matching using the new NBTMatchMode system
        return matchesNBT(input, context);
    }

    /**
     * Check if the ItemStack's NBT matches all NBT conditions (PARTIAL mode). An item without a tag
     * is asked as an empty tag.
     */
    private boolean checkNBTConditions(ItemStack stack, ConditionContext context) {
        NBTTagCompound nbt = stack.getTagCompound();
        if (nbt == null) nbt = new NBTTagCompound();

        if (nbtExpressions != null) {
            ConditionContext ctx = askingAbout(nbt, context);
            for (IExpression expr : nbtExpressions) {
                if (!NbtLines.holds(expr, ctx)) return false;
            }
        }

        return NBTListOperation.matchesAll(nbtListOps, nbt);
    }

    /**
     * Determine the effective NBT match mode based on configuration.
     * If nbtExpressions or nbtListOps are present, PARTIAL mode takes precedence.
     *
     * @return The effective NBT match mode to use
     */
    private NBTMatchMode determineEffectiveMatchMode() {
        // exact with only assignments names the whole tag: the one the assignments build
        if (nbtMatchMode == NBTMatchMode.EXACT && nbtListOps.isEmpty() && onlyAssignments()) {
            return NBTMatchMode.EXACT;
        }
        // If expression-based NBT conditions exist, use PARTIAL mode
        if ((nbtExpressions != null && !nbtExpressions.isEmpty()) || !nbtListOps.isEmpty()) {
            return NBTMatchMode.PARTIAL;
        }
        // Otherwise use the explicitly set mode
        return nbtMatchMode;
    }

    /**
     * True when every expression is a plain "=" of a literal. Only then does the tag they build
     * not depend on a machine, so it can stand as the one tag exact accepts.
     */
    private boolean onlyAssignments() {
        if (nbtExpressions == null || nbtExpressions.isEmpty()) return false;
        for (IExpression expr : nbtExpressions) {
            if (!(expr instanceof NBTAssignmentExpression assignment)) return false;
            if (!"=".equals(assignment.getOperation()) || !isLiteral(assignment.getValueExpression())) return false;
        }
        return true;
    }

    private static boolean isLiteral(IExpression value) {
        if (value instanceof ArrayLiteralExpression array) {
            for (IExpression element : array.getElements()) {
                if (!isLiteral(element)) return false;
            }
            return true;
        }
        return value instanceof NbtLiteralExpression || value instanceof ConstantExpression
            || value instanceof StringLiteralExpression;
    }

    /** Whether exact matching compares against the tag the assignments build. */
    boolean usesExactReference() {
        return determineEffectiveMatchMode() == NBTMatchMode.EXACT && onlyAssignments();
    }

    private NBTTagCompound exactReference() {
        if (exactReference == null) {
            NBTTagCompound reference = new NBTTagCompound();
            ConditionContext ctx = new ConditionContext(null, 0, 0, 0);
            for (IExpression expr : nbtExpressions) {
                ((INBTWriteExpression) expr).applyToNBT(reference, ctx);
            }
            exactReference = reference;
        }
        return exactReference;
    }

    /**
     * Check exact NBT match.
     * For EXACT mode, we need to compare against a reference NBT.
     * If 'required' ItemStack exists, use its NBT as reference.
     * If oreDict is used, EXACT mode requires no NBT on both sides.
     *
     * @param input The ItemStack to check
     * @return true if NBT matches exactly, false otherwise
     */
    private boolean matchesExactNBT(ItemStack input) {
        if (nbtExpressions != null && !nbtExpressions.isEmpty()) {
            return exactReference().equals(input.getTagCompound());
        }
        if (required != null) {
            // Compare against required stack's NBT
            return ItemStack.areItemStackTagsEqual(required, input);
        } else if (oreDict != null) {
            // For OreDictionary items, EXACT mode only matches items without NBT
            // (since we have no reference NBT to compare against)
            return input.getTagCompound() == null;
        }
        return true;
    }

    /**
     * Check if the ItemStack's NBT matches the configured NBT match mode.
     * This integrates the new NBTMatchMode with existing expression-based NBT conditions.
     *
     * @param stack The ItemStack to check
     * @return true if NBT matches according to the effective mode, false otherwise
     */
    private boolean matchesNBT(ItemStack stack, ConditionContext context) {
        // Determine effective match mode
        NBTMatchMode effectiveMode = determineEffectiveMatchMode();

        switch (effectiveMode) {
            case IGNORE:
                return true;

            case NONE:
                return stack.getTagCompound() == null;

            case EXACT:
                return matchesExactNBT(stack);

            case PARTIAL:
                return checkNBTConditions(stack, context);

            default:
                return true;
        }
    }

    @Override
    public void read(JsonObject json) {
        readPerTick(json, 0);
        if (json.has("index")) this.index = json.get("index")
            .getAsInt();

        if (json.has("consume")) {
            this.consume = json.get("consume")
                .getAsBoolean();
        }

        readNbt(json);

        // Common amount/meta expression parsing
        if (json.has("amount")) {
            JsonElement amountElement = json.get("amount");
            if (amountElement.isJsonPrimitive() && amountElement.getAsJsonPrimitive()
                .isString()) {
                this.countExpr = ExpressionParser.parseExpression(amountElement.getAsString());
            } else {
                this.count = amountElement.getAsInt();
                this.countExpr = null;
            }
        } else {
            this.count = 1;
            this.countExpr = null;
        }

        if (json.has("meta") && json.get("meta")
            .isJsonPrimitive()
            && json.get("meta")
                .getAsJsonPrimitive()
                .isString()) {
            this.metaExpr = ExpressionParser.parseExpression(
                json.get("meta")
                    .getAsString());
        } else {
            this.metaExpr = null;
        }

        if (json.has("ore")) {
            this.required = null;
            this.oreDict = json.get("ore")
                .getAsString();
            return;
        }

        ItemJson itemJson = new ItemJson();
        itemJson.read(json);

        if (itemJson.name != null && itemJson.name.startsWith("ore:")) {
            this.required = null;
            this.oreDict = itemJson.name.substring(4);
        } else if (itemJson.ore != null) {
            this.required = null;
            this.oreDict = itemJson.ore;
        } else {
            ItemStack stack = ItemJson.resolveItemStack(itemJson);
            if (stack != null) {
                this.required = stack;
                this.oreDict = null;
                // Preserve countExpr if set, otherwise use resolved stack size
                if (this.countExpr == null) this.count = stack.stackSize;
                this.metaData = stack.getItemDamage();
            } else {
                this.required = null;
                this.oreDict = null;
                Logger.warn("ItemInput failed to resolve item: {}", json);
            }
        }
    }

    /** Reads nbtMatch, nbt and nbtList; split from {@link #read} so matching can be tested without a registry. */
    void readNbt(JsonObject json) {
        exactReference = null;
        // Read NBTMatchMode
        if (json.has("nbtMatch")) {
            String modeStr = json.get("nbtMatch")
                .getAsString();
            this.nbtMatchMode = NBTMatchMode.fromString(modeStr);
        }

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
        if (!consume) json.addProperty("consume", false);
        if (interval > 0) json.addProperty("perTick", interval);

        // Write NBTMatchMode (only if not default IGNORE)
        if (nbtMatchMode != NBTMatchMode.IGNORE) {
            json.addProperty("nbtMatch", nbtMatchMode.toJsonString());
        }

        if (oreDict != null) {
            json.addProperty("ore", oreDict);
            if (countExpr != null) {
                json.addProperty("amount", countExpr.toString());
            } else if (count != 1) {
                json.addProperty("amount", count);
            }
        } else if (required != null) {
            ItemJson data = ItemJson.parseItemStack(required);
            if (data != null) {
                json.addProperty("item", data.name);
                if (countExpr != null) {
                    json.addProperty("amount", countExpr.toString());
                } else if (data.amount != 1) {
                    json.addProperty("amount", data.amount);
                }

                if (metaExpr != null) {
                    json.addProperty("meta", metaExpr.toString());
                } else if (data.meta != 0) {
                    json.addProperty("meta", data.meta);
                }
            }
        }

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
            // NBTListOperation should implement its own write method
            // For now, just indicate it exists
            json.addProperty("_has_nbtlist", true);
        }
    }

    @Override
    public boolean validate() {
        return required != null || oreDict != null;
    }

    @Override
    public void set(String key, Object value) {}

    @Override
    public Object get(String key) {
        return null;
    }

    public static ItemInput fromJson(JsonObject json) {
        ItemInput input = new ItemInput((ItemStack) null);
        input.read(json);
        return input;
    }

    @Override
    public IRecipeInput copy() {
        return copy(1);
    }

    @Override
    public IRecipeInput copy(int multiplier) {
        ItemInput result = required != null ? new ItemInput(required) : new ItemInput(oreDict, count);
        result.count = Amounts.toInt((long) result.count * multiplier);
        if (result.required != null)
            result.required.stackSize = Amounts.toInt((long) result.required.stackSize * multiplier);
        result.countExpr = ArithmeticExpression.scaled(this.countExpr, multiplier);
        result.metaExpr = this.metaExpr;
        result.consume = this.consume;
        result.interval = this.interval;
        result.nbtExpressions = this.nbtExpressions;
        result.nbtListOps = this.nbtListOps;
        result.nbtMatchMode = this.nbtMatchMode;
        result.index = this.index;
        return result;
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        nbt.setString("id", "item");
        nbt.setInteger("count", count);
        nbt.setInteger("interval", interval);
        nbt.setBoolean("consume", consume);
        nbt.setInteger("index", index);

        // Save NBTMatchMode
        nbt.setString("nbtMatchMode", nbtMatchMode.name());

        if (oreDict != null) {
            nbt.setString("ore", oreDict);
        }
        if (required != null) {
            NBTTagCompound stackTag = new NBTTagCompound();
            required.writeToNBT(stackTag);
            nbt.setTag("required", stackTag);
        }

        if (countExpr != null) nbt.setString("countExpr", countExpr.toString());
        if (metaExpr != null) nbt.setString("metaExpr", metaExpr.toString());

        // Save NBT expressions
        if (nbtExpressions != null && !nbtExpressions.isEmpty()) {
            net.minecraft.nbt.NBTTagList exprList = new net.minecraft.nbt.NBTTagList();
            for (IExpression expr : nbtExpressions) {
                exprList.appendTag(new net.minecraft.nbt.NBTTagString(expr.toString()));
            }
            nbt.setTag("nbtExpressions", exprList);
        }

        // Save NBT list operations
        NBTListOperation.writeListToNBT(nbtListOps, nbt);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        this.count = nbt.getInteger("count");
        this.interval = nbt.getInteger("interval");
        this.consume = nbt.getBoolean("consume");
        this.index = nbt.hasKey("index") ? nbt.getInteger("index") : -1;

        // Restore NBTMatchMode
        if (nbt.hasKey("nbtMatchMode")) {
            try {
                this.nbtMatchMode = NBTMatchMode.valueOf(nbt.getString("nbtMatchMode"));
            } catch (IllegalArgumentException e) {
                this.nbtMatchMode = NBTMatchMode.IGNORE;
                Logger.warn("Invalid NBTMatchMode in NBT, defaulting to IGNORE");
            }
        }

        if (nbt.hasKey("ore")) {
            this.oreDict = nbt.getString("ore");
        }
        if (nbt.hasKey("required")) {
            this.required = ItemStack.loadItemStackFromNBT(nbt.getCompoundTag("required"));
        }

        if (nbt.hasKey("countExpr")) {
            try {
                this.countExpr = ExpressionParser.parseExpression(nbt.getString("countExpr"));
            } catch (Exception e) {
                Logger.error("Failed to restore count expression: " + e.getMessage());
            }
        }
        if (nbt.hasKey("metaExpr")) {
            try {
                this.metaExpr = ExpressionParser.parseExpression(nbt.getString("metaExpr"));
            } catch (Exception e) {
                Logger.error("Failed to restore meta expression: " + e.getMessage());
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
        return RecipeTickResult.NO_INPUT;
    }
}
