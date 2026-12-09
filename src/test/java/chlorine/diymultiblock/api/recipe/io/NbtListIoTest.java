package chlorine.diymultiblock.api.recipe.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.recipe.expression.NBTListOperation;

/**
 * Item and block inputs and outputs hold every nbtList operation the JSON lists, match only when all of them match,
 * apply them all, and keep them across the NBT copy the server sends to clients. A recipe saved with the single
 * nbtListOp tag still loads.
 */
class NbtListIoTest {

    private static final Item ITEM = new Item();

    private static final String TWO_LISTS = "\"nbtList\": ["
        + " { \"path\": \"StoredEnchantments\", \"ops\": [ { \"id\": 16, \"lvl\": \">=1\" } ] },"
        + " { \"path\": \"ench\", \"ops\": [ { \"id\": 34, \"lvl\": \">=1\" } ] } ]";

    private static final String TWO_WRITES = "\"nbtList\": ["
        + " { \"path\": \"ench\", \"ops\": [ { \"id\": 34, \"lvl\": 3 } ] },"
        + " { \"path\": \"CustomPotionEffects\", \"ops\": [ { \"Id\": 1, \"Amplifier\": 2 } ] } ]";

    private static JsonObject json(String text) {
        return new JsonParser().parse(text)
            .getAsJsonObject();
    }

    private static NBTTagList listOf(int id) {
        NBTTagCompound entry = new NBTTagCompound();
        entry.setShort("id", (short) id);
        entry.setShort("lvl", (short) 1);
        NBTTagList list = new NBTTagList();
        list.appendTag(entry);
        return list;
    }

    private static ItemStack book(boolean stored, boolean ench) {
        NBTTagCompound tag = new NBTTagCompound();
        if (stored) tag.setTag("StoredEnchantments", listOf(16));
        if (ench) tag.setTag("ench", listOf(34));
        ItemStack stack = new ItemStack(ITEM);
        stack.setTagCompound(tag);
        return stack;
    }

    private static ItemInput itemInput(String body) {
        ItemInput input = new ItemInput(new ItemStack(ITEM));
        input.readNbt(json("{" + body + "}"));
        return input;
    }

    @Test
    void itemInputMatchesOnlyWhenEveryListMatches() {
        ItemInput input = itemInput(TWO_LISTS);

        assertTrue(input.stacksMatch(book(true, true), null));
        assertFalse(input.stacksMatch(book(true, false), null));
        assertFalse(input.stacksMatch(book(false, true), null));
    }

    @Test
    void itemInputKeepsEveryListAcrossNbt() {
        ItemInput source = new ItemInput((ItemStack) null);
        source.readNbt(json("{" + TWO_LISTS + "}"));
        NBTTagCompound tag = new NBTTagCompound();
        source.writeToNBT(tag);

        ItemInput back = new ItemInput(new ItemStack(ITEM));
        back.readFromNBT(tag);

        assertFalse(back.stacksMatch(book(true, false), null));
        assertTrue(back.stacksMatch(book(true, true), null));
    }

    @Test
    void itemInputReadsTheOldSingleTag() {
        NBTTagCompound tag = new NBTTagCompound();
        new ItemInput((ItemStack) null).writeToNBT(tag);
        NBTTagCompound opTag = new NBTTagCompound();
        NBTListOperation
            .fromJson(json("{ \"nbtList\": { \"path\": \"ench\", \"ops\": [ { \"id\": 34, \"lvl\": \">=1\" } ] } }"))
            .writeToNBT(opTag);
        tag.setTag("nbtListOp", opTag);

        ItemInput back = new ItemInput(new ItemStack(ITEM));
        back.readFromNBT(tag);

        assertTrue(back.stacksMatch(book(false, true), null));
        assertFalse(back.stacksMatch(book(true, false), null));
    }

    /** The item registry is empty in tests, so the read output gets its stack from a constructor first. */
    private static ItemStack madeBy(String body) {
        NBTTagCompound tag = new NBTTagCompound();
        ItemOutput.fromJson(json("{ \"item\": \"minecraft:book\", " + body + " }"))
            .writeToNBT(tag);
        ItemOutput output = new ItemOutput(new ItemStack(ITEM));
        output.readFromNBT(tag);
        return output.previewStack(new ConditionContext(null, 0, 0, 0));
    }

    @Test
    void itemOutputWritesEveryList() {
        NBTTagCompound made = madeBy(TWO_WRITES).getTagCompound();

        assertEquals(
            34,
            made.getTagList("ench", 10)
                .getCompoundTagAt(0)
                .getShort("id"));
        assertEquals(
            1,
            made.getTagList("CustomPotionEffects", 10)
                .tagCount());
    }

    @Test
    void itemOutputStillReadsOneObject() {
        NBTTagCompound made = madeBy("\"nbtList\": { \"path\": \"ench\", \"ops\": [ { \"id\": 34, \"lvl\": 3 } ] }")
            .getTagCompound();

        assertEquals(
            1,
            made.getTagList("ench", 10)
                .tagCount());
    }

    private static NBTTagList savedOps(NBTTagCompound tag) {
        return tag.getTagList("nbtListOps", 10);
    }

    @Test
    void blockInputKeepsEveryListAcrossNbt() {
        NBTTagCompound tag = new NBTTagCompound();
        BlockInput.fromJson(json("{ \"symbol\": \"O\", " + TWO_LISTS + " }"))
            .writeToNBT(tag);
        assertEquals(2, savedOps(tag).tagCount());

        BlockInput back = BlockInput.fromJson(json("{ \"symbol\": \"O\" }"));
        back.readFromNBT(tag);
        NBTTagCompound again = new NBTTagCompound();
        back.writeToNBT(again);

        assertEquals(savedOps(tag), savedOps(again));
    }

    @Test
    void blockOutputKeepsEveryListAcrossNbt() {
        NBTTagCompound tag = new NBTTagCompound();
        BlockOutput.fromJson(json("{ \"symbol\": \"O\", \"block\": \"minecraft:chest\", " + TWO_WRITES + " }"))
            .writeToNBT(tag);
        assertEquals(2, savedOps(tag).tagCount());

        BlockOutput back = BlockOutput.fromJson(json("{ \"symbol\": \"O\", \"block\": \"minecraft:chest\" }"));
        back.readFromNBT(tag);
        NBTTagCompound again = new NBTTagCompound();
        back.writeToNBT(again);

        assertEquals(savedOps(tag), savedOps(again));
    }

    @Test
    void copiesKeepEveryList() {
        NBTTagCompound tag = new NBTTagCompound();
        BlockInput.fromJson(json("{ \"symbol\": \"O\", " + TWO_LISTS + " }"))
            .copy(2)
            .writeToNBT(tag);

        assertEquals(2, savedOps(tag).tagCount());
    }
}
