package chlorine.diymultiblock.common.config;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.testsupport.JavaSource;

/**
 * The example writer must be handed to StructureManager before it initialises, and it must learn
 * whether config/diymultiblock/ existed before anything wrote there.
 *
 * StructureManager runs its generator from initialize(), and MachineryModule.preInit also scans
 * recipes/ for NEI right after. Setting the generator any later, or not at all, leaves a fresh
 * install with no machines on its first launch - the A-1 gap this writer exists to close.
 *
 * Registering the @Config classes writes general.cfg into config/diymultiblock/, so by preInit the
 * folder always exists. The check has to run in the static block, before that registration.
 */
class DefaultConfigWiringTest {

    @Test
    void preInitSetsTheWriterBeforeInitialising() {
        String preInit = JavaSource.methodBody(
            JavaSource.stripComments(JavaSource.read(JavaSource.MAIN.resolve("MachineryModule.java"))),
            "public void preInit(FMLPreInitializationEvent event)");
        int set = preInit.indexOf("setDefaultStructureGenerator(DefaultConfigWriter::writeOnFirstLaunch)");
        int init = preInit.indexOf(".initialize(configDir)");

        assertTrue(set >= 0, "preInit never sets DefaultConfigWriter as the generator");
        assertTrue(set < init, "the generator is set after StructureManager has already initialised");
    }

    @Test
    void theConfigIsCheckedBeforeTheConfigFilesAreRegistered() {
        String mod = JavaSource.stripComments(JavaSource.read(JavaSource.MAIN.resolve("DIYMultiblock.java")));
        int note = mod.indexOf("DefaultConfigWriter.noteConfigState(");
        int register = mod.indexOf("MachineryConfig.registerConfig()");

        assertTrue(note >= 0, "nothing tells DefaultConfigWriter whether config/diymultiblock/ existed");
        assertTrue(note < register, "the check runs after registering the config has created the folder");
    }
}
