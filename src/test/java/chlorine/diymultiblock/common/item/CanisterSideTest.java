package chlorine.diymultiblock.common.item;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.tileentity.TileEntityChest;
import net.minecraftforge.common.util.ForgeDirection;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.common.tile.fluid.input.TEFluidInputPort;
import chlorine.diymultiblock.common.tile.gas.input.TEGasInputPort;
import chlorine.diymultiblock.common.tile.gas.output.TEGasOutputPort;

/**
 * A canister in hand reaches our own ports through any face, as a bucket would (run/ingame_check_release_2026-12-06.md
 * K-C4: the clicked face's input/output setting refused the draw). Other mods' handlers still see the clicked face.
 */
class CanisterSideTest {

    @Test
    void ourPortsAreReachedThroughAnyFace() {
        assertEquals(ForgeDirection.UNKNOWN, CanisterGas.handSide(new TEGasInputPort(), ForgeDirection.NORTH));
        assertEquals(ForgeDirection.UNKNOWN, CanisterGas.handSide(new TEGasOutputPort(), ForgeDirection.UP));
        assertEquals(ForgeDirection.UNKNOWN, ItemFluidCanister.handSide(new TEFluidInputPort(), ForgeDirection.EAST));
    }

    @Test
    void otherHandlersSeeTheClickedFace() {
        assertEquals(ForgeDirection.NORTH, CanisterGas.handSide(new TileEntityChest(), ForgeDirection.NORTH));
        assertEquals(ForgeDirection.WEST, ItemFluidCanister.handSide(new TileEntityChest(), ForgeDirection.WEST));
    }
}
