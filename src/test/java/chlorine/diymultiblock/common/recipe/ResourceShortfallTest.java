package chlorine.diymultiblock.common.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.modular.IPortType;
import chlorine.diymultiblock.api.recipe.core.ModularRecipe;
import chlorine.diymultiblock.api.recipe.error.ErrorReason;
import chlorine.diymultiblock.api.recipe.io.EnergyInput;
import chlorine.diymultiblock.api.recipe.io.ItemInput;
import chlorine.diymultiblock.api.recipe.io.ManaInput;
import chlorine.diymultiblock.core.energy.IDMBEnergySource;

/**
 * 止まっている理由が「エネルギー（マナ）だけが足りない」かどうかの判定。
 *
 * ============================================
 * なぜこのテストがあるか
 * ============================================
 *
 * 実機（12-16 の SH4）で、電力の無い加圧粉砕機が「入力が足りない」と言った。
 * 検索はエネルギーも入力として数えるので、電力が無いとレシピが合わない・始まらない、
 * という扱いになり、プレイヤーは中身の入ったハッチを見に行くことになる。
 * 足りないのがエネルギー（マナ）だけのときに限り、そちらの名前で報告する。
 */
@DisplayName("エネルギー・マナだけが足りないかの判定")
class ResourceShortfallTest {

    private static final Item A = new Item();
    private static final ConditionContext CONTEXT = new ConditionContext(null, 0, 0, 0);

    private static final class ItemPort extends InventoryBasic implements IModularPort {

        ItemPort(ItemStack... stacks) {
            super("port", false, Math.max(1, stacks.length));
            for (int i = 0; i < stacks.length; i++) setInventorySlotContents(i, stacks[i]);
        }

        @Override
        public Type getPortType() {
            return Type.ITEM;
        }

        @Override
        public Direction getPortDirection() {
            return Direction.INPUT;
        }

        @Override
        public int getTier() {
            return 0;
        }

        @Override
        public void setTier(int tier) {}
    }

    private static IModularPort energy(int stored) {
        return (IModularPort) Proxy.newProxyInstance(
            ResourceShortfallTest.class.getClassLoader(),
            new Class<?>[] { IModularPort.class, IDMBEnergySource.class },
            (proxy, method, args) -> switch (method.getName()) {
            case "getPortType" -> IPortType.Type.ENERGY;
            case "getPortDirection" -> IPortType.Direction.INPUT;
            case "getAssignedIndex" -> -1;
            case "getEnergyStored" -> stored;
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> proxy == args[0];
            default -> null;
            });
    }

    private static ModularRecipe.Builder recipe() {
        return ModularRecipe.builder()
            .registryName("shortfall")
            .recipeGroup("test")
            .name("shortfall")
            .duration(10);
    }

    private static ModularRecipe crusher() {
        return recipe().addInput(new ItemInput(A, 1))
            .addInput(new EnergyInput(16, true))
            .build();
    }

    @Test
    @DisplayName("品物はあって電力だけが無ければ NO_ENERGY")
    void onlyEnergyMissing() {
        List<IModularPort> ports = Arrays.asList(new ItemPort(new ItemStack(A, 1)), energy(0));

        assertEquals(ErrorReason.NO_ENERGY, ResourceShortfall.of(crusher(), ports, 1, CONTEXT));
    }

    @Test
    @DisplayName("電力が少しはあっても足りなければ NO_ENERGY")
    void energyBelowTheAmount() {
        List<IModularPort> ports = Arrays.asList(new ItemPort(new ItemStack(A, 1)), energy(15));

        assertEquals(ErrorReason.NO_ENERGY, ResourceShortfall.of(crusher(), ports, 1, CONTEXT));
    }

    @Test
    @DisplayName("品物も無ければ電力のせいにしない")
    void itemAlsoMissing() {
        List<IModularPort> ports = Arrays.asList(new ItemPort(), energy(0));

        assertNull(ResourceShortfall.of(crusher(), ports, 1, CONTEXT));
    }

    @Test
    @DisplayName("何も足りていれば null")
    void nothingMissing() {
        List<IModularPort> ports = Arrays.asList(new ItemPort(new ItemStack(A, 1)), energy(100));

        assertNull(ResourceShortfall.of(crusher(), ports, 1, CONTEXT));
    }

    @Test
    @DisplayName("バッチの分だけ電力が足りなければ NO_ENERGY")
    void batchNeedsMoreEnergy() {
        List<IModularPort> ports = Arrays.asList(new ItemPort(new ItemStack(A, 2)), energy(20));

        assertEquals(ErrorReason.NO_ENERGY, ResourceShortfall.of(crusher(), ports, 2, CONTEXT));
    }

    @Test
    @DisplayName("品物はあってマナだけが無ければ NO_MANA")
    void onlyManaMissing() {
        ModularRecipe recipe = recipe().addInput(new ItemInput(A, 1))
            .addInput(new ManaInput(100, false))
            .build();
        // Botania is not on the test classpath, so the machine has no mana port at all.
        List<IModularPort> ports = Collections.singletonList(new ItemPort(new ItemStack(A, 1)));

        assertEquals(ErrorReason.NO_MANA, ResourceShortfall.of(recipe, ports, 1, CONTEXT));
    }

    @Test
    @DisplayName("ポートがまったく無くても、足りないのが電力だけなら NO_ENERGY")
    void noEnergyPortAtAll() {
        ModularRecipe energyOnly = recipe().addInput(new EnergyInput(16, true))
            .build();

        assertEquals(
            ErrorReason.NO_ENERGY,
            ResourceShortfall.of(energyOnly, Collections.<IModularPort>emptyList(), 1, CONTEXT));
    }
}
