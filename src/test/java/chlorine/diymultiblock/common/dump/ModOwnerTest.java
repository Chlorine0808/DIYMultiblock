package chlorine.diymultiblock.common.dump;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

class ModOwnerTest {

    private static final List<ModOwner.Candidate> MODS = Arrays.asList(
        new ModOwner.Candidate("Forge", "/mc/forge.jar", "net.minecraftforge.common"),
        new ModOwner.Candidate("Thaumcraft", "/mods/thaum.jar", "thaumcraft.common"),
        new ModOwner.Candidate("ThaumcraftAddon", "/mods/thaum.jar", "thaumcraft.addon"),
        new ModOwner.Candidate("EnderIO", "/mods/enderio.jar", "crazypants.enderio"));

    @Test
    void vanillaClassesBelongToMinecraftWhereverTheyLoadFrom() {
        assertEquals("minecraft", ModOwner.pick("net.minecraft.enchantment.EnchantmentDamage", "/mc/forge.jar", MODS));
    }

    @Test
    void theJarAClassLoadsFromNamesTheMod() {
        assertEquals("EnderIO", ModOwner.pick("com.other.Shaded", "/mods/enderio.jar", MODS));
    }

    @Test
    void aJarWithSeveralModsIsSplitByPackage() {
        assertEquals("ThaumcraftAddon", ModOwner.pick("thaumcraft.addon.ench.Foo", "/mods/thaum.jar", MODS));
        assertEquals("Thaumcraft", ModOwner.pick("thaumcraft.common.ench.Foo", "/mods/thaum.jar", MODS));
    }

    @Test
    void aJarWithSeveralModsAndNoPackageMatchTakesTheFirst() {
        assertEquals("Thaumcraft", ModOwner.pick("lib.Shaded", "/mods/thaum.jar", MODS));
    }

    @Test
    void anUnknownSourceFallsBackToThePackage() {
        assertEquals("EnderIO", ModOwner.pick("crazypants.enderio.Ench", "/elsewhere", MODS));
    }

    @Test
    void nothingMatchingGivesNull() {
        assertNull(ModOwner.pick("org.unknown.Thing", "/elsewhere", MODS));
        assertNull(ModOwner.pick("org.unknown.Thing", null, MODS));
    }

    @Test
    void jarUrlsAreReducedToTheJarPath() {
        assertEquals("file:/mods/a.jar", ModOwner.stripJarUrl("jar:file:/mods/a.jar!/x/Y.class"));
        assertEquals("file:/build/classes/", ModOwner.stripJarUrl("file:/build/classes/"));
    }
}
