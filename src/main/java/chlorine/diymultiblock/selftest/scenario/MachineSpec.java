package chlorine.diymultiblock.selftest.scenario;

import java.util.List;
import java.util.Map;

/** Which structure to build and how to place it. */
public final class MachineSpec {

    /** A survival build places what it can per call; a few calls finish any selftest structure. */
    public static final int DEFAULT_SURVIVAL_ROUNDS = 16;

    public final String structure;
    public final String facing;
    public final String rotation;
    public final String flip;
    /** Authored cell key ("C*" or "P#0") to "modid:name:meta". */
    public final Map<String, String> cells;
    /**
     * The tier the blueprint chooses for every tiered part (its GUI's choice); the name dates from stack-size tiers.
     */
    public final int blueprintCount;
    /** Built the way a player does in survival, from carried items, instead of placed outright. */
    public final boolean survival;
    /** Survival only: blocks already in the world before the build, by authored cell key. */
    public final Map<String, String> standing;
    /** Survival only: the items the building player carries. */
    public final List<InputSpec> carry;
    /**
     * Survival only: when above 0, the blueprint's shortest form already stands at this tier before the build, as
     * a machine built earlier does.
     */
    public final int standingTier;
    /**
     * How many times each repeat is built, in slice order; empty builds the shortest form, as the blueprint does. In
     * a survival build these are the blueprint's chosen counts.
     */
    public final int[] slices;
    /** Survival only: how many elements one round may place; StructureLib's autoPlaceBudget is 25 in a real game. */
    public final int survivalBudget;
    /** Survival only: how many rounds the player clicks. */
    public final int survivalRounds;

    public MachineSpec(String structure, String facing, String rotation, String flip, Map<String, String> cells,
        int blueprintCount, boolean survival, Map<String, String> standing, List<InputSpec> carry, int[] slices) {
        this(structure, facing, rotation, flip, cells, blueprintCount, survival, standing, carry, 0, slices);
    }

    public MachineSpec(String structure, String facing, String rotation, String flip, Map<String, String> cells,
        int blueprintCount, boolean survival, Map<String, String> standing, List<InputSpec> carry, int standingTier,
        int[] slices) {
        this(
            structure,
            facing,
            rotation,
            flip,
            cells,
            blueprintCount,
            survival,
            standing,
            carry,
            standingTier,
            slices,
            Integer.MAX_VALUE,
            DEFAULT_SURVIVAL_ROUNDS);
    }

    public MachineSpec(String structure, String facing, String rotation, String flip, Map<String, String> cells,
        int blueprintCount, boolean survival, Map<String, String> standing, List<InputSpec> carry, int standingTier,
        int[] slices, int survivalBudget, int survivalRounds) {
        this.survivalBudget = survivalBudget;
        this.survivalRounds = survivalRounds;
        this.standingTier = standingTier;
        this.structure = structure;
        this.facing = facing;
        this.rotation = rotation;
        this.flip = flip;
        this.cells = cells;
        this.blueprintCount = blueprintCount;
        this.survival = survival;
        this.standing = standing;
        this.carry = carry;
        this.slices = slices;
    }
}
