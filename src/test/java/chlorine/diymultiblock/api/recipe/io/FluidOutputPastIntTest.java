package chlorine.diymultiblock.api.recipe.io;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.condition.ConditionContext;

/**
 * A linked ME port takes any amount, so a fluid output past the int range is paid out whole; cut to an int, the rest
 * would vanish after its inputs were taken. The payout itself needs the fluid registry and is in the selftest.
 */
class FluidOutputPastIntTest {

    private static final ConditionContext CONTEXT = new ConditionContext(null, 0, 0, 0);

    @Test
    void aBatchPastTheIntRangeKeepsItsAmountThroughASave() {
        FluidOutput output = new FluidOutput("water", 2_000_000_000);
        output.resolveAmount(CONTEXT, 3);
        assertEquals(6_000_000_000L, output.getRequiredAmount(CONTEXT));

        NBTTagCompound nbt = new NBTTagCompound();
        output.writeToNBT(nbt);
        FluidOutput restored = new FluidOutput("", 0);
        restored.readFromNBT(nbt);
        assertEquals(6_000_000_000L, restored.getRequiredAmount(null));
    }

    @Test
    void aPerTickCopyIsNotCut() {
        assertEquals(
            6_000_000_000L,
            new FluidOutput("water", 2_000_000_000).copy(3)
                .getRequiredAmount(null));
    }
}
