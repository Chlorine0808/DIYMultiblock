package chlorine.diymultiblock.common.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.modular.IPortType;
import chlorine.diymultiblock.api.recipe.core.ModularRecipe;
import chlorine.diymultiblock.api.recipe.error.ErrorReason;
import chlorine.diymultiblock.api.recipe.io.EnergyInput;
import chlorine.diymultiblock.api.recipe.io.ItemInput;
import chlorine.diymultiblock.api.structure.core.ConditionPolicy;
import chlorine.diymultiblock.common.recipe.ProcessAgent.TickResult;
import chlorine.diymultiblock.core.energy.IDMBEnergySource;
import chlorine.diymultiblock.testsupport.TunableMachine;

/**
 * 毎 tick 払う資源が稼働中に尽きたとき、`conditionPolicy: abort` のレシピは破棄し、`pause` は待つ。
 *
 * 破棄したレシピは材料を返さないので、最初の tick を払えないまま開始すると、
 * 材料を消費しては破棄することを繰り返す。それを開始時に断ることもここで見る。
 */
@DisplayName("毎 tick 払う資源が尽きたときの conditionPolicy")
class PerTickShortageAbortTest {

    private static final Item MATERIAL = new Item();
    private static final Item FUEL = new Item();
    private static final List<IModularPort> NONE = Collections.emptyList();

    private final TunableMachine machine = new TunableMachine();
    private final ProcessAgent agent = new ProcessAgent(machine);
    private final int[] stored = { 0 };
    private final IModularPort energy = energyPort(stored);

    private static IModularPort energyPort(int[] stored) {
        return (IModularPort) Proxy.newProxyInstance(
            PerTickShortageAbortTest.class.getClassLoader(),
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
    }

    private static final class ItemPort extends InventoryBasic implements IModularPort {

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

        int count(int slot) {
            ItemStack stack = getStackInSlot(slot);
            return stack == null ? 0 : stack.stackSize;
        }
    }

    private static ModularRecipe.Builder recipe(ConditionPolicy policy) {
        return ModularRecipe.builder()
            .registryName("shortage")
            .recipeGroup("test")
            .name("shortage")
            .duration(100)
            .conditionPolicy(policy);
    }

    private static ItemInput perTick(ItemInput input) {
        input.setInterval(1);
        return input;
    }

    private boolean start(ModularRecipe recipe, List<IModularPort> ports) {
        return agent.startRecipe(recipe, ports, NONE, machine.context());
    }

    private TickResult tick(List<IModularPort> ports) {
        return agent.tick(ports, NONE, machine.context());
    }

    @Test
    @DisplayName("abort は破棄し、何が足りなかったかを返す")
    void abortDropsTheRun() {
        stored[0] = 150;
        List<IModularPort> ports = Arrays.asList(energy);
        assertTrue(
            start(
                recipe(ConditionPolicy.ABORT).addInput(new EnergyInput(100))
                    .build(),
                ports));

        assertEquals(TickResult.CONTINUE, tick(ports));
        assertEquals(TickResult.NO_ENERGY, tick(ports));

        assertFalse(agent.isRunning());
        assertFalse(agent.isWaitingForOutput(), "破棄したレシピは出力を渡さない");
        assertEquals(50, stored[0], "払えなかった tick の分は引かない");
    }

    @Test
    @DisplayName("pause は待ち、戻れば続きから進む")
    void pauseWaits() {
        stored[0] = 100;
        List<IModularPort> ports = Arrays.asList(energy);
        start(
            recipe(ConditionPolicy.PAUSE).addInput(new EnergyInput(100))
                .build(),
            ports);
        tick(ports);

        assertEquals(TickResult.NO_ENERGY, tick(ports));
        assertTrue(agent.isRunning());

        stored[0] = 100;
        assertEquals(TickResult.CONTINUE, tick(ports));
        assertEquals(2, agent.getProgress());
    }

    @Test
    @DisplayName("1 つでも足りなければ、足りている資源も引かずに破棄する")
    void nothingIsDrawnOnTheTickThatFails() {
        stored[0] = 1000;
        ItemPort items = new ItemPort(new ItemStack(FUEL, 1));
        List<IModularPort> ports = Arrays.asList(energy, items);
        start(
            recipe(ConditionPolicy.ABORT).addInput(new EnergyInput(100))
                .addInput(perTick(new ItemInput(FUEL, 1)))
                .build(),
            ports);
        tick(ports);
        assertEquals(900, stored[0]);

        assertEquals(TickResult.NO_INPUT, tick(ports));

        assertFalse(agent.isRunning());
        assertEquals(900, stored[0]);
    }

    @Test
    @DisplayName("同じポートを分け合う入力は、合わせて足りなければ破棄する")
    void inputsSharingAPortAbortTogether() {
        stored[0] = 200;
        List<IModularPort> ports = Arrays.asList(energy);
        start(
            recipe(ConditionPolicy.ABORT).addInput(new EnergyInput(60))
                .addInput(new EnergyInput(60))
                .build(),
            ports);
        tick(ports);

        assertEquals(TickResult.NO_ENERGY, tick(ports), "80 残っていて、どちらか片方なら払える");
        assertFalse(agent.isRunning());
        assertEquals(80, stored[0]);
    }

    @Test
    @DisplayName("消費しない入力が無くなっても待つ。払う資源も尽きていれば、書いた順によらず破棄する")
    void onlyWhatIsPaidAborts() {
        stored[0] = 200;
        ItemInput catalyst = perTick(new ItemInput(FUEL, 1));
        catalyst.setConsume(false);
        ItemPort items = new ItemPort(new ItemStack(FUEL, 1));
        List<IModularPort> ports = Arrays.asList(energy, items);
        start(
            recipe(ConditionPolicy.ABORT).addInput(catalyst)
                .addInput(new EnergyInput(100))
                .build(),
            ports);
        tick(ports);

        items.setInventorySlotContents(0, null);
        assertEquals(TickResult.NO_INPUT, tick(ports));
        assertTrue(agent.isRunning());

        stored[0] = 0;
        assertEquals(TickResult.NO_ENERGY, tick(ports));
        assertFalse(agent.isRunning());
    }

    @Test
    @DisplayName("速い機械は、最初の tick の全部を払えなければ abort のレシピを開始しない")
    void aFastMachineDoesNotEatInputsItCannotRunOn() {
        machine.speed = 3;
        stored[0] = 200;
        ItemPort items = new ItemPort(new ItemStack(MATERIAL, 5));
        List<IModularPort> ports = Arrays.asList(energy, items);
        ModularRecipe recipe = recipe(ConditionPolicy.ABORT).addInput(new ItemInput(MATERIAL, 1))
            .addInput(new EnergyInput(100))
            .build();

        assertFalse(start(recipe, ports), "300 要るのに 200 しか無い");
        assertEquals(5, items.count(0));
        assertEquals(ErrorReason.NO_ENERGY, agent.diagnoseStartShortfall(recipe, ports, machine.context()));

        stored[0] = 300;
        assertTrue(start(recipe, ports));
        assertEquals(TickResult.CONTINUE, tick(ports));
        assertEquals(0, stored[0]);
    }

    @Test
    @DisplayName("開始時に 1 回だけ払う分を引いた残りで、最初の tick を払えなければ開始しない")
    void theStartCostIsNotCountedAgainForTheFirstTick() {
        stored[0] = 1000;
        ItemPort items = new ItemPort(new ItemStack(MATERIAL, 5));
        List<IModularPort> ports = Arrays.asList(energy, items);
        ModularRecipe recipe = recipe(ConditionPolicy.ABORT).addInput(new ItemInput(MATERIAL, 1))
            .addInput(new EnergyInput(1000, false))
            .addInput(new EnergyInput(100))
            .build();

        assertFalse(start(recipe, ports), "1000 払うと、最初の tick の 100 が残らない");
        assertEquals(5, items.count(0));
        assertEquals(1000, stored[0]);

        stored[0] = 1100;
        assertTrue(start(recipe, ports));
        assertEquals(TickResult.CONTINUE, tick(ports));
        assertEquals(0, stored[0]);
    }

    @Test
    @DisplayName("pause のレシピは今までどおり、1 回分あれば開始する")
    void aPausingRecipeStillStartsOnOneInterval() {
        machine.speed = 3;
        stored[0] = 200;
        List<IModularPort> ports = Arrays.asList(energy);

        assertTrue(
            start(
                recipe(ConditionPolicy.PAUSE).addInput(new EnergyInput(100))
                    .build(),
                ports));
        assertEquals(TickResult.NO_ENERGY, tick(ports));
        assertTrue(agent.isRunning());
    }

    @Test
    @DisplayName("バッチは、最初の tick を払える大きさまで小さくする")
    void theBatchShrinksToWhatTheFirstTickCanPay() {
        machine.speed = 2;
        machine.maxBatch = 4;
        stored[0] = 500;
        List<IModularPort> ports = Arrays.asList(energy);

        assertTrue(
            start(
                recipe(ConditionPolicy.ABORT).addInput(new EnergyInput(100))
                    .build(),
                ports));

        assertEquals(2, agent.getBatchSize(), "2 倍速なので 1 個につき 200");
        assertEquals(TickResult.CONTINUE, tick(ports));
        assertEquals(100, stored[0]);
    }
}
