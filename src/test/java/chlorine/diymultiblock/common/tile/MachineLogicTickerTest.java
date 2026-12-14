package chlorine.diymultiblock.common.tile;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Collections;
import java.util.function.Supplier;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.structure.core.MachineLogic;
import chlorine.diymultiblock.testsupport.TunableMachine;

/** {@code periodic} runs every {@code interval} ticks while formed. See the machine-variables spec §3.7. */
@DisplayName("periodic の周期")
public class MachineLogicTickerTest {

    private final TunableMachine machine = new TunableMachine();
    private int contextsBuilt = 0;
    private final Supplier<ConditionContext> context = () -> {
        contextsBuilt++;
        return machine.context();
    };

    private static MachineLogic logic(String json) {
        return MachineLogic.fromJson(
            new JsonParser().parse(json)
                .getAsJsonObject(),
            m -> {});
    }

    @Test
    @DisplayName("interval ごとに 1 回．entry ごとに別の周期")
    public void runsEachEntryOnItsOwnInterval() {
        machine.variables.reconcile(java.util.Map.of("a", 0.0, "b", 0.0));
        MachineLogic logic = logic(
            "{ \"periodic\": [ { \"interval\": 4, \"actions\": \"var('a') += 1\" },"
                + " { \"interval\": 6, \"actions\": \"var('b') += 1\" } ] }");
        MachineLogicTicker ticker = new MachineLogicTicker();

        for (int i = 0; i < 12; i++) ticker.tick(logic, context, Collections.emptyList());

        assertEquals(3, machine.variables.get("a"));
        assertEquals(2, machine.variables.get("b"));
    }

    @Test
    @DisplayName("期日でない tick は文脈を作らない")
    public void buildsNoContextWhenNothingIsDue() {
        machine.variables.reconcile(Collections.singletonMap("a", 0.0));
        MachineLogicTicker ticker = new MachineLogicTicker();
        MachineLogic logic = logic("{ \"periodic\": [ { \"interval\": 20, \"actions\": \"var('a') += 1\" } ] }");

        for (int i = 0; i < 19; i++) ticker.tick(logic, context, Collections.emptyList());
        assertEquals(0, contextsBuilt);
        ticker.tick(logic, context, Collections.emptyList());
        assertEquals(1, contextsBuilt);
    }

    @Test
    @DisplayName("ロジックの無い構造は何もしない")
    public void noLogicIsFree() {
        MachineLogicTicker ticker = new MachineLogicTicker();
        for (int i = 0; i < 40; i++) ticker.tick(MachineLogic.NONE, context, Collections.emptyList());
        assertEquals(0, contextsBuilt);
    }
}
