package chlorine.diymultiblock.common.tile;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MissingStructureLogTest {

    @Test
    void sayOncePerNameUntilReset() {
        MissingStructureLog log = new MissingStructureLog();
        assertTrue(log.firstTime("a"));
        assertFalse(log.firstTime("a"));
        assertTrue(log.firstTime("b"));
        log.reset();
        assertTrue(log.firstTime("a"));
    }
}
