package chlorine.diymultiblock.client.nei;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.common.tile.StubStructureEntry;

class NeiGroupTitleTest {

    private static IStructureEntry machine(String name, String displayName, String... groups) {
        return new StubStructureEntry(name, Collections.emptyMap()) {

            @Override
            public String getDisplayName() {
                return displayName;
            }

            @Override
            public List<String> getRecipeGroup() {
                return Arrays.asList(groups);
            }
        };
    }

    @Test
    void theOnlyMachineOfAGroupNamesIt() {
        assertEquals(
            "Ore Press",
            NeiGroupTitle.of(
                "press",
                Arrays.asList(machine("Other", "Other", "other"), machine("OrePress", "Ore Press", "press"))));
    }

    @Test
    void amongSeveralMachinesTheOneNamedLikeTheGroupNamesIt() {
        assertEquals(
            "Tall Smelter",
            NeiGroupTitle.of(
                "TallSmelter",
                Arrays.asList(
                    machine("MySmelter", "My Smelter", "TallSmelter"),
                    machine("TallSmelter", "Tall Smelter", "TallSmelter"))));
    }

    @Test
    void aGroupSharedByOtherMachinesKeepsItsOwnName() {
        assertEquals(
            "default",
            NeiGroupTitle.of("default", Arrays.asList(machine("A", "Machine A"), machine("B", "Machine B"))));
    }

    @Test
    void aGroupNoMachineRunsOrWithoutADisplayNameKeepsItsOwnName() {
        assertEquals("press", NeiGroupTitle.of("press", Collections.emptyList()));
        assertEquals("press", NeiGroupTitle.of("press", Arrays.asList(null, machine("P", null, "press"))));
    }
}
