package chlorine.diymultiblock.common.tile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.modular.PortColor;
import chlorine.diymultiblock.api.modular.port.IRedstoneOutputPort;
import chlorine.diymultiblock.api.structure.core.MachineLogic;
import chlorine.diymultiblock.testsupport.TunableMachine;

/** Which strength each redstone output port is given. See the machine-variables spec §4.3-§4.4. */
@DisplayName("redstoneOutputs のポートへの割り当て")
public class RedstoneOutputAssignmentTest {

    private final TunableMachine machine = new TunableMachine();

    private static class FakePort implements IModularPort, IRedstoneOutputPort {

        final int index;
        final PortColor color;
        int level = -1;
        boolean strong;
        int fed;

        FakePort(int index, PortColor color) {
            this.index = index;
            this.color = color;
        }

        @Override
        public void setRedstoneLevel(int level, boolean strong) {
            this.level = level;
            this.strong = strong;
            fed++;
        }

        @Override
        public void setRecipeRedstoneLevel(int level, boolean strong) {}

        @Override
        public int getRedstoneLevel() {
            return level;
        }

        @Override
        public boolean isStrong() {
            return strong;
        }

        @Override
        public int getAssignedIndex() {
            return index;
        }

        @Override
        public PortColor getPortColor() {
            return color;
        }

        @Override
        public int getTier() {
            return 0;
        }

        @Override
        public void setTier(int tier) {}

        @Override
        public Type getPortType() {
            return Type.REDSTONE;
        }

        @Override
        public Direction getPortDirection() {
            return Direction.OUTPUT;
        }
    }

    private static MachineLogic logic(String json) {
        return MachineLogic.fromJson(
            new JsonParser().parse(json)
                .getAsJsonObject(),
            m -> {});
    }

    private void tickTwice(MachineLogicTicker ticker, MachineLogic logic, List<FakePort> ports) {
        ticker.tick(logic, machine::context, ports);
        ticker.tick(logic, machine::context, ports);
    }

    @Test
    @DisplayName("最初に当てはまった行を使い，切り捨てて 0〜15 に収める")
    public void firstMatchingRuleClamped() {
        FakePort indexed = new FakePort(1, PortColor.NONE);
        FakePort red = new FakePort(-1, PortColor.RED);
        FakePort other = new FakePort(-1, PortColor.NONE);
        MachineLogic logic = logic(
            "{ \"redstoneOutputs\": [ { \"signal\": \"7.9\", \"index\": 1 },"
                + " { \"signal\": \"99\", \"color\": \"red\", \"strong\": true }, { \"signal\": \"-4\" } ] }");

        tickTwice(new MachineLogicTicker(), logic, Arrays.asList(indexed, red, other));

        assertEquals(7, indexed.level);
        assertFalse(indexed.strong);
        assertEquals(15, red.level);
        assertTrue(red.strong);
        assertEquals(0, other.level);
    }

    @Test
    @DisplayName("どの行にも当てはまらないポートは 0")
    public void unmatchedPortGetsZero() {
        FakePort port = new FakePort(3, PortColor.NONE);
        tickTwice(
            new MachineLogicTicker(),
            logic("{ \"redstoneOutputs\": [ { \"signal\": 9, \"index\": 1 } ] }"),
            List.of(port));
        assertEquals(0, port.level);
    }

    @Test
    @DisplayName("強度を渡した先がポートの一覧を作り直しても落ちない")
    public void survivesThePortListBeingRebuilt() {
        List<IModularPort> listed = new java.util.ArrayList<>();
        FakePort first = new FakePort(-1, PortColor.NONE) {

            @Override
            public void setRedstoneLevel(int level, boolean strong) {
                super.setRedstoneLevel(level, strong);
                // What a neighbour notification does: the controller re-checks and refills its ports.
                listed.clear();
                listed.add(this);
            }
        };
        FakePort second = new FakePort(-1, PortColor.NONE);
        listed.add(first);
        listed.add(second);

        MachineLogicTicker ticker = new MachineLogicTicker();
        MachineLogic logic = logic("{ \"redstoneOutputs\": [ { \"signal\": 4 } ] }");
        ticker.tick(logic, machine::context, listed);
        ticker.tick(logic, machine::context, listed);
        assertEquals(4, second.level);
    }

    @Test
    @DisplayName("2 tick に 1 回だけ評価する")
    public void everyOtherTick() {
        FakePort port = new FakePort(-1, PortColor.NONE);
        MachineLogicTicker ticker = new MachineLogicTicker();
        MachineLogic logic = logic("{ \"redstoneOutputs\": [ { \"signal\": 5 } ] }");
        for (int i = 0; i < 10; i++) ticker.tick(logic, machine::context, List.of(port));
        assertEquals(5, port.fed);
    }

    @Test
    @DisplayName("periodic の代入の後に評価するので，同じ tick の新しい値を見る")
    public void signalSeesThisTicksAssignment() {
        machine.variables.reconcile(Collections.singletonMap("heat", 0.0));
        FakePort port = new FakePort(-1, PortColor.NONE);
        MachineLogic logic = logic(
            "{ \"periodic\": [ { \"interval\": 2, \"actions\": \"var('heat') += 3\" } ],"
                + " \"redstoneOutputs\": [ { \"signal\": \"var('heat')\" } ] }");
        tickTwice(new MachineLogicTicker(), logic, List.of(port));
        assertEquals(3, port.level);
    }
}
