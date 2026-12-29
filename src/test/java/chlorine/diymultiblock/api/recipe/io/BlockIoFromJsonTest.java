package chlorine.diymultiblock.api.recipe.io;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.function.Consumer;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.recipe.expression.StubMachineContext;
import chlorine.diymultiblock.api.recipe.parser.InputNBTRegistry;
import chlorine.diymultiblock.api.recipe.parser.OutputNBTRegistry;

/**
 * Block (symbol) inputs and outputs read the same keys as the other kinds. Their fromJson read the amount with
 * getAsInt and skipped read(), so an expression amount dropped the recipe and index, perTick and nbtMatch were
 * lost (run/docs_audit_2026-12-07.md DC4, DC6, DC7).
 */
class BlockIoFromJsonTest {

    private static JsonObject json(String text) {
        return new JsonParser().parse(text)
            .getAsJsonObject();
    }

    @Test
    void inputAmountMayBeAnExpression() {
        BlockInput input = BlockInput.fromJson(json("{ \"symbol\": \"O\", \"amount\": \"2 * tier\" }"));

        assertEquals(6, input.getRequiredAmount(StubMachineContext.withMachine()));
    }

    @Test
    void outputAmountMayBeAnExpression() {
        BlockOutput output = BlockOutput
            .fromJson(json("{ \"symbol\": \"O\", \"block\": \"minecraft:stone\", \"amount\": \"2 * tier\" }"));

        assertEquals(6, output.getRequiredAmount(StubMachineContext.withMachine()));
    }

    @Test
    void outputReadsIndexAndPerTick() {
        BlockOutput output = BlockOutput
            .fromJson(json("{ \"symbol\": \"O\", \"block\": \"minecraft:stone\", \"index\": 2, \"perTick\": true }"));

        assertEquals(2, output.getIndex());
        assertEquals(1, output.getInterval());
    }

    @Test
    void theRunningCopyKeepsIndex() {
        BlockInput input = BlockInput.fromJson(json("{ \"symbol\": \"O\", \"index\": 2, \"perTick\": true }"));
        BlockOutput output = BlockOutput
            .fromJson(json("{ \"symbol\": \"O\", \"block\": \"minecraft:stone\", \"index\": 2 }"));

        assertEquals(2, ((BlockInput) input.copy(3)).getIndex());
        assertEquals(2, ((BlockInput) InputNBTRegistry.read(saved(input::writeToNBT))).getIndex());
        assertEquals(2, ((BlockOutput) OutputNBTRegistry.read(saved(output::writeToNBT))).getIndex());
    }

    @Test
    void aSavedInputKeepsWhatItAsksFor() {
        BlockInput input = BlockInput.fromJson(
            json(
                "{ \"symbol\": \"O\", \"block\": \"minecraft:dirt\", \"replace\": \"minecraft:stone\","
                    + " \"consume\": true, \"optional\": true, \"perTick\": 5 }"));

        BlockInput back = (BlockInput) InputNBTRegistry.read(saved(input::writeToNBT));

        assertEquals(input.toJson(), back.toJson());
    }

    private static NBTTagCompound saved(Consumer<NBTTagCompound> io) {
        NBTTagCompound nbt = new NBTTagCompound();
        io.accept(nbt);
        return nbt;
    }

    @Test
    void inputReadsPerTick() {
        BlockInput input = BlockInput.fromJson(json("{ \"symbol\": \"O\", \"perTick\": 5 }"));

        assertEquals(5, input.getInterval());
    }

    @Test
    void inputReadsNbtMatch() {
        BlockInput input = BlockInput.fromJson(json("{ \"symbol\": \"O\", \"nbtMatch\": \"exact\" }"));

        assertEquals(
            "exact",
            input.toJson()
                .get("nbtMatch")
                .getAsString());
    }

    @Test
    void aPlainAmountStaysAsWritten() {
        BlockInput input = BlockInput.fromJson(json("{ \"symbol\": \"O\", \"amount\": 3 }"));

        assertEquals(3, input.getRequiredAmount(StubMachineContext.withMachine()));
    }
}
