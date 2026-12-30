package chlorine.diymultiblock.api.recipe.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChunkCoordinates;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.recipe.expression.StubMachineContext;

/**
 * {@code nbt('x') += n} on a block output adds to the block that was in the cell. It used to start from an
 * empty compound, so += 1000 wrote 1000. Placing needs a World, so the whole path is selftest sNB.
 */
class BlockOutputCompoundNbtTest {

    private static BlockOutput output(String... lines) {
        return BlockOutput.fromJson(
            new JsonParser().parse(
                "{ \"symbol\": \"D\", \"block\": \"minecraft:noteblock\", \"nbt\": [\"" + String.join("\",\"", lines)
                    + "\"] }")
                .getAsJsonObject());
    }

    private static NBTTagCompound resolve(BlockOutput output, NBTTagCompound before) {
        return output.resolveNbt(before, StubMachineContext.withMachine());
    }

    private static NBTTagCompound energy(int value) {
        NBTTagCompound nbt = new NBTTagCompound();
        nbt.setInteger("energy", value);
        nbt.setString("owner", "someone");
        return nbt;
    }

    @Test
    void addsToTheValueTheCellHeld() {
        assertEquals(1500, resolve(output("nbt('energy') += 1000"), energy(500)).getInteger("energy"));
        assertEquals(400, resolve(output("nbt('energy') -= 100"), energy(500)).getInteger("energy"));
    }

    @Test
    void startsFromZeroWithNothingInTheCell() {
        assertEquals(1000, resolve(output("nbt('energy') += 1000"), null).getInteger("energy"));
    }

    @Test
    void onlyTheNamedKeyIsCarriedOver() {
        NBTTagCompound result = resolve(output("nbt('energy') += 1000"), energy(500));

        assertFalse(result.hasKey("owner"));
    }

    @Test
    void plainAssignmentDoesNotReadTheCell() {
        assertEquals(7, resolve(output("nbt('energy') = 7"), energy(500)).getInteger("energy"));
    }

    @Test
    void anEarlierLineWinsOverTheCell() {
        NBTTagCompound result = resolve(output("nbt('energy') = 1", "nbt('energy') += 2"), energy(500));

        assertEquals(3, result.getInteger("energy"));
    }

    @Test
    void readsANestedKey() {
        NBTTagCompound before = new NBTTagCompound();
        before.setTag("store", energy(500));

        NBTTagCompound result = resolve(output("nbt('store.energy') += 1000"), before);

        assertEquals(
            1500,
            result.getCompoundTag("store")
                .getInteger("energy"));
    }

    @Test
    void theCellIsLeftAlone() {
        NBTTagCompound before = energy(500);

        resolve(output("nbt('energy') += 1000"), before);

        assertEquals(500, before.getInteger("energy"));
    }

    @Test
    void whatTheCellHeldAtTheStartSurvivesASave() {
        BlockOutput output = output("nbt('energy') += 1000");
        output.rememberCells(Collections.singletonMap(new ChunkCoordinates(1, -2, 3), energy(500)));
        NBTTagCompound saved = new NBTTagCompound();
        output.writeToNBT(saved);

        BlockOutput restored = output("nbt('energy') += 1000");
        restored.readFromNBT(saved);

        assertEquals(
            500,
            restored.startedWith(new ChunkCoordinates(1, -2, 3))
                .getInteger("energy"));
        assertNull(restored.startedWith(new ChunkCoordinates(0, 0, 0)));
    }

    @Test
    void onlyCompoundAssignmentsNeedTheCell() {
        assertTrue(output("nbt('energy') += 1000").readsCellNbt());
        assertFalse(output("nbt('energy') = 1000").readsCellNbt());
    }
}
