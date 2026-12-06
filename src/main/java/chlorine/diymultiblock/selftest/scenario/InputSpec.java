package chlorine.diymultiblock.selftest.scenario;

/** One thing fed into a machine: an item stack, a fluid or energy. */
public final class InputSpec {

    public enum Kind {
        ITEM,
        FLUID,
        ENERGY
    }

    public final Kind kind;
    /** Null for ENERGY. */
    public final String id;
    public final int amount;
    /** A display name given to an item, so it carries NBT; null for none. */
    public final String name;

    public InputSpec(Kind kind, String id, int amount) {
        this(kind, id, amount, null);
    }

    public InputSpec(Kind kind, String id, int amount, String name) {
        this.kind = kind;
        this.id = id;
        this.amount = amount;
        this.name = name;
    }
}
