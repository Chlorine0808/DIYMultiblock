package chlorine.diymultiblock.common.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.modular.IPortType;
import chlorine.diymultiblock.api.recipe.core.ModularRecipe;
import chlorine.diymultiblock.api.recipe.io.EnergyInput;
import chlorine.diymultiblock.api.recipe.io.ItemInput;
import chlorine.diymultiblock.api.recipe.io.ItemOutput;
import chlorine.diymultiblock.core.energy.IDMBEnergySource;

/**
 * Inputs, or outputs, that want the same port are checked together. Checked one by one, two outputs
 * both found the one free slot and the second was lost, and two inputs both found the one item.
 */
class ContendedPortsTest {

    private static final Item A = new Item();
    private static final Item B = new Item();
    private static final ConditionContext CONTEXT = new ConditionContext(null, 0, 0, 0);
    private static final List<IModularPort> NONE = Collections.emptyList();

    private static final class ItemPort extends InventoryBasic implements IModularPort {

        private final Direction direction;

        ItemPort(Direction direction, ItemStack... stacks) {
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

    private static ItemPort in(ItemStack... stacks) {
        return new ItemPort(IPortType.Direction.INPUT, stacks);
    }

    private static ItemPort out(ItemStack... stacks) {
        return new ItemPort(IPortType.Direction.OUTPUT, stacks);
    }

    private static ModularRecipe.Builder recipe() {
        return ModularRecipe.builder()
            .registryName("contended")
            .recipeGroup("test")
            .name("contended")
            .duration(1);
    }

    private static int count(IInventory port, Item item) {
        int total = 0;
        for (int i = 0; i < port.getSizeInventory(); i++) {
            ItemStack stack = port.getStackInSlot(i);
            if (stack != null && stack.getItem() == item) total += stack.stackSize;
        }
        return total;
    }

    @Test
    void outputsWaitUntilAllOfThemFit() {
        ModularRecipe twoOutputs = recipe().addOutput(new ItemOutput(A, 1))
            .addOutput(new ItemOutput(B, 1))
            .build();
        ItemPort port = out(null, new ItemStack(A, 64), new ItemStack(A, 64));
        List<IModularPort> ports = Collections.singletonList(port);
        ProcessAgent agent = new ProcessAgent(null);
        assertTrue(agent.startRecipe(twoOutputs, NONE, ports, CONTEXT));
        agent.tick(NONE, ports, CONTEXT);

        assertFalse(agent.tryOutput(ports, CONTEXT), "one free slot cannot take both");
        assertNull(port.getStackInSlot(0), "and nothing is paid out in part");

        port.setInventorySlotContents(1, null);
        assertTrue(agent.tryOutput(ports, CONTEXT));
        assertEquals(1, count(port, B));
    }

    @Test
    void aRecipeDoesNotStartWithoutRoomForAllItsOutputs() {
        ModularRecipe twoOutputs = recipe().addOutput(new ItemOutput(A, 1))
            .addOutput(new ItemOutput(B, 1))
            .build();

        assertEquals(
            IPortType.Type.ITEM,
            twoOutputs.checkOutputCapacity(Collections.singletonList(out((ItemStack) null))));
        assertNull(twoOutputs.checkOutputCapacity(Collections.singletonList(out(null, null))));
    }

    @Test
    void outputsOfOneItemShareAStack() {
        ModularRecipe twice = recipe().addOutput(new ItemOutput(A, 1))
            .addOutput(new ItemOutput(A, 1))
            .build();

        assertNull(twice.checkOutputCapacity(Collections.singletonList(out(new ItemStack(A, 62)))));
        assertNotNull(twice.checkOutputCapacity(Collections.singletonList(out(new ItemStack(A, 63)))));
    }

    /** A port that is a plain inventory has no slot past its last one. */
    @Test
    void aFullPlainInventoryHasNoRoom() {
        assertFalse(
            new ItemOutput(A, 1).checkCapacity(Collections.singletonList(out(new ItemStack(B, 64))), 1, CONTEXT));
    }

    @Test
    void oneItemDoesNotServeTwoInputs() {
        ModularRecipe twoInputs = recipe().addInput(new ItemInput(A, 1))
            .addInput(new ItemInput(A, 1))
            .build();

        assertFalse(twoInputs.matchesInput(Collections.singletonList(in(new ItemStack(A, 1)))));
        assertFalse(
            new ProcessAgent(null)
                .startRecipe(twoInputs, Collections.singletonList(in(new ItemStack(A, 1))), NONE, CONTEXT));
        assertTrue(twoInputs.matchesInput(Collections.singletonList(in(new ItemStack(A, 2)))));
    }

    @Test
    void theInputThatAcceptsAnythingLeavesTheOneAnotherNeeds() {
        ModularRecipe anyThenOne = recipe().addInput(new ItemInput(A, 1, OreDictionary.WILDCARD_VALUE))
            .addInput(new ItemInput(A, 1, 1))
            .build();
        ItemPort port = in(new ItemStack(A, 1, 1), new ItemStack(A, 1, 2));
        List<IModularPort> ports = Collections.singletonList(port);

        assertTrue(anyThenOne.matchesInput(ports));
        assertTrue(new ProcessAgent(null).startRecipe(anyThenOne, ports, NONE, CONTEXT));
        assertEquals(0, count(port, A));
    }

    @Test
    void anInputThatIsNotConsumedStillSharesItsItem() {
        ItemInput kept = new ItemInput(A, 1);
        kept.setConsume(false);
        ModularRecipe recipe = recipe().addInput(kept)
            .addInput(new ItemInput(A, 1))
            .build();

        assertTrue(recipe.matchesInput(Collections.singletonList(in(new ItemStack(A, 1)))));
    }

    @Test
    void aTickDrawsNothingWhenItsInputsDoNotAllFit() {
        ModularRecipe hungry = recipe().duration(10)
            .addInput(new EnergyInput(60, true))
            .addInput(new EnergyInput(60, true))
            .build();
        int[] stored = { 200 };
        IModularPort energy = (IModularPort) Proxy.newProxyInstance(
            getClass().getClassLoader(),
            new Class<?>[] { IModularPort.class, IDMBEnergySource.class },
            (proxy, method, args) -> switch (method.getName()) {
            case "getPortType" -> IPortType.Type.ENERGY;
            case "getPortDirection" -> IPortType.Direction.INPUT;
            case "getAssignedIndex" -> -1;
            case "getEnergyStored" -> stored[0];
            case "extractEnergy" -> {
            stored[0] -= (Integer) args[1];
            yield args[1];
            }
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> proxy == args[0];
            default -> null;
            });
        List<IModularPort> ports = Arrays.asList(energy);
        ProcessAgent agent = new ProcessAgent(null);
        assertTrue(agent.startRecipe(hungry, ports, NONE, CONTEXT));

        assertEquals(ProcessAgent.TickResult.CONTINUE, agent.tick(ports, NONE, CONTEXT));
        assertEquals(80, stored[0]);
        assertEquals(ProcessAgent.TickResult.NO_ENERGY, agent.tick(ports, NONE, CONTEXT));
        assertEquals(80, stored[0]);
    }
}
