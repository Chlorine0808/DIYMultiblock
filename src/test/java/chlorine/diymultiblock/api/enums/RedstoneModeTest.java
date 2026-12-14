package chlorine.diymultiblock.api.enums;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import chlorine.diymultiblock.core.persist.nbt.INBTProvider;
import chlorine.diymultiblock.core.persist.nbt.NBTPersist;
import chlorine.diymultiblock.core.persist.nbt.NBTProviderComponent;

/**
 * RedstoneMode was copied out of OKCore. Saves store it by name and the GUI syncs it by
 * index, so both the names and the order must stay as they were in OKCore 26.10.31.1.
 */
@DisplayName("RedstoneMode")
public class RedstoneModeTest {

    @Test
    @DisplayName("isActive follows the four modes")
    public void testIsActive() {
        assertTrue(RedstoneMode.isActive(RedstoneMode.ALWAYS_ON, false));
        assertTrue(RedstoneMode.isActive(RedstoneMode.ALWAYS_ON, true));
        assertFalse(RedstoneMode.isActive(RedstoneMode.HIGH_ON, false));
        assertTrue(RedstoneMode.isActive(RedstoneMode.HIGH_ON, true));
        assertTrue(RedstoneMode.isActive(RedstoneMode.HIGH_OFF, false));
        assertFalse(RedstoneMode.isActive(RedstoneMode.HIGH_OFF, true));
        assertFalse(RedstoneMode.isActive(RedstoneMode.ALWAYS_OFF, false));
        assertFalse(RedstoneMode.isActive(RedstoneMode.ALWAYS_OFF, true));
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(RedstoneMode.class)
    @DisplayName("byIndex inverts getIndex")
    public void testByIndexInvertsGetIndex(RedstoneMode mode) {
        assertSame(mode, RedstoneMode.byIndex(mode.getIndex()));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(ints = { -1, 4, 100 })
    @DisplayName("byIndex falls back to ALWAYS_ON outside the range")
    public void testByIndexOutOfRange(int index) {
        assertSame(RedstoneMode.ALWAYS_ON, RedstoneMode.byIndex(index));
    }

    @Test
    @DisplayName("the order matches OKCore 26.10.31.1")
    public void testOrder() {
        assertEquals(0, RedstoneMode.ALWAYS_ON.getIndex());
        assertEquals(1, RedstoneMode.HIGH_ON.getIndex());
        assertEquals(2, RedstoneMode.HIGH_OFF.getIndex());
        assertEquals(3, RedstoneMode.ALWAYS_OFF.getIndex());
    }

    private static final class Holder implements INBTProvider {

        @NBTPersist
        RedstoneMode redstoneMode = RedstoneMode.ALWAYS_ON;

        private final INBTProvider provider = new NBTProviderComponent(this);

        @Override
        public void writeGeneratedFieldsToNBT(NBTTagCompound tag) {
            provider.writeGeneratedFieldsToNBT(tag);
        }

        @Override
        public void readGeneratedFieldsFromNBT(NBTTagCompound tag) {
            provider.readGeneratedFieldsFromNBT(tag);
        }
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(RedstoneMode.class)
    @DisplayName("NBT stores the name and reads it back")
    public void testNbtRoundTrip(RedstoneMode mode) {
        Holder source = new Holder();
        source.redstoneMode = mode;
        NBTTagCompound tag = new NBTTagCompound();
        source.writeGeneratedFieldsToNBT(tag);

        assertEquals(mode.name(), tag.getString("redstoneMode"));

        Holder target = new Holder();
        target.readGeneratedFieldsFromNBT(tag);
        assertSame(mode, target.redstoneMode);
    }
}
