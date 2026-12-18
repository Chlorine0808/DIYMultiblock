package chlorine.diymultiblock.common.tile;

import java.util.HashSet;
import java.util.Set;

/** Says "first time for this name" once per structure name until reset, so a missing one logs once, not every tick. */
final class MissingStructureLog {

    private final Set<String> seen = new HashSet<>();

    synchronized boolean firstTime(String name) {
        return seen.add(String.valueOf(name));
    }

    synchronized void reset() {
        seen.clear();
    }
}
