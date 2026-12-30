package chlorine.diymultiblock.common.tile.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraftforge.common.util.ForgeDirection;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.enums.EnumIO;
import chlorine.diymultiblock.common.tile.energy.input.TEEnergyInputPort;
import mekanism.api.MekanismConfig;
import mekanism.api.lasers.ILaserReceptor;

/** A Mekanism laser brings joules, and the port holds RF. */
@DisplayName("Mekanism のレーザーの J を RF に直して受ける")
class MekanismLaserIntakeTest {

    /** Tier 4 takes 8192 RF at once, more than one packet of the default laser. */
    private final AbstractEnergyIOPortTE port = new TEEnergyInputPort(3);
    private double ratioBefore;

    @BeforeEach
    void openTheTop() {
        ratioBefore = MekanismConfig.general.TO_TE;
        port.sides[ForgeDirection.UP.ordinal()] = EnumIO.INPUT;
    }

    @AfterEach
    void restoreRatio() {
        MekanismConfig.general.TO_TE = ratioBefore;
    }

    private int storedAfter(double joules, ForgeDirection side) {
        ((ILaserReceptor) port).receiveLaserEnergy(joules, side);
        return port.getEnergyStored();
    }

    @Test
    void theDefaultLaserBringsTwoThousandRf() {
        MekanismConfig.general.TO_TE = 0.4;

        assertEquals(2000, storedAfter(5000, ForgeDirection.UP));
    }

    @Test
    void theRatioIsTheOneInMekanismsConfig() {
        MekanismConfig.general.TO_TE = 1.5;

        assertEquals(1500, storedAfter(1000, ForgeDirection.UP));
    }

    @Test
    void aClosedSideTakesNothing() {
        MekanismConfig.general.TO_TE = 0.4;

        assertEquals(0, storedAfter(5000, ForgeDirection.NORTH));
    }
}
