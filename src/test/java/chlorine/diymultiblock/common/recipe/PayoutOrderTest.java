package chlorine.diymultiblock.common.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.recipe.core.IModularRecipe;
import chlorine.diymultiblock.api.recipe.core.ModularRecipe;
import chlorine.diymultiblock.api.recipe.decorator.RecipeDecorator;
import chlorine.diymultiblock.api.recipe.io.BlockOutput;
import chlorine.diymultiblock.api.recipe.io.EnergyOutput;
import chlorine.diymultiblock.api.recipe.io.IRecipeOutput;

/**
 * The room for the outputs is checked before anything lands. What harvest_block collects used to go in between and
 * could take that room, and the output it was checked for was lost.
 */
class PayoutOrderTest {

    private static final List<IModularPort> NO_PORTS = Collections.emptyList();

    private final List<String> order = new ArrayList<>();

    private final class ToPort extends EnergyOutput {

        ToPort() {
            super(0, false);
        }

        @Override
        public boolean checkCapacity(List<IModularPort> ports, int multiplier, ConditionContext context) {
            return true;
        }

        @Override
        public void apply(List<IModularPort> ports, int multiplier, ConditionContext context) {
            order.add("port");
        }

        @Override
        public IRecipeOutput copy(int multiplier) {
            return new ToPort();
        }
    }

    private final class ToWorld extends BlockOutput {

        ToWorld() {
            super('F', "minecraft:stone", null, 1);
        }

        @Override
        public boolean checkCapacity(List<IModularPort> ports, int multiplier, ConditionContext context) {
            return true;
        }

        @Override
        public void apply(List<IModularPort> ports, int multiplier, ConditionContext context) {
            order.add("block");
        }

        @Override
        public IRecipeOutput copy(int multiplier) {
            return new ToWorld();
        }
    }

    @Test
    void thePortsAreFilledBeforeTheOverwrittenBlocksAreCollected() {
        IModularRecipe recipe = new RecipeDecorator(
            ModularRecipe.builder()
                .registryName("test")
                .recipeGroup("test")
                .name("test")
                .duration(1)
                .addOutput(new ToWorld())
                .addOutput(new ToPort())
                .build()) {

            @Override
            public void beforeOutputsApplied(List<IModularPort> outputPorts, ConditionContext context) {
                order.add("collect");
            }
        };
        ProcessAgent agent = new ProcessAgent(null);
        ConditionContext context = new ConditionContext(null, 0, 0, 0);

        assertTrue(agent.startRecipe(recipe, NO_PORTS, NO_PORTS, context));
        assertEquals(ProcessAgent.TickResult.READY_OUTPUT, agent.tick(NO_PORTS, NO_PORTS, context));
        assertTrue(agent.tryOutput(NO_PORTS, context));

        assertEquals("[port, collect, block]", order.toString());
    }
}
