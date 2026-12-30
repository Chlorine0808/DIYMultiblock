package chlorine.diymultiblock.api.recipe.expression;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;

import chlorine.diymultiblock.api.modular.IPortType.Direction;
import chlorine.diymultiblock.api.modular.IPortType.Type;
import chlorine.diymultiblock.api.recipe.core.MachineVariables;
import chlorine.diymultiblock.api.recipe.expression.ResourceFunctionExpression.Mode;

/**
 * Registry for variables and functions used in ExpressionParser.
 */
public class ExpressionRegistry {

    private static final Map<String, Function<String, IExpression>> VARIABLE_REGISTRY = new HashMap<>();
    private static final Map<String, IFunctionFactory> FUNCTION_REGISTRY = new HashMap<>();
    private static final Set<String> WORLD_PROPERTIES = new TreeSet<>();
    // World properties that read the running machine or recipe; away from one they are 0.
    private static final Set<String> MACHINE_BOUND = new HashSet<>(
        Arrays.asList("recipe_tick", "progress_tick", "redstone_signal", "seed", "random_seed"));

    static {
        // --- World Properties ---
        registerWorldProperty("day");
        registerWorldProperty("total_days");
        registerWorldProperty("time");
        registerWorldProperty("moon_phase");
        registerVariable("moon", name -> new WorldPropertyExpression("moon_phase"));
        registerWorldProperty("x");
        registerWorldProperty("y");
        registerWorldProperty("z");
        registerWorldProperty("dimension");
        registerWorldProperty("light");
        registerWorldProperty("light_block");
        registerWorldProperty("light_sky");
        registerWorldProperty("temp");
        registerWorldProperty("humidity");
        registerWorldProperty("is_day");
        registerWorldProperty("is_night");
        registerWorldProperty("is_raining");
        registerWorldProperty("is_thundering");
        // Both spellings. can_see_sky() takes block ids to see through; the bare name is the
        // same test with no ids, and WorldPropertyExpression delegates to the function so
        // that stays true - answering it separately is what made the variable a constant 0.
        // Only the function was registered, so `can_see_sky == 1` was rejected as an unknown
        // variable even though the evaluation existed - the same two-hand-written-lists
        // failure the machine properties were driven off a single table to avoid.
        registerWorldProperty("can_see_sky");
        registerWorldProperty("can_see_void");
        registerWorldProperty("tick");
        registerWorldProperty("recipe_tick");
        registerWorldProperty("progress_tick");
        // Not "redstone": adding Type.REDSTONE auto-generates an expression under that
        // exact name, and the collision is silent - registration order decides which one
        // answers. The world property moved aside so the port type can have the name.
        // No alias is kept, because an alias would keep the collision.
        registerWorldProperty("redstone_signal");
        registerWorldProperty("seed");
        registerWorldProperty("world_seed");
        registerWorldProperty("random_seed");

        // --- Machine Properties ---
        // Driven from the definition table rather than repeated here. A name needs
        // both a definition and a registration to work, and keeping two hand-written
        // lists in step failed in both directions: names that parsed and then
        // silently evaluated to 0, and names that evaluated fine but were rejected
        // by the parser. Reading one from the other removes the failure mode.
        for (String property : MachinePropertyExpression.propertyNames()) {
            registerMachineProperty(property);
        }

        // --- Cell Properties ---
        // Where a pattern cell sits relative to its anchor. Driven off the same enum that
        // defines them, for the reason the machine properties are.
        for (String property : CellPropertyExpression.propertyNames()) {
            registerCellProperty(property);
        }

        // --- Constants ---
        registerVariable("pi", name -> ConstantExpression.PI);
        registerVariable("e", name -> ConstantExpression.E);

        // --- Functions ---
        // nbt('key') / nbt('a.b.c') — the machine's own NBT
        // nbt('S', 'key') / nbt('S', 'a.b.c') — the TileEntity at structure symbol S
        //
        // The target is an argument rather than part of the syntax, so every NBT
        // access reads the same way. The two-argument form used to be documented but
        // not implemented: the second argument was silently discarded and the symbol
        // was read as the key.
        registerFunction("nbt", (args, parser) -> readNbtAccess(args, parser, "nbt"));

        // has_nbt('key') / has_nbt('S', 'key') — presence rather than value.
        // nbt() answers 0 for an absent key, which is indistinguishable from a key
        // holding 0. That is harmless for >= but wrong for <=, where an absent key
        // would otherwise pass.
        registerFunction(
            "has_nbt",
            (args, parser) -> new NbtPresenceExpression(readNbtAccess(args, parser, "has_nbt")));

        // var('name') - the machine's own variables. A call rather than a bare name, so a pack's
        // variable can never collide with a name registered here later. One argument only: the
        // two-argument form is kept free for variables shared between machines.
        registerFunction("var", (args, parser) -> {
            if (args.size() != 1) {
                throw parser.error(
                    "var() takes one name, e.g. var('heat'). Other forms are reserved for variables shared between machines");
            }
            String name = stringArgument(args.get(0), parser, "var() name");
            if (!MachineVariables.isValidName(name)) {
                throw parser.error(
                    "var() name must be lowercase letters, digits and '_', starting with a letter - got '" + name
                        + "'");
            }
            return new VariableExpression(name);
        });

        // slice_count('body') - one repeat of the structure by name. The bare slice_count stays the
        // total of all repeats.
        registerFunction("slice_count", (args, parser) -> {
            if (args.size() != 1) throw parser.error("slice_count() takes one repeat name, e.g. slice_count('body')");
            return new SliceCountExpression(stringArgument(args.get(0), parser, "slice_count() name"));
        });

        // Named resource reads. Each row is (function name, kind, direction, amount
        // or space); the expression itself no longer needs a constant per
        // combination. Kinds that had no directional or space variants before
        // (essentia, vis) can gain rows here without touching any other file.
        registerResourceFunction("essentia", Type.ESSENTIA, Direction.BOTH, Mode.AMOUNT);
        registerResourceFunction("vis", Type.VIS, Direction.BOTH, Mode.AMOUNT);

        registerResourceFunction("fluid", Type.FLUID, Direction.BOTH, Mode.AMOUNT);
        registerResourceFunction("fluid_in", Type.FLUID, Direction.INPUT, Mode.AMOUNT);
        registerResourceFunction("fluid_out", Type.FLUID, Direction.OUTPUT, Mode.AMOUNT);
        registerResourceFunction("fluid_f_in", Type.FLUID, Direction.INPUT, Mode.SPACE);
        registerResourceFunction("fluid_f_out", Type.FLUID, Direction.OUTPUT, Mode.SPACE);

        registerResourceFunction("gas", Type.GAS, Direction.BOTH, Mode.AMOUNT);
        registerResourceFunction("gas_in", Type.GAS, Direction.INPUT, Mode.AMOUNT);
        registerResourceFunction("gas_out", Type.GAS, Direction.OUTPUT, Mode.AMOUNT);
        registerResourceFunction("gas_f_in", Type.GAS, Direction.INPUT, Mode.SPACE);
        registerResourceFunction("gas_f_out", Type.GAS, Direction.OUTPUT, Mode.SPACE);

        registerResourceFunction("item", Type.ITEM, Direction.BOTH, Mode.AMOUNT);
        registerResourceFunction("item_in", Type.ITEM, Direction.INPUT, Mode.AMOUNT);
        registerResourceFunction("item_out", Type.ITEM, Direction.OUTPUT, Mode.AMOUNT);
        registerResourceFunction("item_f", Type.ITEM, Direction.BOTH, Mode.SPACE);
        registerResourceFunction("item_f_in", Type.ITEM, Direction.INPUT, Mode.SPACE);
        registerResourceFunction("item_f_out", Type.ITEM, Direction.OUTPUT, Mode.SPACE);

        // Math Functions
        for (String mathFunc : MathFunctionExpression.SUPPORTED_FUNCTIONS) {
            registerFunction(mathFunc, (args, parser) -> {
                validateMathArgs(mathFunc, args, parser);
                return new MathFunctionExpression(mathFunc, args);
            });
        }

        // --- Vision Functions ---
        registerFunction(
            "can_see_sky",
            (args, parser) -> new VisionFunctionExpression(VisionFunctionExpression.Direction.SKY, args));
        registerFunction(
            "can_see_void",
            (args, parser) -> new VisionFunctionExpression(VisionFunctionExpression.Direction.VOID, args));

        // Item Slot Functions
        // Each keeps the name and the arguments it was written with: a running recipe saves the
        // call as text, and a name or an argument left out of that text is gone on reload.
        registerFunction(
            "item_slot",
            (args, parser) -> new ItemFunctionExpression(
                "item_slot",
                ItemFunctionExpression.FunctionType.SLOT_COUNT,
                null,
                args));
        registerFunction(
            "item_slot_in",
            (args, parser) -> new ItemFunctionExpression(
                "item_slot_in",
                ItemFunctionExpression.FunctionType.SLOT_COUNT,
                Direction.INPUT,
                args));
        registerFunction(
            "item_slot_out",
            (args, parser) -> new ItemFunctionExpression(
                "item_slot_out",
                ItemFunctionExpression.FunctionType.SLOT_COUNT,
                Direction.OUTPUT,
                args));
        registerFunction(
            "item_slot_empty",
            (args, parser) -> new ItemFunctionExpression(
                "item_slot_empty",
                ItemFunctionExpression.FunctionType.SLOT_EMPTY,
                null,
                args));

        // Environmental Functions
        // The distance is required: without one there is no cube to count, and the call only ever
        // answered 0.
        registerFunction("count_blocks", (args, parser) -> {
            if (args.isEmpty()) {
                throw parser.error("count_blocks() requires a distance, e.g. count_blocks(2, 'minecraft:stone')");
            }
            return new CountBlocksFunctionExpression(args);
        });
    }

    private static void registerResourceFunction(String name, Type kind, Direction direction, Mode mode) {
        registerFunction(name, (args, parser) -> {
            if (args.size() != 1) {
                throw parser.error(name + "() requires 1 argument (" + argumentHint(kind) + ")");
            }
            return new ResourceFunctionExpression(name, kind, direction, mode, args.get(0));
        });
    }

    /** What the single argument of a resource function names, for error messages. */
    private static String argumentHint(Type kind) {
        switch (kind) {
            case ITEM:
                return "item ID or OreDict";
            case FLUID:
                return "fluid name";
            case GAS:
                return "gas name";
            case ESSENTIA:
            case VIS:
                return "aspect name";
            default:
                return "resource name";
        }
    }

    public static IExpression getVariable(String name) {
        Function<String, IExpression> factory = VARIABLE_REGISTRY.get(name.toLowerCase());
        return factory != null ? factory.apply(name.toLowerCase()) : null;
    }

    public static IExpression createFunction(String name, List<IExpression> args, ExpressionParser parser) {
        IFunctionFactory factory = FUNCTION_REGISTRY.get(name.toLowerCase());
        return factory != null ? factory.create(args, parser) : null;
    }

    /**
     * Reads the argument form shared by the NBT accessors: a key, or a symbol and a
     * key. Both <code>nbt()</code> and <code>has_nbt()</code> take exactly this, so
     * the rule is defined once.
     *
     * @param name the function name, for error messages
     */
    private static NbtExpression readNbtAccess(List<IExpression> args, ExpressionParser parser, String name) {
        if (args.isEmpty()) throw parser.error(name + "() requires at least one argument");
        if (args.size() > 2) {
            throw parser.error(name + "() takes a key, or a symbol and a key - got " + args.size() + " arguments");
        }

        if (args.size() == 1) {
            return new NbtExpression(stringArgument(args.get(0), parser, name + "() key"), EvaluationValue.ZERO, '\0');
        }

        String symbol = stringArgument(args.get(0), parser, name + "() symbol");
        if (symbol.length() != 1) {
            throw parser.error(name + "() symbol must be a single character, got '" + symbol + "'");
        }
        return new NbtExpression(
            stringArgument(args.get(1), parser, name + "() key"),
            EvaluationValue.ZERO,
            symbol.charAt(0));
    }

    /**
     * Reads a function argument that has to be a literal string.
     *
     * @param what what the argument is, for the error message
     */
    private static String stringArgument(IExpression arg, ExpressionParser parser, String what) {
        if (arg instanceof StringLiteralExpression strExpr) {
            return strExpr.getStringValue();
        }
        throw parser.error(what + " must be a string literal, e.g. nbt('energy')");
    }

    /** Every registered function name, sorted. */
    public static List<String> functionNames() {
        return new ArrayList<>(new TreeSet<>(FUNCTION_REGISTRY.keySet()));
    }

    public static void registerVariable(String name, Function<String, IExpression> factory) {
        VARIABLE_REGISTRY.put(name.toLowerCase(), factory);
    }

    public static void registerWorldProperty(String name) {
        registerVariable(name, WorldPropertyExpression::new);
        WORLD_PROPERTIES.add(name.toLowerCase());
    }

    /** The world properties that mean something at any place, sorted: what the environment scanner shows. */
    public static List<String> environmentNames() {
        List<String> names = new ArrayList<>(WORLD_PROPERTIES);
        names.removeAll(MACHINE_BOUND);
        return names;
    }

    public static void registerMachineProperty(String name) {
        registerVariable(name, MachinePropertyExpression::new);
    }

    public static void registerCellProperty(String name) {
        registerVariable(name, CellPropertyExpression::new);
    }

    public static void registerFunction(String name, IFunctionFactory factory) {
        FUNCTION_REGISTRY.put(name.toLowerCase(), factory);
    }

    /**
     * Checks a math call's arguments.
     * <p>
     * Takes the arguments rather than their count so a value written down can be refused here too.
     * Only a literal can be: an expression is whatever the machine makes it, and refusing that
     * would have to happen mid-tick.
     */
    private static void validateMathArgs(String name, List<IExpression> args, ExpressionParser parser) {
        int argCount = args.size();

        if (name.equals("noise")) {
            if (argCount != 1) {
                throw parser.error("noise() requires 1 argument (how many blocks across one blob is)");
            }
            IExpression scale = args.get(0);
            if (scale instanceof ConstantExpression && scale.evaluateDouble(null) < ValueNoise.MIN_SCALE) {
                throw parser.error(
                    "noise() was given a scale of " + scale
                        + ", and a scale is a length in blocks. One block is the finest lattice there is - "
                        + "that is random() - so anything at or below it has nothing further to mean");
            }
            return;
        }

        if (name.equals("pow") || name.equals("tetrate")
            || name.equals("min")
            || name.equals("max")
            || name.equals("atan2")
            || name.equals("npr")
            || name.equals("ncr")
            || name.equals("perm")
            || name.equals("permu")
            || name.equals("permutation")
            || name.equals("combi")
            || name.equals("combination")) {
            if (argCount < 2) throw parser.error(name + "() requires at least 2 arguments");
        } else if (name.equals("log") || name.equals("fact")) {
            // fact(n) is n!, fact(n, k) the n-tuple factorial - the same optional-second-argument
            // shape log() already has, rather than a second name that would make fact(n, 1) and
            // fact(n) two spellings of one thing.
            if (argCount < 1 || argCount > 2) throw parser.error(name + "() requires 1 or 2 arguments");
        } else if (name.equals("clamp")) {
            if (argCount < 3) throw parser.error(name + "() requires at least 3 arguments");
        } else if (name.equals("random")) {
            if (argCount != 0) throw parser.error(name + "() takes no arguments");
        } else {
            if (argCount != 1) throw parser.error(name + "() requires exactly 1 argument");
        }
    }

    @FunctionalInterface
    public interface IFunctionFactory {

        IExpression create(List<IExpression> args, ExpressionParser parser);
    }
}
