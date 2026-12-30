package chlorine.diymultiblock.structure;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * The chat of one survival-build click (SH2). StructureLib tells the player per cell, and a click walks the structure
 * once per phase, so the same line came several times; within a click each line is said once.
 */
public final class ClickChat {

    private static final ThreadLocal<Set<String>> SAID = new ThreadLocal<>();

    private ClickChat() {}

    /** Runs one click; a click inside another belongs to the outer one. */
    public static <R> R during(Supplier<R> click) {
        if (SAID.get() != null) return click.get();
        SAID.set(new HashSet<>());
        try {
            return click.get();
        } finally {
            SAID.remove();
        }
    }

    /**
     * Passes each line on once per click, as {@code key} tells lines apart, and holds back the lines {@code drop}
     * picks. Outside a click every line passes.
     */
    public static <M> Consumer<M> filter(Consumer<M> downstream, Function<M, String> key, Predicate<M> drop) {
        return message -> {
            Set<String> said = SAID.get();
            if (said == null) {
                downstream.accept(message);
                return;
            }
            if (drop.test(message) || !said.add(key.apply(message))) return;
            downstream.accept(message);
        };
    }
}
