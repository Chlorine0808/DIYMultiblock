package chlorine.diymultiblock.api.recipe.io;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.function.Supplier;
import java.util.stream.Stream;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.recipe.expression.StubMachineContext;

/**
 * 量を確定させた出力が NBT に書けることの検証。
 *
 * ============================================
 * なぜこのテストがあるか
 * ============================================
 *
 * レシピが始まると `RecipeExecutionVisitor` が出力の写しに `resolveAmount` を呼び，
 * `AbstractModularRecipeOutput.resolveAmount` は量を `amount` に確定させて
 * **`amountExpr` を null にする**。
 *
 * gas / mana / essentia / vis の `writeToNBT` は `!(amountExpr instanceof ConstantExpression)`
 * だけを見て `amountExpr.toString()` を呼んでいたので，null で NPE になった。
 * 稼働中の機械が description packet を作るたびに通る道なので，**レシピを 1 回回すと
 * サーバーが落ちる**（MF4: CheckGasSingle に砂を入れて発覚）。
 *
 * fluid / item / energy は最初から `amountExpr != null` を見ているのでここに居ない。
 *
 * ============================================
 */
@DisplayName("量を確定させた出力が NBT に書ける")
public class ResolvedOutputNbtTest {

    private static JsonObject json(String text) {
        return new JsonParser().parse(text)
            .getAsJsonObject();
    }

    private static Stream<Arguments> 出力() {
        return Stream
            .of(
                Arguments.of(
                    "gas",
                    (Supplier<IRecipeOutput>) () -> GasOutput
                        .fromJson(json("{ \"gas\": \"hydrogen\", \"amount\": 1000 }")),
                    (Supplier<IRecipeOutput>) () -> new GasOutput("", 0)),
                Arguments.of(
                    "mana",
                    (Supplier<IRecipeOutput>) () -> ManaOutput.fromJson(json("{ \"mana\": 1000 }")),
                    (Supplier<IRecipeOutput>) () -> ManaOutput.fromJson(json("{ \"mana\": 1 }"))),
                Arguments.of(
                    "essentia",
                    (Supplier<IRecipeOutput>) () -> EssentiaOutput
                        .fromJson(json("{ \"essentia\": \"ignis\", \"amount\": 1000 }")),
                    (Supplier<IRecipeOutput>) () -> EssentiaOutput
                        .fromJson(json("{ \"essentia\": \"ignis\", \"amount\": 1 }"))),
                Arguments.of(
                    "vis",
                    (Supplier<IRecipeOutput>) () -> VisOutput
                        .fromJson(json("{ \"vis\": \"ignis\", \"amount\": 1000 }")),
                    (Supplier<IRecipeOutput>) () -> VisOutput.fromJson(json("{ \"vis\": \"ignis\", \"amount\": 1 }"))));
    }

    @ParameterizedTest(name = "{0} 出力")
    @MethodSource("出力")
    @DisplayName("resolveAmount の後でも writeToNBT が落ちず，量が読み戻せる")
    public void test確定後に書ける(String kind, Supplier<IRecipeOutput> load, Supplier<IRecipeOutput> blank) {
        IRecipeOutput output = load.get();
        output.resolveAmount(StubMachineContext.withMachine(), 2);

        NBTTagCompound nbt = new NBTTagCompound();
        assertDoesNotThrow(() -> output.writeToNBT(nbt), kind + " 出力が確定後の null の式で落ちている");

        IRecipeOutput restored = blank.get();
        restored.readFromNBT(nbt);
        assertEquals(2000L, restored.getRequiredAmount(), kind + " 出力の確定した量が読み戻せない");
    }
}
