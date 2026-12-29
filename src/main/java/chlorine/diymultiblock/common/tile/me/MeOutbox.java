package chlorine.diymultiblock.common.tile.me;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ObjLongConsumer;
import java.util.function.ToLongFunction;

import chlorine.diymultiblock.api.modular.port.IBulkOutputPort.Room;
import chlorine.diymultiblock.api.recipe.io.Amounts;

/**
 * What an ME output port has taken but not yet handed to its network.
 * <p>
 * While linked it takes any amount. Once the network leaves something behind it takes nothing until that is gone, so
 * no more than one tick of output ever waits here. Free of AE2 classes, so it can be tested without a grid.
 *
 * @param <T> the stack type; its own size is ignored
 */
public final class MeOutbox<T> {

    /** The port the outbox belongs to. */
    public interface Port<T> {

        boolean isLinked();

        /** The world's tick. */
        long now();

        boolean sameKind(T a, T b);

        /** @return how much the network did not take */
        long send(T kind, long amount);

        /** Moves what the slots or the tank hold into the outbox. */
        void emptyOwnSpace();

        /** The contents changed and have to be saved. */
        void changed();
    }

    private static final class Entry<T> {

        final T kind;
        long amount;

        Entry(T kind, long amount) {
            this.kind = kind;
            this.amount = amount;
        }
    }

    private final Port<T> port;
    private final List<Entry<T>> entries = new ArrayList<>();
    /** The network left something behind the last time. */
    private boolean refused;
    private long addedAt = Long.MIN_VALUE;
    private Room lastRoom = Room.OWN_SPACE;

    public MeOutbox(Port<T> port) {
        this.port = port;
    }

    /**
     * Sends what came in on an earlier tick before answering. The outputs of one payout share a tick, so none of them
     * is refused because of the one before it.
     */
    public Room askRoom() {
        if (!refused && !entries.isEmpty() && addedAt != port.now()) sendWaiting();
        if (!port.isLinked()) lastRoom = Room.OWN_SPACE;
        else lastRoom = refused ? Room.NONE : Room.ANY;
        return lastRoom;
    }

    public Room lastRoom() {
        return lastRoom;
    }

    /** Takes all of it, linked or not. The kind is kept, so pass a copy. */
    public void add(T kind, long amount) {
        if (kind == null || amount <= 0) return;
        addedAt = port.now();
        Entry<T> entry = find(kind);
        if (entry == null) entries.add(new Entry<>(kind, amount));
        else entry.amount = Amounts.plus(entry.amount, amount);
        port.changed();
    }

    /** Puts back what was saved. It is sent on the first chance. */
    public void load(T kind, long amount) {
        if (kind != null && amount > 0) entries.add(new Entry<>(kind, amount));
    }

    /** The regular send. The slots or tank wait until the outbox is empty, or a flickering link would pile them up. */
    public void transfer() {
        if (!port.isLinked()) return;
        sendWaiting();
        if (!entries.isEmpty()) return;
        port.emptyOwnSpace();
        sendWaiting();
    }

    public void sendWaiting() {
        if (entries.isEmpty() || !port.isLinked()) return;
        for (Entry<T> entry : entries) {
            entry.amount = Math.max(0, Math.min(entry.amount, port.send(entry.kind, entry.amount)));
        }
        entries.removeIf(entry -> entry.amount <= 0);
        refused = !entries.isEmpty();
        port.changed();
    }

    /** Whether something waits that the next send may not clear: the storage was full, or the link is down. */
    public boolean isStuck() {
        return !entries.isEmpty() && (refused || !port.isLinked());
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    public void clear() {
        entries.clear();
        refused = false;
    }

    public void forEach(ObjLongConsumer<T> visitor) {
        for (Entry<T> entry : entries) visitor.accept(entry.kind, entry.amount);
    }

    /** Takes some of the first kind out, up to what {@code most} says for it. Only while something waits. */
    public void takeFirst(ToLongFunction<T> most, ObjLongConsumer<T> visitor) {
        Entry<T> entry = entries.get(0);
        long taken = Math.min(most.applyAsLong(entry.kind), entry.amount);
        entry.amount -= taken;
        if (entry.amount <= 0) entries.remove(0);
        if (entries.isEmpty()) refused = false;
        visitor.accept(entry.kind, taken);
    }

    private Entry<T> find(T kind) {
        for (Entry<T> entry : entries) {
            if (port.sameKind(entry.kind, kind)) return entry;
        }
        return null;
    }
}
