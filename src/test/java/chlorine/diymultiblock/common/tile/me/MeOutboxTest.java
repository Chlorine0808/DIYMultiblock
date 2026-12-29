package chlorine.diymultiblock.common.tile.me;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.modular.port.IBulkOutputPort.Room;

/**
 * When an ME output port takes output and when it does not. It takes any amount, but once the network leaves something
 * behind it takes nothing more, so a full storage stops the machine instead of piling up without end.
 */
class MeOutboxTest {

    /** A network with a limited storage, and a port with some of its own space filled. */
    private static final class FakePort implements MeOutbox.Port<String> {

        final Map<String, Long> network = new HashMap<>();
        final MeOutbox<String> outbox = new MeOutbox<>(this);
        boolean linked = true;
        long tick;
        long free = Long.MAX_VALUE;
        long ownSpace;
        int sends;

        @Override
        public boolean isLinked() {
            return linked;
        }

        @Override
        public long now() {
            return tick;
        }

        @Override
        public boolean sameKind(String a, String b) {
            return a.equals(b);
        }

        @Override
        public long send(String kind, long amount) {
            sends++;
            long taken = Math.min(free, amount);
            free -= taken;
            network.merge(kind, taken, Long::sum);
            return amount - taken;
        }

        @Override
        public void emptyOwnSpace() {
            if (ownSpace > 0) outbox.add("own", ownSpace);
            ownSpace = 0;
        }

        @Override
        public void changed() {}

        long waiting() {
            long[] sum = { 0 };
            outbox.forEach((kind, amount) -> sum[0] += amount);
            return sum[0];
        }
    }

    @Test
    void theWholeOfOnePayoutIsTakenBeforeAnythingIsSent() {
        FakePort port = new FakePort();
        port.free = 0;

        assertEquals(Room.ANY, port.outbox.askRoom());
        port.outbox.add("a", 5_000_000_000L);
        assertEquals(Room.ANY, port.outbox.askRoom(), "the next output of the same tick");
        port.outbox.add("b", 1);
        assertEquals(0, port.sends);

        port.tick++;
        assertEquals(Room.NONE, port.outbox.askRoom());
        assertEquals(5_000_000_001L, port.waiting());
    }

    @Test
    void aMachineThatPaysOutEveryTickNeverWaits() {
        FakePort port = new FakePort();
        for (int i = 0; i < 9; i++, port.tick++) {
            assertEquals(Room.ANY, port.outbox.askRoom());
            port.outbox.add("a", 100);
        }
        assertEquals(100, port.waiting());
        assertEquals(800, port.network.get("a"));
    }

    @Test
    void aBlockedPortWaitsForTheRegularSendAndOpensOnceAllIsGone() {
        FakePort port = new FakePort();
        port.free = 60;
        port.outbox.askRoom();
        port.outbox.add("a", 100);
        port.tick++;
        assertEquals(Room.NONE, port.outbox.askRoom());

        int sends = port.sends;
        for (int i = 0; i < 9; i++, port.tick++) assertEquals(Room.NONE, port.outbox.askRoom());
        assertEquals(sends, port.sends, "a waiting machine asks every tick; that must not send every tick");

        port.free = 39;
        port.outbox.transfer();
        assertEquals(Room.NONE, port.outbox.askRoom(), "one is still left");
        port.free = 1;
        port.outbox.transfer();
        assertEquals(Room.ANY, port.outbox.askRoom());
        assertEquals(100, port.network.get("a"));
    }

    /** The slots fill up each time the link drops; emptying them on top of a leftover would grow without end. */
    @Test
    void ownSpaceStaysPutWhileSomethingWaits() {
        FakePort port = new FakePort();
        port.free = 0;
        port.outbox.add("a", 10);
        port.ownSpace = 64;
        for (int i = 0; i < 5; i++) port.outbox.transfer();
        assertEquals(10, port.waiting());
        assertEquals(64, port.ownSpace);

        port.free = 1000;
        port.outbox.transfer();
        assertEquals(0, port.ownSpace);
        assertTrue(port.outbox.isEmpty());
        assertEquals(64, port.network.get("own"));
    }

    @Test
    void withoutALinkOnlyTheOwnSpaceIsOffered() {
        FakePort port = new FakePort();
        port.linked = false;
        port.ownSpace = 5;

        assertEquals(Room.OWN_SPACE, port.outbox.askRoom());
        port.outbox.transfer();
        assertEquals(5, port.ownSpace);
        assertEquals(0, port.sends);
    }

    @Test
    void theAnswerHoldsWhenTheLinkDropsBeforeTheHandover() {
        FakePort port = new FakePort();
        port.outbox.askRoom();
        port.linked = false;

        assertEquals(Room.ANY, port.outbox.lastRoom());
        port.outbox.add("a", 1_000_000);
        assertEquals(1_000_000, port.waiting());

        port.linked = true;
        port.outbox.transfer();
        assertEquals(1_000_000, port.network.get("a"));
    }

    @Test
    void amountsStopAtTheEndOfTheLongRange() {
        FakePort port = new FakePort();
        port.outbox.add("a", Long.MAX_VALUE);
        port.outbox.add("a", Long.MAX_VALUE);
        assertEquals(Long.MAX_VALUE, port.waiting());
        assertFalse(port.outbox.isStuck(), "nothing was refused yet");
    }
}
