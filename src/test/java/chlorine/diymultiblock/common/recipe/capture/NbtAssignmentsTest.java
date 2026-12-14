package chlorine.diymultiblock.common.recipe.capture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagFloat;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.recipe.expression.ExpressionParser;
import chlorine.diymultiblock.api.recipe.expression.INBTWriteExpression;

/** The scripts must rebuild a tag that equals the original, types included, or exact matching fails. */
public class NbtAssignmentsTest {

    private static NBTTagCompound rebuild(List<String> scripts) {
        NBTTagCompound nbt = new NBTTagCompound();
        for (String script : scripts) {
            ((INBTWriteExpression) ExpressionParser.parseExpression(script)).applyToNBT(nbt, null);
        }
        return nbt;
    }

    private static void assertRoundTrip(NBTTagCompound tag) {
        List<String> scripts = NbtAssignments.of(tag);
        assertTrue(scripts != null, "should be writable: " + tag);
        assertEquals(tag, rebuild(scripts), String.valueOf(scripts));
    }

    @Test
    public void everyNumberTypeKeepsItsType() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setByte("b", (byte) 3);
        tag.setShort("s", (short) 300);
        tag.setInteger("i", 70000);
        tag.setLong("l", 5_000_000_000L);
        tag.setFloat("f", 1.5f);
        tag.setDouble("d", 2.25);
        assertRoundTrip(tag);
    }

    @Test
    public void extremeNumbersAndNegativeDoublesKeepTheirType() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setByte("b", Byte.MAX_VALUE);
        tag.setInteger("i", Integer.MAX_VALUE);
        tag.setLong("l", Long.MAX_VALUE);
        tag.setDouble("d", -1.0E-7);
        tag.setFloat("big", 3.0E30f);
        assertRoundTrip(tag);
    }

    @Test
    public void nestedCompoundsUseDottedPaths() {
        NBTTagCompound display = new NBTTagCompound();
        display.setString("Name", "Ticket");
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("display", display);
        assertRoundTrip(tag);
        assertEquals(List.of("nbt('display.Name') = 'Ticket'"), NbtAssignments.of(tag));
    }

    @Test
    public void stringsWithOneKindOfQuoteAreWritable() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("a", "it's");
        tag.setString("b", "say \"hi\"");
        tag.setString("c", "");
        assertRoundTrip(tag);
    }

    @Test
    public void listsOfStringsAndNumbersAreWritable() {
        NBTTagList strings = new NBTTagList();
        strings.appendTag(new NBTTagString("x"));
        strings.appendTag(new NBTTagString("y"));
        NBTTagList ints = new NBTTagList();
        ints.appendTag(new NBTTagInt(1));
        ints.appendTag(new NBTTagInt(2));
        NBTTagList floats = new NBTTagList();
        floats.appendTag(new NBTTagFloat(0.5f));
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("s", strings);
        tag.setTag("i", ints);
        tag.setTag("f", floats);
        assertRoundTrip(tag);
    }

    @Test
    public void anEmptyRootHasNothingToWrite() {
        assertEquals(List.of(), NbtAssignments.of(new NBTTagCompound()));
    }

    @Test
    public void unwritableTagsMakeTheWholeTagUnwritable() {
        NBTTagList enchantments = new NBTTagList();
        enchantments.appendTag(new NBTTagCompound());
        assertUnwritable("list of compounds", t -> t.setTag("ench", enchantments));
        assertUnwritable("int array", t -> t.setIntArray("a", new int[] { 1 }));
        assertUnwritable("byte array", t -> t.setByteArray("a", new byte[] { 1 }));
        NBTTagList outer = new NBTTagList();
        outer.appendTag(new NBTTagList());
        assertUnwritable("list of lists", t -> t.setTag("a", outer));
        assertUnwritable("empty compound", t -> t.setTag("display", new NBTTagCompound()));
        assertUnwritable("empty list", t -> t.setTag("a", new NBTTagList()));
        assertUnwritable("dot in key", t -> t.setInteger("a.b", 1));
        assertUnwritable("quote in key", t -> t.setInteger("a'b", 1));
        assertUnwritable("both quotes", t -> t.setString("a", "'\""));
        assertUnwritable("NaN", t -> t.setDouble("a", Double.NaN));
        assertUnwritable("infinity", t -> t.setFloat("a", Float.POSITIVE_INFINITY));
        // Unary minus turns a typed literal into a double; only doubles survive it.
        assertUnwritable("negative int", t -> t.setInteger("a", -1));
        assertUnwritable("negative float", t -> t.setFloat("a", -0.5f));
        NBTTagList negatives = new NBTTagList();
        negatives.appendTag(new NBTTagInt(-1));
        assertUnwritable("negative in a list", t -> t.setTag("a", negatives));
    }

    private static void assertUnwritable(String what, java.util.function.Consumer<NBTTagCompound> fill) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("ok", 1);
        fill.accept(tag);
        assertNull(NbtAssignments.of(tag), what);
    }
}
