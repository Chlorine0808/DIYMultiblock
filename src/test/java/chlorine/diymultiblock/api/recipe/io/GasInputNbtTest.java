package chlorine.diymultiblock.api.recipe.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** A perTick gas input may omit "gas"; saving a running machine must not throw on the null name. */
@DisplayName("ガス入力の NBT")
public class GasInputNbtTest {

    @Test
    @DisplayName("gas を省いた入力を保存しても例外にならず，読むと null のまま")
    void unnamedGasRoundTripsAsNull() {
        GasInput in = new GasInput(null, 50);
        NBTTagCompound nbt = new NBTTagCompound();
        in.writeToNBT(nbt);
        assertFalse(nbt.hasKey("gas"));

        GasInput back = new GasInput("x", 0);
        back.readFromNBT(nbt);
        assertNull(back.getGasName());
        assertEquals(50, back.getAmount());
    }

    @Test
    @DisplayName("名前つきの入力は名前を保つ")
    void namedGasKeepsName() {
        NBTTagCompound nbt = new NBTTagCompound();
        new GasInput("hydrogen", 10).writeToNBT(nbt);
        GasInput back = new GasInput(null, 0);
        back.readFromNBT(nbt);
        assertEquals("hydrogen", back.getGasName());
    }
}
