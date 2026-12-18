package chlorine.diymultiblock.api.recipe.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.Collections;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.modular.IPortType;
import chlorine.diymultiblock.api.recipe.context.IRecipeContext;
import chlorine.diymultiblock.common.tile.MockWorld;
import sun.misc.Unsafe;

/**
 * The nbt lines of an item input ask about the stack in the slot.
 *
 * Two faults hid each other: nbt('key') read the TileEntity at the machine's position, and only a numeric 0 refused,
 * so == and has_nbt never did. Fixing one alone refuses every item that has a condition.
 *
 * The machine here holds the opposite of what the item does, so a line that reads the wrong one gives the wrong
 * answer. An item without a tag is asked as an empty tag, and must come out of a craft still without one, or what is
 * left in the slot stops stacking with ordinary items.
 */
class ItemInputNbtConditionTest {

    private static final Item ITEM = new Item();

    private static final ChunkCoordinates MACHINE = new ChunkCoordinates(0, 0, 0);
    private static final ChunkCoordinates SYMBOL_C = new ChunkCoordinates(5, 0, 0);

    /** A TileEntity that saves one compound. */
    private static final class HoldingTile extends TileEntity {

        private final NBTTagCompound held;

        HoldingTile(NBTTagCompound held) {
            this.held = held;
        }

        @Override
        public void writeToNBT(NBTTagCompound nbt) {
            for (Object key : held.func_150296_c()) nbt.setTag((String) key, held.getTag((String) key));
        }
    }

    private static final class TwoTileWorld extends MockWorld {

        @Override
        public TileEntity getTileEntity(int x, int y, int z) {
            ChunkCoordinates pos = new ChunkCoordinates(x, y, z);
            if (pos.equals(MACHINE)) return new HoldingTile(tag(99, "Machine"));
            return pos.equals(SYMBOL_C) ? new HoldingTile(tag(7, "Symbol")) : null;
        }
    }

    /** World's constructor needs a running server, so the instance is made without it. */
    private static World world() {
        try {
            Field field = Unsafe.class.getDeclaredField("theUnsafe");
            field.setAccessible(true);
            return (World) ((Unsafe) field.get(null)).allocateInstance(TwoTileWorld.class);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static ConditionContext machine() {
        IRecipeContext recipe = (IRecipeContext) Proxy.newProxyInstance(
            IRecipeContext.class.getClassLoader(),
            new Class<?>[] { IRecipeContext.class },
            (proxy, method, args) -> "getSymbolPositions".equals(method.getName()) ? Collections.singletonList(SYMBOL_C)
                : null);
        return new ConditionContext(world(), 0, 0, 0, recipe);
    }

    private static NBTTagCompound tag(int uses, String owner) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("uses", uses);
        tag.setString("owner", owner);
        return tag;
    }

    private static ItemStack stack(int size, NBTTagCompound tag) {
        ItemStack stack = new ItemStack(ITEM, size);
        stack.setTagCompound(tag);
        return stack;
    }

    private static ItemInput input(String... lines) {
        JsonArray nbt = new JsonArray();
        for (String line : lines) nbt.add(new JsonPrimitive(line));
        JsonObject json = new JsonObject();
        json.add("nbt", nbt);
        ItemInput input = new ItemInput(new ItemStack(ITEM));
        input.readNbt(json);
        return input;
    }

    private static IModularPort port(ItemStack... slots) {
        return (IModularPort) Proxy.newProxyInstance(
            IModularPort.class.getClassLoader(),
            new Class<?>[] { IModularPort.class, IInventory.class },
            (proxy, method, args) -> switch (method.getName()) {
            case "getPortType" -> IPortType.Type.ITEM;
            case "getPortDirection" -> IPortType.Direction.INPUT;
            case "getAssignedIndex" -> -1;
            case "getSizeInventory" -> slots.length;
            case "getStackInSlot" -> slots[(Integer) args[0]];
            case "setInventorySlotContents" -> slots[(Integer) args[0]] = (ItemStack) args[1];
            default -> throw new AssertionError(method.getName());
            });
    }

    private static boolean consume(ItemInput input, boolean simulate, ItemStack... slots) {
        return input.process(Collections.singletonList(port(slots)), 1, simulate, machine());
    }

    @ParameterizedTest
    @CsvSource(
        delimiter = '|',
        quoteCharacter = '"',
        value = { "nbt('uses') == 3 | true", "nbt('uses') == 4 | false", "nbt('uses') == 99 | false",
            "nbt('uses') >= 3 | true", "nbt('uses') >= 4 | false", "nbt('uses') | true", "has_nbt('uses') | true",
            "has_nbt('other') | false", "!has_nbt('other') | true", "!has_nbt('uses') | false",
            "nbt('uses') >= 3 && has_nbt('other') | false", "nbt('C', 'uses') == 7 | true",
            "nbt('C', 'uses') == 3 | false", "has_nbt('C', 'uses') | true", "has_nbt('C', 'other') | false" })
    void aLineAsksAboutTheItem(String line, boolean accepted) {
        ItemStack item = stack(1, tag(3, "Steve"));
        assertEquals(accepted, input(line).stacksMatch(item, machine()));
    }

    @ParameterizedTest
    @CsvSource(
        delimiter = '|',
        quoteCharacter = '"',
        value = { "nbt('uses') < 3 | true", "nbt('uses') == 0 | true", "!has_nbt('owner') | true",
            "nbt('uses') >= 1 | false", "nbt('uses') == 99 | false", "nbt('uses') | false", "has_nbt('owner') | false",
            "nbt('uses') = 1 | true", "nbt('owner') == 'Steve' | false", "nbt('owner') != 'Steve' | true",
            "nbt('uses') == '0' | true" })
    void anItemWithoutATagIsAskedAsAnEmptyOne(String line, boolean accepted) {
        ItemStack item = new ItemStack(ITEM);
        assertEquals(accepted, input(line).stacksMatch(item, machine()));
        assertEquals(accepted, input(line).stacksMatch(item, null));
        assertNull(item.getTagCompound());
    }

    @ParameterizedTest
    @CsvSource(
        delimiter = '|',
        quoteCharacter = '"',
        value = { "nbt('owner') == 'Steve' | true", "nbt('owner') == 'Alex' | false", "nbt('owner') != 'Alex' | true",
            "nbt('owner') != 'Steve' | false", "nbt('C', 'owner') == 'Symbol' | true" })
    void aStringTagComparesByItsText(String line, boolean accepted) {
        assertEquals(accepted, input(line).stacksMatch(stack(1, tag(3, "Steve")), machine()));
    }

    @Test
    void everyLineHasToHold() {
        ItemInput input = input("has_nbt('uses')", "nbt('uses') < 3");
        assertTrue(input.stacksMatch(stack(1, tag(2, "Steve")), machine()));
        assertFalse(input.stacksMatch(stack(1, tag(3, "Steve")), machine()));
    }

    @Test
    void anAssignmentIsNoCondition() {
        assertTrue(input("nbt('uses') = 0").stacksMatch(stack(1, tag(3, "Steve")), machine()));
        assertTrue(input("nbt('uses') -= 3", "has_nbt('uses')").stacksMatch(stack(1, tag(3, "Steve")), machine()));
        assertFalse(input("nbt('uses') -= 3", "has_nbt('other')").stacksMatch(stack(1, tag(3, "Steve")), machine()));
    }

    /** One context serves every slot, so what one stack answered must not stand for the next. */
    @Test
    void eachSlotAnswersForItself() {
        ItemStack worn = stack(1, tag(9, "Steve"));
        ItemStack fresh = new ItemStack(ITEM);
        ItemStack used = stack(1, tag(1, "Steve"));
        ItemStack[] slots = { worn, fresh, used };
        ItemInput input = input("has_nbt('uses')", "nbt('uses') < 3");

        assertTrue(consume(input, true, slots));
        assertTrue(input.process(Collections.singletonList(port(slots)), 1, false, machine()));
        assertEquals(1, worn.stackSize);
        assertEquals(1, fresh.stackSize);
        assertNull(slots[2]);
    }

    @Test
    void theCallersContextStillReadsTheMachine() {
        ConditionContext context = machine();
        JsonObject json = new JsonObject();
        json.addProperty("item", "minecraft:paper");
        json.addProperty("amount", "nbt('uses')");
        ItemInput amount = ItemInput.fromJson(json);

        assertFalse(input("nbt('uses') == 99").stacksMatch(stack(1, tag(3, "Steve")), context));
        assertEquals(99, amount.getRequiredAmount(context));
        assertEquals(
            7,
            (long) NbtLinesTest.parse("nbt('C', 'uses')")
                .evaluateDouble(context));
    }

    @Test
    void whatIsLeftOfAPlainStackGetsNoTag() {
        ItemStack slot = new ItemStack(ITEM, 5);
        assertTrue(consume(input("!has_nbt('owner')", "nbt('uses') < 3"), false, slot));
        assertEquals(4, slot.stackSize);
        assertNull(slot.getTagCompound());
    }

    /** A string is no number to add, so this line is a write that leaves the tag empty. */
    @Test
    void aWriteThatWritesNothingLeavesNoTag() {
        ItemStack slot = new ItemStack(ITEM, 5);
        assertTrue(consume(input("nbt('copy') += nbt('C', 'owner')"), false, slot));
        assertEquals(4, slot.stackSize);
        assertNull(slot.getTagCompound());
    }

    @Test
    void aRawTagIsANumberToAddAndSubtract() {
        ItemStack slot = stack(5, tag(3, "Steve"));
        assertTrue(consume(input("nbt('uses') += nbt('C', 'uses')"), false, slot));
        assertEquals(
            10,
            slot.getTagCompound()
                .getInteger("uses"));
    }

    @Test
    void whatIsLeftKeepsTheTagItHad() {
        ItemStack slot = stack(5, tag(3, "Steve"));
        assertTrue(consume(input("nbt('uses') >= 3"), false, slot));
        assertEquals(tag(3, "Steve"), slot.getTagCompound());
    }

    /** Right-hand sides read the item as it was before any line wrote, the same as a block input. */
    @Test
    void anAssignmentReadsTheItemOnItsRightHandSide() {
        ItemStack slot = stack(5, tag(3, "Steve"));
        assertTrue(consume(input("nbt('uses') = 50", "nbt('before') = nbt('uses') * 2"), false, slot));
        assertEquals(
            50,
            slot.getTagCompound()
                .getInteger("uses"));
        assertEquals(
            6,
            slot.getTagCompound()
                .getInteger("before"));
    }

    @Test
    void anAssignmentGivesAPlainItemATag() {
        ItemStack slot = new ItemStack(ITEM, 5);
        assertTrue(consume(input("nbt('uses') += 1"), false, slot));
        assertEquals(
            1,
            slot.getTagCompound()
                .getInteger("uses"));
    }

    @Test
    void aSimulatedRunWritesNothing() {
        ItemStack slot = new ItemStack(ITEM, 5);
        assertTrue(consume(input("nbt('uses') += 1"), true, slot));
        assertEquals(5, slot.stackSize);
        assertNull(slot.getTagCompound());
    }
}
