package chlorine.diymultiblock.common.tile.container;

import java.util.List;

/**
 * The tanks of a multi fluid or gas port. A kind fills the tanks already holding it before an empty one, and one
 * tank never holds two kinds. {@code S} is FluidStack or GasStack; an empty tank holds null.
 */
public final class MultiTanks<S> {

    /** One tank's contents and size. */
    public interface Tank<S> {

        S get();

        void set(S contents);

        int capacity();
    }

    /** How to compare and resize the stacks. */
    public interface Stacks<S> {

        boolean sameKind(S a, S b);

        int amount(S s);

        S withAmount(S s, int amount);
    }

    private final List<? extends Tank<S>> tanks;
    private final Stacks<S> stacks;

    public MultiTanks(List<? extends Tank<S>> tanks, Stacks<S> stacks) {
        this.tanks = tanks;
        this.stacks = stacks;
    }

    public int size() {
        return tanks.size();
    }

    public Tank<S> tank(int index) {
        return tanks.get(index);
    }

    public int fill(S resource, boolean doFill) {
        if (resource == null || stacks.amount(resource) <= 0) return 0;
        int total = stacks.amount(resource);
        int left = total;
        for (int pass = 0; pass < 2 && left > 0; pass++) {
            for (Tank<S> tank : tanks) {
                if (left <= 0) break;
                S held = held(tank);
                boolean fits = pass == 0 ? held != null && stacks.sameKind(held, resource) : held == null;
                if (!fits) continue;
                int stored = held == null ? 0 : stacks.amount(held);
                int moved = Math.min(left, tank.capacity() - stored);
                if (moved <= 0) continue;
                if (doFill) tank.set(stacks.withAmount(resource, stored + moved));
                left -= moved;
            }
        }
        return total - left;
    }

    /** Drains {@code resource}'s kind from every tank holding it, first tank first. */
    public S drain(S resource, boolean doDrain) {
        if (resource == null) return null;
        int want = stacks.amount(resource);
        int taken = 0;
        S kind = null;
        for (Tank<S> tank : tanks) {
            if (taken >= want) break;
            S held = held(tank);
            if (held == null || !stacks.sameKind(held, resource)) continue;
            int moved = Math.min(want - taken, stacks.amount(held));
            if (doDrain) set(tank, held, stacks.amount(held) - moved);
            taken += moved;
            kind = held;
        }
        return taken > 0 ? stacks.withAmount(kind, taken) : null;
    }

    /** Drains up to {@code max} from the source tank; see {@link #sourceTank}. */
    public S drain(int max, int selected, boolean doDrain) {
        int source = sourceTank(selected);
        if (source < 0 || max <= 0) return null;
        Tank<S> tank = tanks.get(source);
        S held = held(tank);
        int moved = Math.min(max, stacks.amount(held));
        if (doDrain) set(tank, held, stacks.amount(held) - moved);
        return stacks.withAmount(held, moved);
    }

    /** What the source tank holds, or null. */
    public S peek(int selected) {
        int source = sourceTank(selected);
        return source < 0 ? null : held(tanks.get(source));
    }

    /** The selected tank if it holds anything, else the first tank that does, else -1. */
    public int sourceTank(int selected) {
        if (selected >= 0 && selected < tanks.size() && held(tanks.get(selected)) != null) return selected;
        for (int i = 0; i < tanks.size(); i++) {
            if (held(tanks.get(i)) != null) return i;
        }
        return -1;
    }

    private S held(Tank<S> tank) {
        S held = tank.get();
        return held == null || stacks.amount(held) <= 0 ? null : held;
    }

    private void set(Tank<S> tank, S held, int amount) {
        tank.set(amount > 0 ? stacks.withAmount(held, amount) : null);
    }
}
