package chlorine.diymultiblock.api.recipe.expression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * One input or output may carry several nbtList operations, each on its own list path: an enchanted book can
 * require StoredEnchantments and rewrite ench at once. The JSON takes an array as well as the old single object.
 */
class NBTListOperationListTest {

    private static JsonObject json(String text) {
        return new JsonParser().parse(text)
            .getAsJsonObject();
    }

    private static final String TWO = "{ \"nbtList\": ["
        + " { \"path\": \"StoredEnchantments\", \"ops\": [ { \"id\": 16, \"lvl\": \">=1\" } ] },"
        + " { \"path\": \"ench\", \"ops\": [ { \"id\": 34, \"lvl\": 3 } ] } ] }";

    private static NBTTagCompound entry(int id, int lvl) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setShort("id", (short) id);
        tag.setShort("lvl", (short) lvl);
        return tag;
    }

    private static NBTTagCompound withList(String path, NBTTagCompound... entries) {
        NBTTagCompound nbt = new NBTTagCompound();
        NBTTagList list = new NBTTagList();
        for (NBTTagCompound e : entries) list.appendTag(e);
        nbt.setTag(path, list);
        return nbt;
    }

    @Test
    void readsAnArray() {
        List<NBTListOperation> ops = NBTListOperation.listFromJson(json(TWO));

        assertEquals(2, ops.size());
        assertEquals(
            "StoredEnchantments",
            ops.get(0)
                .getPath());
        assertEquals(
            "ench",
            ops.get(1)
                .getPath());
    }

    @Test
    void readsTheSingleObjectAsBefore() {
        List<NBTListOperation> ops = NBTListOperation
            .listFromJson(json("{ \"nbtList\": { \"path\": \"ench\", \"ops\": [ { \"id\": 16, \"lvl\": 1 } ] } }"));

        assertEquals(1, ops.size());
        assertEquals(
            "ench",
            ops.get(0)
                .getPath());
    }

    @Test
    void noKeyMeansNoOperations() {
        assertTrue(
            NBTListOperation.listFromJson(json("{}"))
                .isEmpty());
    }

    @Test
    void matchesOnlyWhenEveryOperationMatches() {
        List<NBTListOperation> ops = NBTListOperation.listFromJson(json(TWO));
        NBTTagCompound both = withList("StoredEnchantments", entry(16, 2));
        both.setTag("ench", new NBTTagList());

        assertTrue(NBTListOperation.matchesAll(ops, both));
        assertFalse(NBTListOperation.matchesAll(ops, withList("StoredEnchantments", entry(17, 2))));
        // ench has no REQUIRE ops, but its list must still be present, as with a single operation
        assertFalse(NBTListOperation.matchesAll(ops, withList("StoredEnchantments", entry(16, 2))));
    }

    @Test
    void noOperationsMatchAnything() {
        assertTrue(NBTListOperation.matchesAll(Collections.emptyList(), new NBTTagCompound()));
    }

    @Test
    void appliesInWrittenOrder() {
        // The second removes what the first adds, so only the written order leaves the list empty.
        List<NBTListOperation> ops = NBTListOperation.listFromJson(
            json(
                "{ \"nbtList\": ["
                    + " { \"path\": \"ench\", \"ops\": [ { \"id\": 34, \"lvl\": 3 } ] },"
                    + " { \"path\": \"ench\", \"ops\": [ { \"id\": 34, \"lvl\": 0 } ] } ] }"));
        NBTTagCompound nbt = new NBTTagCompound();

        NBTListOperation.applyAll(ops, nbt);

        assertEquals(
            0,
            nbt.getTagList("ench", 10)
                .tagCount());
    }

    @Test
    void appliesEveryPath() {
        NBTTagCompound nbt = new NBTTagCompound();

        NBTListOperation.applyAll(NBTListOperation.listFromJson(json(TWO)), nbt);

        assertEquals(
            34,
            nbt.getTagList("ench", 10)
                .getCompoundTagAt(0)
                .getShort("id"));
        assertTrue(nbt.hasKey("StoredEnchantments"));
    }

    @Test
    void survivesTheNbtRoundTrip() {
        NBTTagCompound parent = new NBTTagCompound();
        NBTListOperation.writeListToNBT(NBTListOperation.listFromJson(json(TWO)), parent);

        List<NBTListOperation> back = NBTListOperation.readListFromNBT(parent);

        assertEquals(2, back.size());
        assertEquals(
            "ench",
            back.get(1)
                .getPath());
        assertEquals(
            1,
            back.get(1)
                .getPatterns()
                .size());
    }

    @Test
    void readsTheOldSingleTag() {
        NBTTagCompound old = new NBTTagCompound();
        NBTTagCompound opTag = new NBTTagCompound();
        NBTListOperation.fromJson(json("{ \"nbtList\": { \"path\": \"ench\", \"ops\": [ { \"id\": 16, \"lvl\": 1 } ] } }"))
            .writeToNBT(opTag);
        old.setTag("nbtListOp", opTag);

        List<NBTListOperation> back = NBTListOperation.readListFromNBT(old);

        assertEquals(1, back.size());
        assertEquals(
            "ench",
            back.get(0)
                .getPath());
    }

    @Test
    void writesNothingForNoOperations() {
        NBTTagCompound parent = new NBTTagCompound();
        NBTListOperation.writeListToNBT(Collections.emptyList(), parent);

        assertTrue(parent.hasNoTags());
    }
}
