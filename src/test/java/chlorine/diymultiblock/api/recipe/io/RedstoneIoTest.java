package chlorine.diymultiblock.api.recipe.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.modular.port.IRedstoneInputPort;
import chlorine.diymultiblock.api.modular.port.IRedstoneOutputPort;
import chlorine.diymultiblock.api.recipe.parser.InputNBTRegistry;
import chlorine.diymultiblock.api.recipe.parser.InputParserRegistry;
import chlorine.diymultiblock.api.recipe.parser.OutputNBTRegistry;
import chlorine.diymultiblock.api.recipe.parser.OutputParserRegistry;

/**
 * Recipe inputs and outputs of a redstone signal. A strength is a level, not a quantity, so a
 * batch never multiplies it.
 */
@DisplayName("赤石の入出力")
public class RedstoneIoTest {

    private static class InPort implements IModularPort, IRedstoneInputPort {

        final int index;
        int level;

        InPort(int index, int level) {
            this.index = index;
            this.level = level;
        }

        @Override
        public int getReceivedLevel() {
            return level;
        }

        @Override
        public int getAssignedIndex() {
            return index;
        }

        @Override
        public int getTier() {
            return 0;
        }

        @Override
        public void setTier(int tier) {}

        @Override
        public Type getPortType() {
            return Type.REDSTONE;
        }

        @Override
        public Direction getPortDirection() {
            return Direction.INPUT;
        }
    }

    private static class OutPort implements IModularPort, IRedstoneOutputPort {

        final int index;
        int recipeLevel = -1;
        boolean recipeStrong;

        OutPort(int index) {
            this.index = index;
        }

        @Override
        public void setRedstoneLevel(int level, boolean strong) {}

        @Override
        public void setRecipeRedstoneLevel(int level, boolean strong) {
            this.recipeLevel = level;
            this.recipeStrong = strong;
        }

        @Override
        public int getRedstoneLevel() {
            return Math.max(0, recipeLevel);
        }

        @Override
        public boolean isStrong() {
            return recipeStrong;
        }

        @Override
        public int getAssignedIndex() {
            return index;
        }

        @Override
        public int getTier() {
            return 0;
        }

        @Override
        public void setTier(int tier) {}

        @Override
        public Type getPortType() {
            return Type.REDSTONE;
        }

        @Override
        public Direction getPortDirection() {
            return Direction.OUTPUT;
        }
    }

    private static JsonObject json(String s) {
        return new JsonParser().parse(s.replace('\'', '"'))
            .getAsJsonObject();
    }

    private static RedstoneInput input(String s) {
        return assertInstanceOf(RedstoneInput.class, InputParserRegistry.parse(json(s)));
    }

    private static RedstoneOutput output(String s) {
        return assertInstanceOf(RedstoneOutput.class, OutputParserRegistry.parse(json(s)));
    }

    @Test
    @DisplayName("入力は，いちばん強い赤石入力ポートが指定の強度以上なら満たされる")
    public void inputNeedsTheStrongestPortAtLeast() {
        RedstoneInput in = input("{ 'redstone': 8 }");
        List<IModularPort> ports = Arrays.asList(new InPort(-1, 3), new InPort(-1, 9));

        assertTrue(in.process(ports, 1, true, null));
        ((InPort) ports.get(1)).level = 7;
        assertFalse(in.process(ports, 1, true, null));
    }

    @Test
    @DisplayName("入力は赤石入力ポートが無ければ満たされない")
    public void inputWithoutPortFails() {
        assertFalse(input("{ 'redstone': 1 }").process(List.of(), 1, true, null));
    }

    @Test
    @DisplayName("入力の index はその番号のポートだけを見る")
    public void inputIndexPicksPorts() {
        RedstoneInput in = input("{ 'redstone': 5, 'index': 2 }");

        assertFalse(in.process(Arrays.asList(new InPort(1, 15), new InPort(2, 4)), 1, true, null));
        assertTrue(in.process(Arrays.asList(new InPort(1, 0), new InPort(2, 5)), 1, true, null));
    }

    @Test
    @DisplayName("バッチは強度に掛からない")
    public void batchDoesNotScaleStrength() {
        RedstoneInput in = input("{ 'redstone': 8 }");

        assertTrue(in.process(List.of(new InPort(-1, 8)), 4, true, null));
        assertEquals(8, ((RedstoneInput) in.copy(4)).getRequiredAmount());
    }

    @Test
    @DisplayName("perTick の無い入力は開始時だけ見る（稼働中の見直しは perTick の入力だけ）")
    public void onlyPerTickInputIsRecheckedWhileRunning() {
        assertTrue(input("{ 'redstone': 8 }").isConsume(), "consume=false の入力は毎 tick 見直されるので，開始時だけの入力は true");
        RedstoneInput held = input("{ 'redstone': 8, 'perTick': true }");
        assertTrue(held.isPerTick());
    }

    @Test
    @DisplayName("出力は index の合うポートに強度を渡し，強い信号も渡す")
    public void outputFeedsMatchingPorts() {
        OutPort a = new OutPort(1), b = new OutPort(2);
        RedstoneOutput out = output("{ 'redstone': 12, 'index': 2, 'strong': true }");

        assertTrue(out.checkCapacity(Arrays.asList(a, b), 1, null));
        out.apply(Arrays.asList(a, b), 3, null);

        assertEquals(-1, a.recipeLevel);
        assertEquals(12, b.recipeLevel, "バッチが強度に掛かっている");
        assertTrue(b.recipeStrong);
    }

    @Test
    @DisplayName("出力は 0〜15 に収め，ポートが無ければ始まらない")
    public void outputClampsAndNeedsAPort() {
        OutPort a = new OutPort(-1);
        RedstoneOutput out = output("{ 'redstone': 40 }");

        assertFalse(out.checkCapacity(List.of(), 1, null));
        out.apply(List.of(a), 1, null);
        assertEquals(15, a.recipeLevel);
    }

    @Test
    @DisplayName("JSON と NBT で往復する")
    public void roundTrips() {
        JsonObject written = new JsonObject();
        input("{ 'redstone': 6, 'index': 1, 'perTick': true }").write(written);
        RedstoneInput in = input(written.toString());
        assertEquals(6, in.getRequiredAmount());
        assertEquals(1, in.getIndex());
        assertTrue(in.isPerTick());

        NBTTagCompound nbt = new NBTTagCompound();
        output("{ 'redstone': 'tier * 2', 'strong': true, 'perTick': true }").writeToNBT(nbt);
        RedstoneOutput out = assertInstanceOf(RedstoneOutput.class, OutputNBTRegistry.read(nbt));
        assertTrue(out.isPerTick());
        assertTrue(out.isStrong());

        nbt = new NBTTagCompound();
        in.writeToNBT(nbt);
        RedstoneInput back = assertInstanceOf(RedstoneInput.class, InputNBTRegistry.read(nbt));
        assertEquals(6, back.getRequiredAmount());
        assertEquals(1, back.getIndex());
    }
}
