package chlorine.diymultiblock.common.tile.item.output;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.recipe.core.ModularRecipe;
import chlorine.diymultiblock.api.recipe.io.ItemInput;
import chlorine.diymultiblock.api.recipe.io.ItemOutput;
import chlorine.diymultiblock.common.recipe.ProcessAgent;
import chlorine.diymultiblock.testsupport.TunableMachine;

/**
 * A recipe paying out into an ME item port with its AE2 grid replaced. Whatever the check lets through has to arrive
 * whole, in the network or in the port.
 */
class MeOutputPortPayoutTest {

    private static final Item A = new Item();
    private static final Item B = new Item();
    private static final ConditionContext CONTEXT = new ConditionContext(null, 0, 0, 0);
    private static final List<IModularPort> NONE = Collections.emptyList();

    private static class MePort extends TEItemOutputPortME {

        final List<ItemStack> kinds = new ArrayList<>();
        final List<Long> amounts = new ArrayList<>();
        boolean linked = true;
        long tick;
        long free = Long.MAX_VALUE;

        @Override
        public boolean isActive() {
            return linked;
        }

        @Override
        protected long worldTick() {
            return tick;
        }

        @Override
        protected long sendToNetwork(ItemStack kind, long amount) {
            long taken = Math.min(free, amount);
            free -= taken;
            if (taken > 0) {
                kinds.add(kind);
                amounts.add(taken);
            }
            return amount - taken;
        }

        long sent(Item item) {
            long total = 0;
            for (int i = 0; i < kinds.size(); i++) {
                if (kinds.get(i)
                    .getItem() == item) total += amounts.get(i);
            }
            return total;
        }

        long inSlots() {
            long total = 0;
            for (int i = 0; i < inv.getSlots(); i++) {
                if (inv.getStackInSlot(i) != null) total += inv.getStackInSlot(i).stackSize;
            }
            return total;
        }
    }

    private static final class PlainPort extends InventoryBasic implements IModularPort {

        private final Direction direction;

        PlainPort(Direction direction, ItemStack... stacks) {
            super("port", false, stacks.length);
            this.direction = direction;
            for (int i = 0; i < stacks.length; i++) setInventorySlotContents(i, stacks[i]);
        }

        @Override
        public Type getPortType() {
            return Type.ITEM;
        }

        @Override
        public Direction getPortDirection() {
            return direction;
        }

        @Override
        public int getTier() {
            return 0;
        }

        @Override
        public void setTier(int tier) {}
    }

    private static ModularRecipe recipe(ItemOutput... outputs) {
        ModularRecipe.Builder builder = ModularRecipe.builder()
            .registryName("me")
            .recipeGroup("test")
            .name("me")
            .duration(1);
        for (ItemOutput output : outputs) builder.addOutput(output);
        return builder.build();
    }

    /** Runs the recipe up to the point where it hands its outputs over. */
    private static ProcessAgent finished(ModularRecipe recipe, List<IModularPort> ports) {
        ProcessAgent agent = new ProcessAgent(null);
        assertNull(recipe.checkOutputCapacity(ports));
        assertTrue(agent.startRecipe(recipe, NONE, ports, CONTEXT));
        agent.tick(NONE, ports, CONTEXT);
        assertTrue(agent.isWaitingForOutput());
        return agent;
    }

    @Test
    void aLinkedPortTakesMoreThanItsSlotsHold() {
        MePort port = new MePort();
        List<IModularPort> ports = Collections.singletonList(port);

        assertTrue(
            finished(recipe(new ItemOutput(A, 1_000_000), new ItemOutput(B, 7)), ports).tryOutput(ports, CONTEXT));
        port.transferToMe();

        assertEquals(1_000_000, port.sent(A));
        assertEquals(7, port.sent(B));
        assertEquals(0, port.inSlots());
        assertEquals(2, port.kinds.size(), "one send for each kind, not one for each stack");
    }

    @Test
    void aFullStorageStopsTheMachineAfterOnePayout() {
        MePort port = new MePort();
        port.free = 999;
        List<IModularPort> ports = Collections.singletonList(port);
        ModularRecipe recipe = recipe(new ItemOutput(A, 1000));
        assertTrue(finished(recipe, ports).tryOutput(ports, CONTEXT));

        port.tick++;
        assertNotNull(recipe.checkOutputCapacity(ports), "one item is still waiting");
        assertEquals(0, port.inSlots());

        port.free = 1;
        port.transferToMe();
        assertNull(recipe.checkOutputCapacity(ports));
        assertEquals(1000, port.sent(A));
    }

    @Test
    void anOfflinePortStillHoldsWhatItsSlotsDo() {
        MePort port = new MePort();
        port.linked = false;
        int slots = port.getMaxItemOutput() - port.getMinItemOutput() + 1;
        List<IModularPort> ports = Collections.singletonList(port);

        assertNotNull(recipe(new ItemOutput(A, slots * 64 + 1)).checkOutputCapacity(ports));
        assertTrue(finished(recipe(new ItemOutput(A, slots * 64)), ports).tryOutput(ports, CONTEXT));
        assertEquals(slots * 64, port.inSlots());
    }

    /** An output placed first can cut the cable. What was promised room is kept in the port. */
    @Test
    void nothingIsLostWhenTheLinkDropsDuringThePayout() {
        MePort port = new MePort() {

            @Override
            public void takeItems(ItemStack kind, long amount) {
                super.takeItems(kind, amount);
                linked = false;
            }
        };
        List<IModularPort> ports = Collections.singletonList(port);
        assertTrue(
            finished(recipe(new ItemOutput(A, 100_000), new ItemOutput(B, 100_000)), ports).tryOutput(ports, CONTEXT));

        port.linked = true;
        port.transferToMe();
        assertEquals(100_000, port.sent(A));
        assertEquals(100_000, port.sent(B));
    }

    /** A constant past the int range, and a batch that multiplies past it. */
    @Test
    void amountsPastTheIntRangeArriveWhole() {
        MePort port = new MePort();
        List<IModularPort> ports = Collections.singletonList(port);
        TunableMachine machine = new TunableMachine();
        machine.maxBatch = 3;
        ProcessAgent agent = new ProcessAgent(machine);
        ModularRecipe recipe = ModularRecipe.builder()
            .registryName("me")
            .recipeGroup("test")
            .name("me")
            .duration(1)
            .addInput(new ItemInput(B, 1))
            .addOutput(new ItemOutput(A, 2_000_000_000))
            .build();
        List<IModularPort> inputs = Collections
            .singletonList(new PlainPort(IModularPort.Direction.INPUT, new ItemStack(B, 3)));

        assertTrue(agent.startRecipe(recipe, inputs, ports, machine.context()));
        assertEquals(3, agent.getBatchSize());
        agent.tick(inputs, ports, machine.context());
        assertTrue(agent.tryOutput(ports, machine.context()));
        port.transferToMe();
        assertEquals(6_000_000_000L, port.sent(A));

        ItemOutput perTick = new ItemOutput(A, 2_000_000_000);
        assertEquals(
            4_000_000_000L,
            perTick.copy(2)
                .getRequiredAmount(CONTEXT));
    }

    @Test
    void theFirstPortInTheMachineFillsFirst() {
        PlainPort plain = new PlainPort(IModularPort.Direction.OUTPUT, new ItemStack[1]);
        MePort me = new MePort();
        List<IModularPort> ports = Arrays.asList(plain, me);

        assertTrue(finished(recipe(new ItemOutput(A, 100)), ports).tryOutput(ports, CONTEXT));
        me.transferToMe();
        assertEquals(64, plain.getStackInSlot(0).stackSize);
        assertEquals(36, me.sent(A));
    }

    @Test
    void aBlockedMePortIsPassedOver() {
        MePort me = new MePort();
        me.free = 0;
        me.takeItems(new ItemStack(B), 1);
        me.transferToMe();
        PlainPort plain = new PlainPort(IModularPort.Direction.OUTPUT, new ItemStack[1]);
        List<IModularPort> ports = Arrays.asList(me, plain);

        assertNotNull(recipe(new ItemOutput(A, 65)).checkOutputCapacity(ports));
        assertTrue(finished(recipe(new ItemOutput(A, 64)), ports).tryOutput(ports, CONTEXT));
        assertEquals(64, plain.getStackInSlot(0).stackSize);
        assertEquals(0, me.inSlots());
    }

    @Test
    void stacksThatDifferInNbtAreSentApart() {
        MePort port = new MePort();
        ItemStack named = new ItemStack(A, 1);
        named.setTagCompound(new NBTTagCompound());
        named.getTagCompound()
            .setInteger("v", 1);
        port.takeItems(new ItemStack(A, 1), 100);
        port.takeItems(named, 200);
        port.takeItems(new ItemStack(A, 1), 1);
        port.transferToMe();

        assertEquals(Arrays.asList(101L, 200L), port.amounts);
        assertEquals(
            1,
            port.kinds.get(1)
                .getTagCompound()
                .getInteger("v"));
    }

    @Test
    void aBrokenPortDropsWholeStacksUpToALimit() {
        Item tool = new Item().setMaxStackSize(1);
        MePort port = new MePort();
        port.takeItems(new ItemStack(tool), 2);
        port.takeItems(new ItemStack(A), 1_000_000);

        List<ItemStack> first = port.takeForDrop(4);
        assertEquals(4, first.size());
        assertEquals(1, first.get(0).stackSize);
        assertEquals(1, first.get(1).stackSize);
        assertEquals(64, first.get(2).stackSize);

        port.transferToMe();
        assertEquals(1_000_000 - 128, port.sent(A), "the rest is still in the port");
        assertFalse(port.kinds.isEmpty());
    }
}
