package chlorine.diymultiblock.common.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Collections;
import java.util.List;

import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.modular.IPortType;
import chlorine.diymultiblock.api.recipe.core.ModularRecipe;
import chlorine.diymultiblock.api.recipe.expression.ConstantExpression;
import chlorine.diymultiblock.api.recipe.io.ItemInput;
import chlorine.diymultiblock.api.recipe.io.ItemOutput;
import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.core.StructureEntryBuilder;
import chlorine.diymultiblock.testsupport.TunableMachine;

/**
 * A recipe starts with the largest batch its inputs allow, however large batchMax is written, and
 * an amount times a batch that runs past a long is not taken for "enough".
 */
class BatchStartTest {

    private static final Item A = new Item();
    private static final Item B = new Item();
    private static final List<IModularPort> NONE = Collections.emptyList();

    private static class ItemPort extends InventoryBasic implements IModularPort {

        ItemPort(ItemStack... stacks) {
            super("port", false, stacks.length);
            for (int i = 0; i < stacks.length; i++) setInventorySlotContents(i, stacks[i]);
        }

        @Override
        public Type getPortType() {
            return Type.ITEM;
        }

        @Override
        public Direction getPortDirection() {
            return IPortType.Direction.INPUT;
        }

        @Override
        public int getTier() {
            return 0;
        }

        @Override
        public void setTier(int tier) {}
    }

    private static final class OutputPort extends ItemPort {

        OutputPort(int slots) {
            super(new ItemStack[slots]);
        }

        @Override
        public Direction getPortDirection() {
            return IPortType.Direction.OUTPUT;
        }
    }

    private static ModularRecipe oneA() {
        return ModularRecipe.builder()
            .registryName("batch")
            .recipeGroup("test")
            .name("batch")
            .duration(1)
            .addInput(new ItemInput(A, 1))
            .build();
    }

    private static int startedBatch(int stock) {
        TunableMachine machine = new TunableMachine();
        machine.batch = 1;
        machine.maxBatch = 2_000_000_000;
        ProcessAgent agent = new ProcessAgent(machine);
        List<IModularPort> ports = Collections.singletonList(new ItemPort(new ItemStack(A, stock)));
        assertTrue(agent.startRecipe(oneA(), ports, NONE, machine.context()));
        return agent.getBatchSize();
    }

    @Test
    void aHugeBatchMaxStartsWithWhatTheInputsAllow() {
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            assertEquals(1, startedBatch(1));
            assertEquals(37, startedBatch(37));
        });
    }

    /**
     * TC5 reported one cobblestone a run under a batchMax of two billion. With an output port in the way the whole
     * batch is still drawn at the start and paid out at the end.
     */
    @Test
    void aBatchDrawsEveryInputAndPaysOutEveryOutput() {
        TunableMachine machine = new TunableMachine();
        machine.maxBatch = 2_000_000_000;
        ProcessAgent agent = new ProcessAgent(machine);
        ItemPort input = new ItemPort(new ItemStack(A, 3));
        OutputPort output = new OutputPort(2);
        List<IModularPort> inputs = Collections.singletonList(input);
        List<IModularPort> outputs = Collections.singletonList(output);
        ModularRecipe recipe = ModularRecipe.builder()
            .registryName("batch")
            .recipeGroup("test")
            .name("batch")
            .duration(1)
            .addInput(new ItemInput(A, 1))
            .addOutput(new ItemOutput(B, 1))
            .build();

        assertTrue(agent.startRecipe(recipe, inputs, outputs, machine.context()));
        assertEquals(3, agent.getBatchSize());
        assertNull(input.getStackInSlot(0), "all three drawn at the start");

        agent.tick(inputs, outputs, machine.context());
        assertTrue(agent.tryOutput(outputs, machine.context()));
        assertEquals(3, output.getStackInSlot(0).stackSize);
    }

    @Test
    void anAmountTimesTheBatchPastALongIsNotEnough() {
        ItemInput huge = new ItemInput(A, 1);
        JsonObject json = new JsonObject();
        json.addProperty("amount", String.valueOf(Long.MAX_VALUE / 2 + 1));
        huge.read(json);
        TunableMachine machine = new TunableMachine();
        List<IModularPort> ports = Collections.singletonList(new ItemPort(new ItemStack(A, 1)));

        assertFalse(huge.process(ports, 2, true, machine.context()));
    }

    @Test
    void aNegativeItemCountAsksForNothing() {
        ItemInput negative = new ItemInput(A, 1);
        JsonObject json = new JsonObject();
        json.addProperty("amount", "-5");
        negative.read(json);

        assertEquals(0, negative.getRequiredAmount(new TunableMachine().context()));
    }

    @Test
    void anExpressionBatchIsHeldInsideTheIntRange() {
        assertEquals(Integer.MAX_VALUE, batchMaxOf(Double.POSITIVE_INFINITY));
        assertEquals(Integer.MAX_VALUE, batchMaxOf(3e9));
        assertEquals(1, batchMaxOf(Double.NaN));
        assertEquals(37, batchMaxOf(37.2));
    }

    private static int batchMaxOf(double value) {
        IStructureEntry entry = new StructureEntryBuilder().setName("test")
            .setBatchMax(new ConstantExpression(value))
            .build();
        return entry.evaluateBatchMax(null);
    }
}
