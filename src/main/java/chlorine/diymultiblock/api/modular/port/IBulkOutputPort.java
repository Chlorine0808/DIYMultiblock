package chlorine.diymultiblock.api.modular.port;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

/**
 * An output port that can take a payout of any size at once, past what its slots or tank hold.
 * <p>
 * A payout asks for room first and is handed over after. {@link #askRoom()} is the question; the handover goes by
 * {@link #lastRoom()}, so an answer still counts when the port changes in between (its network goes down).
 */
public interface IBulkOutputPort {

    enum Room {
        /** Only what the slots or the tank hold, like any other port. */
        OWN_SPACE,
        /** Any amount, of anything. */
        ANY,
        /** Nothing, not even into free slots. */
        NONE
    }

    /** What the port takes now. */
    Room askRoom();

    /** What the last {@link #askRoom()} answered. */
    Room lastRoom();

    interface Items extends IBulkOutputPort {

        /** Takes all of it. Only after {@link Room#ANY}. */
        void takeItems(ItemStack kind, long amount);
    }

    interface Fluids extends IBulkOutputPort {

        /** Takes all of it. Only after {@link Room#ANY}. */
        void takeFluid(FluidStack kind, long amount);
    }
}
