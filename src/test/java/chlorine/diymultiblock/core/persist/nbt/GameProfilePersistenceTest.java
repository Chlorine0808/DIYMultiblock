package chlorine.diymultiblock.core.persist.nbt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.mojang.authlib.GameProfile;

/** The GameProfile row was copied from OKCore's PlayerHelpers; its NBT keys must stay the same. */
@DisplayName("GameProfile persistence")
public class GameProfilePersistenceTest {

    private static final class Holder implements INBTProvider {

        @NBTPersist
        GameProfile owner = null;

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

    @Test
    @DisplayName("name and UUID round-trip under Name, UUIDL and UUIDU")
    public void testRoundTrip() {
        UUID id = new UUID(0x1234L, 0x5678L);
        Holder source = new Holder();
        source.owner = new GameProfile(id, "Steve");
        NBTTagCompound tag = new NBTTagCompound();
        source.writeGeneratedFieldsToNBT(tag);

        NBTTagCompound stored = tag.getCompoundTag("owner");
        assertEquals("Steve", stored.getString("Name"));
        assertEquals(0x5678L, stored.getLong("UUIDL"));
        assertEquals(0x1234L, stored.getLong("UUIDU"));

        Holder target = new Holder();
        target.readGeneratedFieldsFromNBT(tag);
        assertEquals(id, target.owner.getId());
        assertEquals("Steve", target.owner.getName());
    }

    @Test
    @DisplayName("a blank name without a UUID reads as null")
    public void testBlankReadsNull() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("owner", new NBTTagCompound());
        Holder target = new Holder();
        target.readGeneratedFieldsFromNBT(tag);
        assertNull(target.owner);
    }
}
