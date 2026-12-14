package chlorine.diymultiblock.api.recipe.expression;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * EN11: an output giving a potion three effects wrote none. Its entries held {@code "Amplifier": 0}, and a 0 in an
 * nbtList entry removes the element, so every entry became a removal. Zero is a plain value once the entry also
 * sets data of its own, and an effect's {@code Id} names it as an enchantment's {@code id} does.
 */
class NBTListPotionEffectsTest {

    private static NBTTagCompound apply(String json) {
        JsonObject wrapper = new JsonParser().parse(json)
            .getAsJsonObject();
        NBTTagCompound nbt = new NBTTagCompound();
        NBTListOperation.applyAll(NBTListOperation.listFromJson(wrapper), nbt);
        return nbt;
    }

    private static final String EFFECTS = "{ \"nbtList\": { \"path\": \"CustomPotionEffects\", \"ops\": ["
        + " { \"Id\": 6, \"Amplifier\": 0, \"Duration\": 1 },"
        + " { \"Id\": 19, \"Amplifier\": 0, \"Duration\": 900 },"
        + " { \"Id\": 1, \"Amplifier\": 0, \"Duration\": 3600 } ] } }";

    @Test
    void everyEffectIsAdded() {
        NBTTagList list = apply(EFFECTS).getTagList("CustomPotionEffects", 10);

        assertEquals(3, list.tagCount());
        assertEquals(
            6,
            list.getCompoundTagAt(0)
                .getByte("Id"));
        assertEquals(
            19,
            list.getCompoundTagAt(1)
                .getByte("Id"));
        assertEquals(
            1,
            list.getCompoundTagAt(2)
                .getByte("Id"));
        assertEquals(
            3600,
            list.getCompoundTagAt(2)
                .getInteger("Duration"));
    }

    @Test
    void anAmplifierOfZeroIsWritten() {
        NBTTagCompound effect = apply(EFFECTS).getTagList("CustomPotionEffects", 10)
            .getCompoundTagAt(0);

        assertEquals(true, effect.hasKey("Amplifier"));
        assertEquals(0, effect.getByte("Amplifier"));
    }

    /** The documented removal keeps working. */
    @Test
    void aZeroLevelStillRemovesTheEnchantment() {
        NBTTagCompound nbt = new NBTTagCompound();
        NBTTagList list = new NBTTagList();
        NBTTagCompound ench = new NBTTagCompound();
        ench.setShort("id", (short) 20);
        ench.setShort("lvl", (short) 2);
        list.appendTag(ench);
        nbt.setTag("ench", list);

        NBTListOperation.applyAll(
            NBTListOperation.listFromJson(
                new JsonParser()
                    .parse("{ \"nbtList\": { \"path\": \"ench\", \"ops\": [ { \"id\": 20, \"lvl\": 0 } ] } }")
                    .getAsJsonObject()),
            nbt);

        assertEquals(
            0,
            nbt.getTagList("ench", 10)
                .tagCount());
    }
}
