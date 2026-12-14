package chlorine.diymultiblock.common.tile.container;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * The tanks of a multi fluid or gas port (2026-12-07 decision 3): a kind fills the tanks that already hold it before
 * it takes an empty one, may spread over several tanks, and never mixes with another kind in one tank. An output port
 * hands out from the chosen tank, or from the first tank that holds anything.
 */
class MultiTanksTest {

    private static final class Stack {

        final String kind;
        final int amount;

        Stack(String kind, int amount) {
            this.kind = kind;
            this.amount = amount;
        }
    }

    private static final MultiTanks.Stacks<Stack> STACKS = new MultiTanks.Stacks<Stack>() {

        @Override
        public boolean sameKind(Stack a, Stack b) {
            return a.kind.equals(b.kind);
        }

        @Override
        public int amount(Stack s) {
            return s.amount;
        }

        @Override
        public Stack withAmount(Stack s, int amount) {
            return new Stack(s.kind, amount);
        }
    };

    private static final class Tank implements MultiTanks.Tank<Stack> {

        Stack content;
        final int capacity;

        Tank(int capacity) {
            this.capacity = capacity;
        }

        @Override
        public Stack get() {
            return content;
        }

        @Override
        public void set(Stack s) {
            content = s;
        }

        @Override
        public int capacity() {
            return capacity;
        }
    }

    private final List<Tank> list = new ArrayList<>();

    private MultiTanks<Stack> tanks(int count, int capacity) {
        for (int i = 0; i < count; i++) list.add(new Tank(capacity));
        return new MultiTanks<>(new ArrayList<>(list), STACKS);
    }

    private String contents() {
        StringBuilder sb = new StringBuilder();
        for (Tank t : list) {
            sb.append(t.content == null ? "-" : t.content.kind + t.content.amount)
                .append(' ');
        }
        return sb.toString()
            .trim();
    }

    @Test
    void twoKindsTakeTwoTanks() {
        MultiTanks<Stack> tanks = tanks(4, 1000);

        assertEquals(300, tanks.fill(new Stack("water", 300), true));
        assertEquals(200, tanks.fill(new Stack("lava", 200), true));

        assertEquals("water300 lava200 - -", contents());
    }

    @Test
    void aKindTopsUpItsOwnTankBeforeTakingAnEmptyOne() {
        MultiTanks<Stack> tanks = tanks(4, 1000);
        tanks.fill(new Stack("water", 300), true);
        tanks.fill(new Stack("lava", 200), true);

        assertEquals(1500, tanks.fill(new Stack("water", 1500), true));

        assertEquals("water1000 lava200 water800 -", contents());
    }

    @Test
    void aKindTopsUpEveryTankItHoldsFirst() {
        MultiTanks<Stack> tanks = tanks(3, 1000);
        list.get(0).content = new Stack("water", 900);
        list.get(2).content = new Stack("water", 900);

        assertEquals(500, tanks.fill(new Stack("water", 500), true));

        assertEquals("water1000 water300 water1000", contents());
    }

    @Test
    void whatDoesNotFitIsLeftOver() {
        MultiTanks<Stack> tanks = tanks(2, 1000);
        tanks.fill(new Stack("lava", 100), true);

        assertEquals(1000, tanks.fill(new Stack("water", 1500), true));
        assertEquals(0, tanks.fill(new Stack("oil", 1), true));
    }

    @Test
    void aSimulatedFillChangesNothing() {
        MultiTanks<Stack> tanks = tanks(2, 1000);

        assertEquals(1500, tanks.fill(new Stack("water", 1500), false));

        assertEquals("- -", contents());
    }

    @Test
    void drainingAKindTakesFromEveryTankThatHoldsIt() {
        MultiTanks<Stack> tanks = tanks(3, 1000);
        tanks.fill(new Stack("water", 1500), true);
        tanks.fill(new Stack("lava", 100), true);

        Stack drained = tanks.drain(new Stack("water", 1200), true);

        assertEquals(1200, drained.amount);
        assertEquals("- water300 lava100", contents());
    }

    @Test
    void drainingAMissingKindGivesNothing() {
        MultiTanks<Stack> tanks = tanks(2, 1000);
        tanks.fill(new Stack("lava", 100), true);

        assertNull(tanks.drain(new Stack("water", 100), true));
    }

    @Test
    void aSimulatedDrainChangesNothing() {
        MultiTanks<Stack> tanks = tanks(2, 1000);
        tanks.fill(new Stack("water", 1500), true);

        assertEquals(1500, tanks.drain(new Stack("water", 2000), false).amount);

        assertEquals("water1000 water500", contents());
    }

    @Test
    void theChosenTankIsTheSource() {
        MultiTanks<Stack> tanks = tanks(3, 1000);
        tanks.fill(new Stack("water", 100), true);
        tanks.fill(new Stack("lava", 200), true);

        assertEquals(1, tanks.sourceTank(1));
        assertEquals("lava", tanks.drain(50, 1, true).kind);
        assertEquals("water100 lava150 -", contents());
    }

    @Test
    void withoutAChoiceTheFirstTankHoldingAnythingIsTheSource() {
        MultiTanks<Stack> tanks = tanks(3, 1000);
        list.get(1).content = new Stack("lava", 200);

        assertEquals(1, tanks.sourceTank(-1));
        assertEquals(1, tanks.sourceTank(2));
        assertEquals("lava", tanks.peek(-1).kind);
    }

    @Test
    void emptyTanksHaveNoSource() {
        MultiTanks<Stack> tanks = tanks(2, 1000);

        assertEquals(-1, tanks.sourceTank(0));
        assertNull(tanks.peek(0));
        assertNull(tanks.drain(100, 0, true));
    }

    @Test
    void anEmptiedTankIsFreeForAnotherKind() {
        MultiTanks<Stack> tanks = tanks(1, 1000);
        tanks.fill(new Stack("water", 100), true);
        tanks.drain(new Stack("water", 100), true);

        assertEquals(100, tanks.fill(new Stack("lava", 100), true));
        assertEquals("lava100", contents());
    }
}
