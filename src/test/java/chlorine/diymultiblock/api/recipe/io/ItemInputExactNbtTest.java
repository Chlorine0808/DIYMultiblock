package chlorine.diymultiblock.api.recipe.io;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;

/**
 * "nbtMatch": "exact" with assignment scripts compares against the tag the scripts build.
 * Before, the scripts switched matching to PARTIAL and were evaluated against the machine.
 */
public class ItemInputExactNbtTest {

    private static final Item ITEM = new Item();

    private static ItemInput input(String nbtJson) {
        ItemInput input = new ItemInput(new ItemStack(ITEM));
        input.readNbt(
            new JsonParser().parse(nbtJson)
                .getAsJsonObject());
        return input;
    }

    private static ItemStack stack(NBTTagCompound tag) {
        ItemStack stack = new ItemStack(ITEM);
        stack.setTagCompound(tag);
        return stack;
    }

    private static NBTTagCompound named(String name, int uses) {
        NBTTagCompound display = new NBTTagCompound();
        display.setString("Name", name);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("display", display);
        tag.setInteger("uses", uses);
        return tag;
    }

    private static final String TICKET = "{\"nbtMatch\":\"exact\",\"nbt\":[\"nbt('display.Name') = 'Ticket'\",\"nbt('uses') = 3i\"]}";

    @Test
    public void exactAcceptsTheTagTheScriptsBuild() {
        assertTrue(input(TICKET).stacksMatch(stack(named("Ticket", 3)), null));
    }

    @Test
    public void exactRefusesOtherValuesExtraKeysAndNoTag() {
        ItemInput input = input(TICKET);
        assertFalse(input.stacksMatch(stack(named("Other", 3)), null));
        NBTTagCompound extra = named("Ticket", 3);
        extra.setByte("more", (byte) 1);
        assertFalse(input.stacksMatch(stack(extra), null));
        assertFalse(input.stacksMatch(new ItemStack(ITEM), null));
    }

    @Test
    public void exactComparesTypes() {
        NBTTagCompound shortUses = named("Ticket", 0);
        shortUses.setShort("uses", (short) 3);
        assertFalse(input(TICKET).stacksMatch(stack(shortUses), null));
    }

    @Test
    public void exactWithoutScriptsStillMeansTheSameTagAsTheRequiredStack() {
        ItemInput input = input("{\"nbtMatch\":\"exact\"}");
        assertTrue(input.stacksMatch(new ItemStack(ITEM), null));
        assertFalse(input.stacksMatch(stack(named("Ticket", 3)), null));
    }

    // A value read from the machine cannot form a fixed tag, so such scripts keep the old matching.
    @Test
    public void exactWithAMachineValueDoesNotBuildAReference() {
        ItemInput input = input("{\"nbtMatch\":\"exact\",\"nbt\":[\"nbt('uses') = tier\"]}");
        assertFalse(input.usesExactReference());
    }

    @Test
    public void ignoreAcceptsAnyTag() {
        assertTrue(input("{}").stacksMatch(stack(named("Ticket", 3)), null));
    }
}
