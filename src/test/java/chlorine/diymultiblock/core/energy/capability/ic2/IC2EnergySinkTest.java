package chlorine.diymultiblock.core.energy.capability.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.config.MachineryConfig;
import ic2.api.energy.tile.IEnergySink;

/**
 * IC2 の機械へ RF を渡したとき，本当に入った量を答えることの検証．
 *
 * injectEnergy が返すのは入りきらなかった量である．それを入った量として答えると，満タンの機械に
 * 断られた RF は消え，残りを送り元へ戻す作りでは，入った RF が送り元にも残って増える．
 */
@DisplayName("IC2 の機械へ渡した RF の量")
public class IC2EnergySinkTest {

    private static final ForgeDirection OPEN = ForgeDirection.WEST, CLOSED = ForgeDirection.EAST;

    /** Takes what fits and hands back the rest, as the IC2 API asks. */
    private static final class Machine extends TileEntity implements IEnergySink {

        final double capacity;
        double stored;

        Machine(double capacity, double stored) {
            this.capacity = capacity;
            this.stored = stored;
        }

        @Override
        public double getDemandedEnergy() {
            return capacity - stored;
        }

        @Override
        public int getSinkTier() {
            return 1;
        }

        @Override
        public double injectEnergy(ForgeDirection from, double amount, double voltage) {
            double taken = Math.min(amount, capacity - stored);
            stored += taken;
            return amount - taken;
        }

        @Override
        public boolean acceptsEnergyFrom(TileEntity emitter, ForgeDirection from) {
            return from == OPEN;
        }
    }

    private int rate;

    @BeforeEach
    public void setRate() {
        rate = MachineryConfig.rftToEU;
        MachineryConfig.rftToEU = 4;
    }

    @AfterEach
    public void restoreRate() {
        MachineryConfig.rftToEU = rate;
    }

    private static void assertInsert(int expected, Machine machine, ForgeDirection side, double storedAfter) {
        double before = machine.stored;
        IC2EnergySink sink = new IC2EnergySink(machine, side);
        assertEquals(expected, sink.insert(128, true), "simulated");
        assertEquals(before, machine.stored, "simulating must not fill it");
        assertEquals(expected, sink.insert(128, false), "inserted");
        assertEquals(storedAfter, machine.stored);
    }

    @Test
    @DisplayName("空きがあれば全部入ったと答える")
    public void testRoomForAll() {
        assertInsert(128, new Machine(40_000, 0), OPEN, 32);
    }

    @Test
    @DisplayName("一部しか入らなければ，その分だけを答える")
    public void testRoomForSome() {
        assertInsert(40, new Machine(100, 90), OPEN, 100);
    }

    @Test
    @DisplayName("満タンなら 0")
    public void testFull() {
        assertInsert(0, new Machine(100, 100), OPEN, 100);
    }

    @Test
    @DisplayName("閉じた面からは 0 で，中身も変わらない")
    public void testClosedSide() {
        assertInsert(0, new Machine(100, 0), CLOSED, 0);
    }

    @Test
    @DisplayName("換算が割り切れなくても，入った EU の分より少なくは答えない")
    public void testFractionsNeverMakeEnergy() {
        for (int rfPerEu : new int[] { 1, 3, 4, 7 }) {
            MachineryConfig.rftToEU = rfPerEu;
            for (int amount = 1; amount <= 100; amount++) {
                for (double room = 0; room < 40; room += 0.3) {
                    Machine machine = new Machine(room, 0);
                    int taken = new IC2EnergySink(machine, OPEN).insert(amount, false);
                    String where = amount + " RF at " + rfPerEu + " into " + room + " EU";
                    assertTrue(taken <= amount, where);
                    assertTrue(taken >= machine.stored * rfPerEu - 1e-5, where);
                    assertTrue(taken < machine.stored * rfPerEu + 1, where);
                }
            }
        }
    }
}
