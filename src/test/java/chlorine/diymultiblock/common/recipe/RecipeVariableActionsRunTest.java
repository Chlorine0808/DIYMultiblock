package chlorine.diymultiblock.common.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.recipe.core.IModularRecipe;
import chlorine.diymultiblock.api.recipe.core.ModularRecipe;
import chlorine.diymultiblock.api.recipe.decorator.ChanceRecipeDecorator;
import chlorine.diymultiblock.api.recipe.expression.ConstantExpression;
import chlorine.diymultiblock.api.recipe.expression.ExpressionParser;
import chlorine.diymultiblock.api.recipe.parser.RecipeParserRegistry;
import chlorine.diymultiblock.testsupport.TunableMachine;

/** When {@code onStart} and {@code onComplete} run. See the machine-variables spec §3.7 and §3.8. */
@DisplayName("onStart / onComplete の実行")
public class RecipeVariableActionsRunTest {

    private static final String GROUP = "recipe-variable-actions";
    private static final List<IModularPort> NO_PORTS = Collections.emptyList();

    private TunableMachine machine;

    @BeforeEach
    public void setUp() {
        machine = new TunableMachine();
        Map<String, Double> declared = new LinkedHashMap<>();
        declared.put("heat", 0.0);
        declared.put("runs", 0.0);
        declared.put("t", 0.0);
        machine.variables.reconcile(declared);
    }

    @AfterEach
    public void tearDown() {
        RecipeLoader.getInstance()
            .clearGroup(GROUP);
    }

    private IModularRecipe recipe(String condition, String onStart, String onComplete) {
        ModularRecipe.Builder builder = ModularRecipe.builder()
            .registryName(GROUP + ":run")
            .recipeGroup(GROUP)
            .duration(1);
        if (condition != null) builder.addCondition(ExpressionParser.parseCondition(condition));
        if (onStart != null) RecipeParserRegistry.parse(builder, "onStart", new JsonParser().parse(onStart));
        if (onComplete != null) RecipeParserRegistry.parse(builder, "onComplete", new JsonParser().parse(onComplete));
        return builder.build();
    }

    private void finish(ProcessAgent agent) {
        agent.tick(NO_PORTS, NO_PORTS, machine.context());
        assertTrue(agent.isWaitingForOutput(), "前提: 1 tick で完成すること");
        assertTrue(agent.tryOutput(NO_PORTS, machine.context()), "前提: 払い出しが済むこと");
    }

    @Test
    @DisplayName("開始時の条件は onStart の前の値を見る")
    public void conditionSeesValueBeforeOnStart() {
        IModularRecipe r = recipe("var('heat') == 0", "\"var('heat') += 10\"", null);
        assertTrue(new ProcessAgent(machine).startRecipe(r, NO_PORTS, NO_PORTS, machine.context()));
        assertEquals(10, machine.variables.get("heat"));
    }

    @Test
    @DisplayName("onComplete は払い出しの後に 1 回だけ走る")
    public void completeRunsOnceAfterPayout() {
        IModularRecipe r = recipe(null, null, "\"var('runs') += 1\"");
        ProcessAgent agent = new ProcessAgent(machine);
        agent.startRecipe(r, NO_PORTS, NO_PORTS, machine.context());
        assertEquals(0, machine.variables.get("runs"), "開始時に走った");
        finish(agent);
        agent.tryOutput(NO_PORTS, machine.context());
        assertEquals(1, machine.variables.get("runs"));
    }

    @Test
    @DisplayName("バッチ n では n 回走る")
    public void batchRunsEachItem() {
        machine.batch = 3;
        IModularRecipe r = recipe(null, "\"var('heat') += 1\"", "\"var('runs') += 1\"");
        ProcessAgent agent = new ProcessAgent(machine);
        assertTrue(agent.startRecipe(r, NO_PORTS, NO_PORTS, machine.context()));
        assertEquals(3, machine.variables.get("heat"));
        finish(agent);
        assertEquals(3, machine.variables.get("runs"));
    }

    @Test
    @DisplayName("成功抽選に外れても onComplete は走る")
    public void lostDrawStillCompletes() {
        IModularRecipe r = new ChanceRecipeDecorator(
            recipe(null, null, "\"var('runs') += 1\""),
            new ConstantExpression(0));
        ProcessAgent agent = new ProcessAgent(machine);
        agent.startRecipe(r, NO_PORTS, NO_PORTS, machine.context());
        finish(agent);
        assertEquals(1, machine.variables.get("runs"));
    }

    @Test
    @DisplayName("abort した回では onComplete は走らない")
    public void abortSkipsComplete() {
        IModularRecipe r = recipe(null, null, "\"var('runs') += 1\"");
        ProcessAgent agent = new ProcessAgent(machine);
        agent.startRecipe(r, NO_PORTS, NO_PORTS, machine.context());
        agent.abort();
        assertEquals(0, machine.variables.get("runs"));
    }

    @Test
    @DisplayName("onComplete の右辺は開始時の性能を読む")
    public void completeReadsStartedPerformance() {
        IModularRecipe r = recipe(null, null, "\"var('t') = tier\"");
        ProcessAgent agent = new ProcessAgent(machine);
        machine.tier = 1;
        agent.startRecipe(r, NO_PORTS, NO_PORTS, machine.context());
        machine.tier = 5;
        finish(agent);
        assertEquals(1, machine.variables.get("t"));
    }
}
