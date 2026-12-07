package chlorine.diymultiblock.api.structure.io;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.condition.Conditions;
import chlorine.diymultiblock.common.dump.LoadErrorEntry;
import chlorine.diymultiblock.json.ParsingContext;
import chlorine.diymultiblock.structure.StructureErrorCollector;
import chlorine.diymultiblock.structure.StructureException;

/**
 * A structure condition that cannot be read is still dropped, and now also reaches the
 * structure error list, which feeds errors.txt, load_errors.json and the reload chat.
 */
class MachineConditionsErrorReportTest {

    @BeforeAll
    static void registerConditions() {
        Conditions.registerDefaults();
    }

    @BeforeEach
    void start() {
        StructureErrorCollector.getInstance()
            .clear();
        ParsingContext.setCurrentFileName("broken.json");
    }

    @AfterEach
    void finish() {
        StructureErrorCollector.getInstance()
            .clear();
        ParsingContext.clear();
    }

    @Test
    void eachUnreadableConditionIsCollected() {
        MachineConditionsParser.parse(
            new JsonParser()
                .parse("[ { \"weather\": \"RAIN\" }, { \"nonsense\": 1 }, { \"expression\": \"1 +\" }, 7 ]"),
            "my_machine");

        List<StructureException> errors = StructureErrorCollector.getInstance()
            .getErrors();
        assertEquals(3, errors.size());
        LoadErrorEntry entry = LoadErrorEntry
            .fromStructureException(LoadErrorEntry.KIND_STRUCTURE, "structures", errors.get(0));
        assertEquals("structures/broken.json", entry.file);
        assertEquals("my_machine", entry.object);
        assertEquals("conditions", entry.key);
    }

    @Test
    void readableConditionsCollectNothing() {
        MachineConditionsParser.parse(new JsonParser().parse("{ \"weather\": \"RAIN\" }"), "my_machine");

        assertEquals(
            0,
            StructureErrorCollector.getInstance()
                .getErrorCount());
    }
}
