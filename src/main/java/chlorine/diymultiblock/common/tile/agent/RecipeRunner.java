package chlorine.diymultiblock.common.tile.agent;

import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.modular.PortColor;
import chlorine.diymultiblock.api.modular.PortColorGrouping;
import chlorine.diymultiblock.api.recipe.core.IModularRecipe;
import chlorine.diymultiblock.api.recipe.error.ErrorReason;
import chlorine.diymultiblock.api.recipe.io.IRecipeInput;
import chlorine.diymultiblock.api.text.LangText;
import chlorine.diymultiblock.common.recipe.ColoredRecipeSearch;
import chlorine.diymultiblock.common.recipe.ProcessAgent;
import chlorine.diymultiblock.common.recipe.RecipeLoader;
import chlorine.diymultiblock.common.recipe.ResourceShortfall;
import chlorine.diymultiblock.common.tile.ProcessErrorState;

/**
 * Drives a machine's recipes tick by tick: output retries, progress, look-ahead and the
 * error reason the GUI shows.
 * <p>
 * The persisted state (the active colour and the start tick) stays on the host, where
 * {@code @NBTPersist} can see it.
 */
public class RecipeRunner {

    /** The longest an idle machine waits between searches, in ticks. */
    public static final int MAX_IDLE_INTERVAL = 20;

    /**
     * Ticks without progress before a running machine looks stopped. Power that only trickles in stops the recipe
     * for a few ticks at a time, and the front must not flicker with it.
     */
    public static final int STALLED_LOOK_DELAY = 20;

    /** What the runner needs from the machine it drives. */
    public interface Host {

        /** A fresh context; one per path, see {@link RecipeRunner#process()}. */
        ConditionContext newConditionContext();

        List<IModularPort> getContextualInputPorts();

        List<IModularPort> getContextualOutputPorts();

        /** The output ports without the controller itself, as the waiting path has always used. */
        List<IModularPort> getOutputPorts();

        List<String> getRecipeGroups();

        PortColor getActiveRecipeColor();

        /**
         * Records the colour and the start tick of a recipe about to start. Called before the
         * start's context is built, because that context's evaluation seed reads the tick.
         */
        void onRecipeStarting(PortColor color);

        void recordRecipeCompletion(IModularRecipe recipe);

        void onWorkingChanged();
    }

    /** Where recipes are looked up. */
    public interface RecipeFinder {

        IModularRecipe findMatch(String[] groups, List<IModularPort> inputs, ConditionContext context,
            Predicate<IModularRecipe> canStart);

        int getRecipeVersion();

        /** Every recipe of these groups, for telling why none of them matched. */
        List<IModularRecipe> getRecipes(String[] groups);

        RecipeFinder LOADER = new RecipeFinder() {

            @Override
            public IModularRecipe findMatch(String[] groups, List<IModularPort> inputs, ConditionContext context,
                Predicate<IModularRecipe> canStart) {
                return RecipeLoader.getInstance()
                    .findMatch(groups, inputs, context, canStart);
            }

            @Override
            public int getRecipeVersion() {
                return RecipeLoader.getInstance()
                    .getRecipeVersion();
            }

            @Override
            public List<IModularRecipe> getRecipes(String[] groups) {
                return RecipeLoader.getInstance()
                    .getRecipes(groups);
            }
        };
    }

    private final Host host;
    private final ProcessAgent processAgent;
    private final ProcessErrorState errors;
    private final RecipeFinder finder;

    // Look-ahead: next recipe cached during current processing
    private IModularRecipe nextRecipe = null;
    // Recipe version at the time nextRecipe was cached (for invalidation on reload)
    private int cachedRecipeVersion = -1;
    // Whether this run has looked ahead. A miss is not retried: completion searches anyway.
    private boolean lookedAhead = false;
    // Whether the front shows the machine as working, and the ticks since it last made progress
    private boolean working = false;
    private int stalledTicks = 0;
    // Idle backoff: ticks between searches, doubling while nothing starts, and ticks left
    private int idleInterval = 1;
    private int idleWait = 0;
    // Recipe version at the last idle search, so a reload is searched at once
    private int idleSearchedVersion = -1;

    public RecipeRunner(Host host, ProcessAgent processAgent, ProcessErrorState errors, RecipeFinder finder) {
        this.host = Objects.requireNonNull(host, "host");
        this.processAgent = Objects.requireNonNull(processAgent, "processAgent");
        this.errors = Objects.requireNonNull(errors, "errors");
        this.finder = Objects.requireNonNull(finder, "finder");
    }

    /**
     * Searches again on the next tick. Called when the ports or the structure change, since the
     * look-ahead and the idle backoff were both based on what was there before.
     */
    public void wake() {
        forgetLookAhead();
        idleInterval = 1;
        idleWait = 0;
    }

    private void forgetLookAhead() {
        nextRecipe = null;
        lookedAhead = false;
    }

    /**
     * Process recipe using ProcessAgent.
     * Searches for the next recipe during current recipe processing,
     * enabling zero-tick delay between recipe completions.
     * <p>
     * Both paths below build their context with {@link Host#newConditionContext()}, the same way
     * {@link #startNextRecipe()} always has. A bare context answers zero for every machine
     * property and carries no evaluation seed, so with one of those an {@code "amount"} of
     * {@code "1 + tier"} produced 1 and {@code chance()} returned the same answer on every
     * machine forever. One instance per path, reused for the whole of it: its result cache
     * is what makes the machine's state a single snapshot rather than something that shifts
     * between the per-tick inputs and the outputs that follow them.
     */
    public void process() {
        // Try to output if waiting
        if (processAgent.isWaitingForOutput()) {
            ConditionContext context = host.newConditionContext();
            // Same colour the recipe started in. This path passes getOutputPorts()
            // rather than the contextual list, as it always has.
            List<IModularPort> waitingOutputs = PortColorGrouping
                .select(host.getOutputPorts(), host.getActiveRecipeColor());
            if (processAgent.diagnoseBlockOutputFull(waitingOutputs, context)) {
                errors.set(ErrorReason.BLOCK_OUTPUT_FULL);
            } else {
                errors.set(ErrorReason.WAITING_OUTPUT);
            }
            if (processAgent.tryOutput(waitingOutputs, context)) {
                errors.set(ErrorReason.NONE);
                host.recordRecipeCompletion(processAgent.getCurrentRecipe());
                // Output succeeded, try to start next recipe immediately
                startNextRecipe();
            }
            showProgress(processAgent.isRunning());
            return;
        }

        // If running, tick and look-ahead search for next recipe
        if (processAgent.isRunning()) {
            ConditionContext context = host.newConditionContext();
            ProcessAgent.TickResult result = processAgent.tick(activeInputPorts(), activeOutputPorts(), context);

            if (result == ProcessAgent.TickResult.NO_ENERGY) {
                errors.set(ErrorReason.NO_ENERGY);
            } else if (result == ProcessAgent.TickResult.NO_MANA) {
                errors.set(ErrorReason.NO_MANA);
            } else if (result == ProcessAgent.TickResult.NO_INPUT) {
                errors.set(ErrorReason.INPUT_MISSING);
                if (isOnlyNonConsumingRecipe(processAgent.getCurrentRecipe())) {
                    processAgent.abort();
                }
            } else if (result == ProcessAgent.TickResult.PAUSED) {
                // Only a recipe condition reaches this now, so name the one that stopped it.
                errors.set(ErrorReason.PAUSED, processAgent.getConditionFailure());
            } else if (result == ProcessAgent.TickResult.OUTPUT_FULL) {
                errors.set(ErrorReason.OUTPUT_FULL);
            } else if (result == ProcessAgent.TickResult.BLOCK_MISSING) {
                errors.set(ErrorReason.BLOCK_MISSING);
                if (isOnlyNonConsumingRecipe(processAgent.getCurrentRecipe())) {
                    processAgent.abort();
                }
            } else {
                errors.set(ErrorReason.NONE);
            }

            // Look-ahead: search for next recipe while processing (only once)
            if (!lookedAhead) {
                lookedAhead = true;
                ConditionContext lookAheadContext = host.newConditionContext();
                nextRecipe = finder.findMatch(
                    host.getRecipeGroups()
                        .toArray(new String[0]),
                    host.getContextualInputPorts(),
                    lookAheadContext,
                    r -> r.canStart(lookAheadContext));
                cachedRecipeVersion = finder.getRecipeVersion();
            }

            // If complete, immediately try to output and start next
            if (result == ProcessAgent.TickResult.READY_OUTPUT) {
                if (processAgent.tryOutput(activeOutputPorts(), context)) {
                    errors.set(ErrorReason.NONE);
                    host.recordRecipeCompletion(processAgent.getCurrentRecipe());
                    startNextRecipe();
                }
            }
            showProgress(
                result == ProcessAgent.TickResult.CONTINUE || result == ProcessAgent.TickResult.READY_OUTPUT);
            return;
        }

        // IDLE: Try to start new recipe, less often the longer nothing starts. A machine
        // waiting for input would otherwise run every recipe's checks each tick.
        if (idleWait > 0 && idleSearchedVersion == finder.getRecipeVersion()) {
            idleWait--;
        } else {
            idleSearchedVersion = finder.getRecipeVersion();
            if (startNextRecipe()) {
                idleInterval = 1;
            } else {
                idleInterval = Math.min(idleInterval * 2, MAX_IDLE_INTERVAL);
                idleWait = idleInterval - 1;
            }
        }

        stalledTicks = 0;
        setWorking(processAgent.isRunning());
    }

    /** Whether the front should show the machine as working: a recipe is in progress and not stuck. */
    public boolean isWorking() {
        return working;
    }

    private void showProgress(boolean progressed) {
        // Between two recipes nothing runs; the idle path decides on the next tick.
        if (!processAgent.isRunning() && !processAgent.isWaitingForOutput()) return;
        if (progressed) {
            stalledTicks = 0;
            setWorking(true);
        } else if (working && ++stalledTicks >= STALLED_LOOK_DELAY) {
            setWorking(false);
        }
    }

    private void setWorking(boolean now) {
        if (now == working) return;
        working = now;
        host.onWorkingChanged();
    }

    /** @return whether a recipe started */
    private boolean startNextRecipe() {
        // Invalidate cache if recipes were reloaded
        if (cachedRecipeVersion != finder.getRecipeVersion()) {
            nextRecipe = null;
        }

        final IModularRecipe lookAhead = nextRecipe;
        forgetLookAhead();
        final String[] groupNames = host.getRecipeGroups()
            .toArray(new String[0]);
        final ConditionContext searchContext = host.newConditionContext();

        // Each colour group is offered the look-ahead result first, since checking one
        // recipe against a port list is far cheaper than searching every candidate.
        // The look-ahead searched the unfiltered port list, so it may well not apply
        // to the group being considered.
        ColoredRecipeSearch.Selection selection = ColoredRecipeSearch.search(
            PortColorGrouping.group(host.getContextualInputPorts(), host.getContextualOutputPorts()),
            inputs -> {
                if (lookAhead != null && lookAhead.matchesInput(inputs, searchContext)
                    && lookAhead.canStart(searchContext)) {
                    return lookAhead;
                }
                return finder.findMatch(groupNames, inputs, searchContext, r -> r.canStart(searchContext));
            });

        if (selection.isRunnable()) {
            host.onRecipeStarting(selection.getColor());
            ConditionContext context = host.newConditionContext();
            if (processAgent
                .startRecipe(selection.getRecipe(), selection.getInputs(), selection.getOutputs(), context)) {
                errors.set(ErrorReason.NONE);
                return true;
            } else if (processAgent.wasBlockedByCondition()) {
                // Not a missing input. Saying so would send the player to the wrong hatch.
                errors.set(ErrorReason.CONDITION_NOT_MET, processAgent.getConditionFailure());
            } else {
                // The search counts energy and mana as inputs, so a machine without power
                // landed here too and sent the player to a full input hatch.
                ErrorReason shortfall = processAgent
                    .diagnoseStartShortfall(selection.getRecipe(), selection.getInputs(), context);
                errors.set(shortfall != null ? shortfall : ErrorReason.NO_INPUT);
            }
            return false;
        }

        // A recipe was found but no group could run it. The one reported is from the
        // highest-priority colour that got that far.
        if (selection.getRecipe() != null) {
            if (selection.getInsufficientType() != null) {
                errors.set(
                    ErrorReason.OUTPUT_CAPACITY_INSUFFICIENT,
                    LangText.key(
                        "gui.port_type." + selection.getInsufficientType()
                            .name()));
            } else {
                errors.set(ErrorReason.OUTPUT_FULL);
            }
            return false;
        }

        errors.set(ErrorReason.NO_MATCHING_RECIPE);

        // Energy and mana take part in the match, so an unpowered machine also ends up here.
        ErrorReason shortfall = shortOnlyOfEnergyOrMana(groupNames, searchContext);
        if (shortfall != null) {
            errors.set(shortfall);
        } else if (processAgent.diagnoseIdle(host.getContextualInputPorts()) == ProcessAgent.TickResult.NO_INPUT) {
            errors.set(ErrorReason.INPUT_MISSING);
        }
        return false;
    }

    /**
     * What the first recipe lacking only energy or mana lacks, among those whose conditions
     * hold; null when there is none. Searches the whole port list, as {@code diagnoseIdle} does.
     */
    private ErrorReason shortOnlyOfEnergyOrMana(String[] groupNames, ConditionContext context) {
        List<IModularPort> inputs = host.getContextualInputPorts();
        for (IModularRecipe recipe : finder.getRecipes(groupNames)) {
            ErrorReason shortfall = ResourceShortfall.of(recipe, inputs, 1, context);
            if (shortfall != null && recipe.canStart(context)) return shortfall;
        }
        return null;
    }

    /**
     * The input ports the running recipe is allowed to draw from.
     *
     * Filtered by the colour the recipe started in, so a painted port only feeds the
     * group it belongs to. A machine with nothing painted gets the whole list back
     * without a copy, which matters because this runs every tick.
     */
    private List<IModularPort> activeInputPorts() {
        return PortColorGrouping.select(host.getContextualInputPorts(), host.getActiveRecipeColor());
    }

    /** The output ports the running recipe is allowed to put results into. */
    private List<IModularPort> activeOutputPorts() {
        return PortColorGrouping.select(host.getContextualOutputPorts(), host.getActiveRecipeColor());
    }

    private static boolean isOnlyNonConsumingRecipe(IModularRecipe recipe) {
        if (recipe == null) return false;
        List<IRecipeInput> inputs = recipe.getInputs();
        if (inputs.isEmpty()) return false;
        for (IRecipeInput input : inputs) {
            if (input.isConsume()) return false;
        }
        return true;
    }
}
