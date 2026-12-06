package chlorine.diymultiblock.common.reload;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** Collects the files changed in a burst and hands them over once no change has come for the quiet period. */
public final class ChangeBatch {

    private final long quietMillis;
    private final Set<String> names = new TreeSet<>();
    private long last;
    private boolean marked;

    public ChangeBatch(long quietMillis) {
        this.quietMillis = quietMillis;
    }

    /** Called from the watcher thread. A null name means events were lost: reload, but name nothing. */
    public synchronized void mark(String name, long nowMillis) {
        if (name != null) names.add(name);
        last = nowMillis;
        marked = true;
    }

    /** The sorted names once the last change is at least the quiet period old, else null. The batch is then spent. */
    public synchronized List<String> drain(long nowMillis) {
        if (!marked || nowMillis - last < quietMillis) return null;
        List<String> out = new ArrayList<>(names);
        names.clear();
        marked = false;
        return out;
    }
}
