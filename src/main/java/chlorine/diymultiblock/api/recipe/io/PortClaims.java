package chlorine.diymultiblock.api.recipe.io;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;

import chlorine.diymultiblock.api.modular.IModularPort;

/**
 * What the inputs or outputs checked so far would take from each port, so that the next one sees
 * only what is left. Nothing here touches the ports themselves.
 */
public final class PortClaims {

    private final Map<IModularPort, List<Claim>> amounts = new IdentityHashMap<>();
    private final Map<IModularPort, ItemStack[]> slots = new IdentityHashMap<>();
    private final Map<IModularPort, List<Tank>> tanks = new IdentityHashMap<>();

    private static final class Claim {

        final Object kind;
        long amount;

        Claim(Object kind) {
            this.kind = kind;
        }
    }

    /** One tank as it would stand. Null content is an empty tank, which takes anything. */
    static final class Tank {

        Object content;
        long amount;
        final long capacity;

        Tank(Object content, long amount, long capacity) {
            this.content = amount > 0 ? content : null;
            this.amount = amount > 0 ? amount : 0;
            this.capacity = capacity;
        }
    }

    /**
     * @param kind what is claimed; claims of different kinds in one port do not compete
     * @param free how much the port holds, or has room for, before any claim
     * @return how much of {@code wanted} is still there, which is now claimed
     */
    public long claim(IModularPort port, Object kind, long free, long wanted) {
        List<Claim> claims = amounts.computeIfAbsent(port, p -> new ArrayList<>());
        Claim claim = null;
        for (Claim c : claims) {
            if (Objects.equals(c.kind, kind)) claim = c;
        }
        if (claim == null) {
            claim = new Claim(kind);
            claims.add(claim);
        }
        long got = Math.max(0, Math.min(free - claim.amount, wanted));
        claim.amount += got;
        return got;
    }

    /** The port's slots as they would stand; the stacks are copies, free to change. */
    ItemStack[] slots(IModularPort port) {
        return slots.computeIfAbsent(port, p -> {
            IInventory inventory = (IInventory) p;
            ItemStack[] copy = new ItemStack[inventory.getSizeInventory()];
            for (int i = 0; i < copy.length; i++) {
                ItemStack stack = inventory.getStackInSlot(i);
                copy[i] = stack != null ? stack.copy() : null;
            }
            return copy;
        });
    }

    /** The port's tanks as they would stand, or null before {@link #setTanks}. */
    List<Tank> tanks(IModularPort port) {
        return tanks.get(port);
    }

    List<Tank> setTanks(IModularPort port, List<Tank> read) {
        tanks.put(port, read);
        return read;
    }

    /** Pours into the tanks the way the ports do: those holding the same thing first, then the empty ones. */
    static long pour(List<Tank> tanks, Object content, long wanted) {
        long left = wanted;
        for (int pass = 0; pass < 2; pass++) {
            for (Tank tank : tanks) {
                if (left <= 0) return wanted;
                boolean fits = pass == 0 ? tank.content != null && tank.content.equals(content) : tank.content == null;
                long moved = fits ? Math.min(left, tank.capacity - tank.amount) : 0;
                if (moved <= 0) continue;
                tank.content = content;
                tank.amount += moved;
                left -= moved;
            }
        }
        return wanted - left;
    }
}
