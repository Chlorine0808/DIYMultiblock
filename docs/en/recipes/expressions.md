# Expression Reference and Examples

This reference covers the operators, variables, functions, evaluation timing, and practical examples supported by DIY Multiblock!'s expression parser (`ExpressionParser`). Expressions work across recipe `amount`, `duration`, conditions, decorators, and NBT; structure performance multipliers, machine conditions, variables, and redstone outputs; and structure IO `chance` and `weights`.

## Related Documentation

- [Recipe JSON Reference](./format.md)
- [Conditions](./conditions.md)
- [Decorators](./decorators.md)
- [Structure JSON Reference](../structures/format.md)

---

## 1. Practical Examples

Start with these common patterns to see how expressions work in practice.

### Scaling Amounts by Tier or Fill Ratio

```json
{
  "name": "Diamonds by tier",
  "inputs":  [ { "item": "minecraft:iron_ingot", "amount": "tier * 8" } ],
  "outputs": [ { "item": "minecraft:diamond", "amount": "tier" } ],
  "duration": 200
}
```

Use `pow(2, tier - 1)` for exponential scaling, or `tier >= 5 ? tier * 2 : tier` to branch above a tier threshold.

```json
{
  "name": "Night smelting",
  "inputs":  [ { "energy": 10000, "perTick": true },
               { "item": "minecraft:coal", "amount": 1 } ],
  "outputs": [ { "fluid": "steam", "amount": "floor(1000 * (1.0 + energy_p * 0.5))" } ],
  "duration": 100
}
```

This outputs 1,000 mB at 0% energy fill and 1,500 mB at 100% fill. Writing `"amount": "energy_p < 0.2 ? 2 : 1"` on an input models a low-power penalty.

### Scaling by Usage Count with Bounds

```json
{
  "outputs": [ { "item": "reward", "amount": "min(100, floor(sqrt(recipe_count) * 5))" } ]
}
```

> [!NOTE]
> **Clamp upper and lower bounds explicitly in your expressions.** Use `min(...)` for a ceiling and `max(1, ...)` for a floor so extreme values never produce 0 or overflow.

### World Environment, Moon Phase, Chance, and Work

```json
{
  "name": "Moonstone",
  "inputs":  [ { "essentia": "Praecantatio", "amount": "8 - moon_phase" } ],
  "outputs": [ { "item": "moonstone", "amount": "moon_phase + 1" } ]
}
```

- Day/night switch: `time >= 0 && time < 12000 ? 5 : 1`
- Periodic wave: `1 + floor(sin(day * 0.1) * 3)` (for weather checks, [Conditions](./conditions.md) are simpler)
- Probabilistic output: `{ "item": "rare_drop", "amount": "chance(0.1 + tier * 0.05) ? 1 : 0" }` (for recipe-wide chance or bonus outputs, use [Decorators](./decorators.md))
- Dynamic work: `{ "duration": "max(20, floor(200 / (1.0 + tier * 0.2)))" }` (evaluated once at start by default; set `"durationPolicy": "perTick"` on the structure to re-evaluate every tick)

### Advancing Block NBT in Stages

```json
{
  "outputs": [
    { "symbol": "C", "block": "modid:altar", "nbt": [ "nbt('stage') += 1" ] },
    { "item": "stage_reward", "amount": "min(10, nbt('C', 'stage'))" }
  ]
}
```

Pass the symbol when reading (`nbt('C', 'stage')`), and omit it when writing to the output's own NBT.

### Stateful Machine Emitting Redstone

This structure heats up while running, cools down when idle, stops at `100` or above, and emits redstone above `80`:

```json
"variables": { "heat": 0 },
"periodic": [
  { "interval": 20, "actions": ["var('heat') = max(0, var('heat') + (is_running ? 4 : -2))"] }
],
"conditions": [ { "expression": "var('heat') < 100" } ],
"redstoneOutputs": [ { "signal": "var('heat') > 80 ? 15 : 0" } ]
```

This recipe counts completions and grants a bonus every 10th run (declare `runs` in the structure's `variables` first):

```json
"onComplete": "var('runs') += 1",
"outputs": [ { "item": "minecraft:diamond", "amount": "1 + (var('runs') % 10 == 9)" } ]
```

---

## 2. Operators and Precedence

- **Arithmetic**: `+`, `-`, `*`, `/`, `%` (remainder)
- **Power**: `^` / `**` (identical; same as `pow(a, b)`)
- **Power tower (tetration)**: `^^` (`a ^^ 3 = a ^ (a ^ a)`, same as `tetrate(a, n)`)
- **Comparison**: `==`, `!=`, `>`, `<`, `>=`, `<=`
- **Logical**: `&&` (AND), `||` (OR), `!` (NOT)
- **Ternary conditional**: `condition ? value_if_true : value_if_false`
- **Grouping**: `()`, `{}`

Comparison expressions (such as `day > 100`) evaluate to `1` (true) or `0` (false) and can be used directly in arithmetic (for example, `10 + (day > 100) * 5`).

### Associativity of Power and Power Tower

`^` (`**`) and `^^` are **right-associative**, with higher precedence than `*`, `/`, and unary minus:

| Expression | Parsed As | Value |
| :--- | :--- | :--- |
| `2 * 3 ^ 2` | `2 * (3 ^ 2)` | `18` |
| `2 ^ 3 ^ 2` | `2 ^ (3 ^ 2)` | `512` |
| `-2 ^ 2` | `-(2 ^ 2)` | `-4` |
| `2 ^ -1` | Signed exponents allowed | `0.5` |

> [!WARNING]
> **The usable range of `^^` is very small.** With base `2`, only heights up to `4` fit in a `double`; `2 ^^ 5`, `3 ^^ 4`, and `10 ^^ 3` overflow to `Infinity`. To prevent infinite loops on convergent bases (`<= e^(1/e) ≈ 1.4447`), height is capped at 64.

---

## 3. Built-In Variables (World and Constants)

> [!TIP]
> Right-click in the air with the **Scanner** in game to print all world variables at your position along with the biome name and ID. Click **[Save to file]** in chat or run `/dmb scan save` (OP only) to save the reading to `config/diymultiblock/scans/environment_<n>.txt`.

### Time and Calendar

- `day` / `total_days`: Total days elapsed
- `time`: Time of day (`0–23999`)
- `tick`: Total world ticks (raw Total World Time)
- `moon` / `moon_phase`: Moon phase (`0–7`; `0` = full moon, `4` = new moon)

### Coordinates and Dimension

- `x` / `y` / `z`: Coordinates where the expression evaluates (usually the controller; shifted inside `offset` conditions; the cell position inside structure IO `mappings`)
- `cell_x` / `cell_y` / `cell_z`: Offset from the anchor to the cell (valid only inside structure IO `mappings`; `0` elsewhere)
- `dimension`: Dimension ID (Overworld = `0`, Nether = `-1`, End = `1`)

### Weather, Environment, Light, and Space

- `is_day` / `is_night`: Whether it is day or night (`1` or `0`; always `0` in dimensions without a sky such as the End or Nether)
- `is_raining` / `is_thundering`: Whether it is raining or thundering (`1` or `0`)
- `temp` / `humidity`: Biome temperature (`0.0–2.0`) and humidity (`0.0–1.0`)
- `light` / `light_block` / `light_sky`: Combined light, block light, and sky light (`0–15`)
- `can_see_sky` / `can_see_void`: Whether the sky is visible from 1 block above the controller / whether it is empty from 1 block below down to `Y=0` (`1` or `0`; bedrock counts as empty)

### Recipe Progress, Miscellaneous, and Constants

- `recipe_tick`: Ticks elapsed since the current recipe started
- `progress_tick`: Raw tick progress of the current recipe
- `redstone_signal`: Redstone signal strength received directly by the controller (`0–15`)
- `seed` / `random_seed`: Evaluation seed for the current recipe session
- `world_seed`: World seed
- `facing`: Machine facing (`0`: down, `1`: up, `2`: north, `3`: south, `4`: west, `5`: east)
- `pi`: π (~3.14159), `e`: Euler's number (~2.71828)

---

## 4. Machine, Resource, and Structure Properties

### Resource Properties (Shared Across All 7 Types)

Replace `K` with `item`, `fluid`, `gas`, `energy`, `mana`, `essentia`, or `vis`:

| Form | Meaning |
|---|---|
| `K` / `K_stored` / `K_total` / `total_K` | Current stored amount |
| `K_max` / `K_capacity` / `total_K_max` / `total_K_capacity` | Capacity |
| `K_f` / `K_free` / `K_space` | Free capacity |
| `K_p` / `K_percent` | Fill ratio (`0.0–1.0`) |

Essentia and vis ports hold each aspect up to its tier's capacity. `essentia_max` and `vis_max` are therefore the sum, over the ports, of the capacity for one aspect times the number of aspects held. An empty port counts as one aspect.

Resource types with separate input and output sides (`item`, `fluid`, `gas`) also support directional forms (`energy`, `mana`, `essentia`, and `vis` share a single pool and have no directional forms):

| Form | Meaning |
|---|---|
| `K_in` / `K_out` | Stored amount on the input / output side |
| `K_f_in` / `K_f_out` | Free capacity on the input / output side (independent tanks; undirected `fluid_f` is `total capacity - total stored`) |

Pass 1 argument to query a specific item, fluid, gas, or aspect (passing the wrong number of arguments causes an error):

```text
fluid("water")        item("minecraft:stone")     essentia("ignis")
fluid_in("water")     item_out("minecraft:iron_ingot")
fluid_f_out("lava")   item_f_in("minecraft:coal")
```

| Resource Type | Forms That Accept an Argument |
|---|---|
| `item` | `item`, `item_in`, `item_out`, `item_f`, `item_f_in`, `item_f_out` |
| `fluid` / `gas` | `K`, `K_in`, `K_out`, `K_f_in`, `K_f_out` |
| `essentia` / `vis` | `K` only |
| `energy` / `mana` | None |

- **Energy notes**: `power` and `power_p` are aliases of `energy` and `energy_p`. `energy_per_tick` returns the sum of active `perTick` energy inputs.
- **Item notes**: Capacity is `slots × 64`, while `item_f` accounts for stack limits to return actual insertable space. Query slot counts with `item_slot()`, `item_slot_in()`, `item_slot_out()`, and `item_slot_empty()`.

### Statistics, State, and Structure Properties

- `recipe_count` / `count_recipe` / `recipeprocessed`: Total recipes processed
- `recipe_types_count` / `count_recipe_type` / `count_recipe_types` / `recipeprocessedtype`: Distinct recipe types processed
- `progress` / `progress_percent`: Current recipe progress (`0.0–1.0`)
- `tier` / `tier.<component>`: Tier of the machine (or a named component)
- `is_running`: Whether a recipe is running (`1` or `0`; `0` when stopped by redstone or machine conditions)
- `is_waiting`: Whether waiting for full outputs (`1` or `0`)
- `redstone`: Highest signal emitted by redstone output ports (`0–15`)
- `redstone_input`: Highest signal received by redstone input ports (`0–15`; returns the previous tick's value so referencing it inside `redstoneOutputs` does not loop)
- `timeplaced` / `timecontinue`: Ticks since placed / ticks running continuously
- `batch` / `batch_size` / `current_batch`: Current batch size (applied to amounts automatically; do not multiply by it)
- `speed_multi` / `speed_multiplier` / `multiplier_speed`: Speed multiplier
- `energy_multi` / `energy_multiplier` / `multiplier_energy`: Energy multiplier
- `slice_count` / `slice_count('name')`: Formed count of repeating layers (total or by name; `0` if undefined or no repeats). If no structure running the group defines that name, it still evaluates to `0` and logs a warning to `errors.txt` (the recipe still registers)

---

## 5. Function Reference

### Math Functions

- `abs(x)`, `sqrt(x)`, `cbrt(x)`, `pow(base, exp)`
- `min(a, b...)`, `max(a, b...)`, `clamp(val, min, max)`, `sign(x)` (`-1`, `0`, or `1`)
- `sin(x)`, `cos(x)`, `tan(x)`, `asin(x)`, `acos(x)`, `atan(x)`, `atan2(y, x)` (radians); `rad(deg)`, `deg(rad)`
- `floor(x)`, `ceil(x)` / `ceiling(x)`, `round(x)`
- `exp(x)`, `log(x)` / `ln(x)` (natural log), `log10(x)` (base-10 log), `log(x, base)` (custom base)
- `fact(n)` (factorial), `fact(n, k)` (k-fold factorial, e.g., `fact(10, 2) = 3840`), `tetrate(a, n)` (power tower)
- `perm(n, r)` / `npr(n, r)` / `permu(n, r)` / `permutation(n, r)` (permutations)
- `combi(n, r)` / `ncr(n, r)` / `combination(n, r)` (combinations)

Out-of-domain inputs (negative `sqrt`, `|x| > 1` for `asin`/`acos`, `x <= 0` or `base <= 0` or `base == 1` for `log`) return **`0`** without throwing an exception.

### Randomness and Noise

- `random()`: Random number from `0` (inclusive) to `1` (exclusive)
- `noise(scale)`: Smooth noise field in `[0, 1)` where nearby coordinates get similar values (clusters around `0.5`; see [Structure IO](../structures/structure-io.md#making-clumps-with-noisescale))
- `chance(x)`: Returns `1` with probability `x` (`0.0–1.0`), otherwise `0`

> [!IMPORTANT]
> **`random()` and `chance()` do not reroll on every evaluation.** They derive from the machine's evaluation seed (`random_seed`), so they stay constant within one run and change on the next run. Include `progress_tick` or `tick` to vary per tick. Exceptions: batched completion outputs roll once per batch item and sum the results, and per-position block decorators shift the seed per coordinate.

### World-Scanning Functions

- `can_see_sky(filter...)` / `can_see_void(filter...)`: Pass block IDs to treat as transparent. Special keywords `"strict"` (treat only the listed IDs as transparent, ignoring default light-passing blocks) and `"transparent"` (explicit default behavior) are supported. Both scan starting 1 block above / below the controller.
- `count_blocks(distance, filter...)`: Counts matching blocks inside a cube around the controller (excludes the controller itself; omitting filters counts all non-air blocks; max `distance` is `16`; unloaded chunks are skipped).

> [!IMPORTANT]
> **Results of these functions are cached for up to 20 ticks (1 second).** Surrounding block changes can take up to 1 second to take effect.

### Machine Variables (`var`)

- `var('name')`: Reads a variable declared in the structure's `variables` ([Structure JSON Reference](../structures/format.md#7-machine-variables-periodic-actions-and-redstone-io-advanced)).
- `var('name') = value` (`+=`, `-=`, `*=`, `/=` supported): Assigns to a variable. Assignments work only in recipe `onStart`, recipe `onComplete`, and structure `periodic` (reading works anywhere expressions are allowed). Writes execute on the server side only.

- Variable names must be a single string literal using lowercase letters, digits, and `_`, starting with a letter.
- Undeclared names return `0` and ignore assignments.
- Values are numeric only; assignments producing `NaN` or infinity, or dividing by `0` with `/=`, are ignored.
- Variables persist across world saves and reloads, **but are cleared when the structure breaks and reset to initial values when reformed**.

### NBT Access

- `nbt('key')` / `nbt('symbol', 'key')`: Reads NBT from the machine itself (or the TileEntity at a structure symbol). Use dots for nested paths (for example, `nbt('S', 'a.b.c')`). Inside the `nbt` lines of an item input, however, `nbt('key')` and `has_nbt('key')` without a symbol read the NBT of the item in the slot ([Checking Item NBT](./format.md#checking-item-nbt)). Inside the `nbt` lines of a block input, they read the NBT of the target block ([Checking Block NBT](./format.md#checking-block-nbt)). With a symbol, they read the structure position in both.
- `has_nbt('key')` / `has_nbt('symbol', 'key')`: Checks whether the key exists.
- **Writing (assignment)**: Write on the left side, such as `nbt('customData.level') = 7` or `nbt('display.Name') = 'Excalibur'` (`=`, `+=`, `-=`, `*=`, `/=`; intermediate compounds are created automatically). A right side that is only `nbt(...)`, such as `nbt('a') -= nbt('b')`, is evaluated as a number. If its value is a string or a compound, operators other than `=` write nothing. Writing through a symbol (`nbt('S', 'x') = 1`) is not allowed; writes target only the input or output carrying the expression.

#### Type Suffixes

Add a suffix to numeric literals to specify the NBT tag type (defaults to `double`). Use uppercase `L` for `long` to avoid confusion with the digit `1`. A suffix applies only to `=`: `+=`, `-=`, `*=`, and `/=` always write a `double`, regardless of the existing value's type or the right-hand side's type:

| Suffix | Type | Example |
|---|---|---|
| `b` / `B` | byte | `127b` |
| `s` / `S` | short | `32767s` |
| `i` / `I` | int | `2147483647i` |
| `L` | long | `9223372036854775807L` |
| `f` / `F` | float | `3.14159f` |
| `d` / `D` | double | `2.718281828d` |

---

## 6. Supported Fields and Evaluation Timing

| Field | Evaluation Timing |
|---|---|
| `duration` | On recipe start (every tick if structure sets `"durationPolicy": "perTick"`) |
| Input `amount` | When consumed (every tick for `perTick`, otherwise on recipe start) |
| Completion output `amount` | **On recipe start** (see note below) |
| `perTick` output `amount` | Every tick |
| `energy`, `mana`, and other resource amounts | Same as above (depends on input/output and `perTick`) |
| Output item `nbt` expressions | On output (uses machine stats from recipe start) |
| Recipe `chance` / output decorator `chance` | When rolled (recipe `chance` rolls once on completion; uses stats from start) |
| `condition` / `conditions` | On recipe start and every tick while running |
| Structure `speedMultiplier` | Every tick while running |
| Structure `batchMin` / `batchMax` | On recipe start |
| Structure `energyMultiplier` | Whenever a recipe references `energy_multi` |
| Recipe `onStart` | After recipe starts, once per batch item (conditions, batch, and amounts read pre-update values) |
| Recipe `onComplete` | After outputs are delivered, once per batch item; uses stats from start (runs even if `chance` fails; skipped on `abort`) |
| Structure `periodic` | Every `interval` ticks while formed (runs even when stopped) |
| Structure `redstoneOutputs` | Every 2 ticks while formed (immediately after `periodic`) |

> [!NOTE]
> **Completion outputs use the machine's stats from when the recipe started**, preserved across world saves and reloads. Raising a machine's tier mid-run does not alter outputs or decorator rolls of the in-progress recipe. (Per-tick resources, `condition`, and structure `speedMultiplier` are not frozen.)
>
> By contrast, current resource levels (`energy`, `energy_p`, etc.) and machine variables (`var('...')`) read their live values at evaluation time. Because output amounts are locked at start before `onStart` runs, `var()` inside an output amount reads the value before `onStart` updates it.
>
> Structure multipliers (`speedMultiplier`, etc.) can read other machine properties, **but cannot reference themselves**.

---

## 7. Structured Form (JSON Object Syntax)

Expressions can also be written as JSON objects. String form is recommended for hand-written files; use structured form for generated files or operations like `map_range` that have no string shorthand:

```json
"amount": { "type": "arithmetic", "operation": "*",
            "left":  { "type": "machine_property", "property": "tier" },
            "right": { "type": "constant", "value": 2 } }
```

| `type` | Required Keys | Meaning |
|---|---|---|
| `constant` | `value` (number) | Constant number. Must be finite: `NaN`, `Infinity`, and numbers too large for a `double` (such as `1e400`) cause a load error |
| `string_literal` | `value` (string) | String literal (for function arguments) |
| `machine_property` | `property` | Single machine property (`tier`, `energy`, etc.) |
| `world_property` | `property` | Single world property (`tick`, `moon_phase`, etc.) |
| `component_tier` | `component` | Component tier (`"glass"`, etc.) |
| `arithmetic` | `operation` (`+`, `-`, `*`, `/`, `%`), `left`, `right` | Arithmetic operation |
| `map_range` | `input`, `minIn`, `maxIn`, `minOut`, `maxOut` (optional `clamp`) | Linearly maps a value from one range to another |
| `nbt` | `key` (optional `default`, `symbol`) | Reads an NBT value (`default` used when missing) |
| `nbt_assignment` | `key`, `value` (optional `op`, default `"="`) | Writes to NBT |

```json
{ "type": "map_range", "input": { "type": "machine_property", "property": "energy_p" },
  "minIn": 0, "maxIn": 1, "minOut": 100, "maxOut": 20, "clamp": true }
```

```json
{ "type": "nbt_assignment", "key": "stored_power", "op": "+=",
  "value": { "type": "constant", "value": 1000 } }
```

`map_range` supports inverted output ranges (`minOut > maxOut`), and `"clamp": true` clamps results to the output range.

---

## 8. Common Mistakes, NEI Display, and Performance

### Common Mistakes

- **Quoting expressions**: In JSON, write expressions as strings, such as `"amount": "tier * 2"`.
- **Case and characters**: All variable names are lowercase (`tier`, not `Tier`), and operators and names must use standard ASCII characters.
- **Division by zero**: Dividing or taking a remainder by `0` (`/` or `%`) returns `0` rather than throwing an error. When dividing by a fill ratio or stored amount, guard against zero: `energy_p > 0 ? floor(1000 / energy_p) : 0`.
- **Writing `speed_multi` in `duration`**: Because the engine applies the speed multiplier every tick, **writing it in `duration` applies it twice**. (Energy works the opposite way: writing `energy_multi` in `energy` is intentional.)

Expression parse errors are logged in `logs/latest.log`.

### How Expressions Appear in NEI

- When a recipe's amount, `duration`, or condition references `tier`, `<` and `>` buttons appear beside the recipe name so players can preview calculated results **at the selected tier** (the raw expression remains in the tooltip). Tier-only conditions display in green when met and red when unmet.
- Preview evaluation covers expressions made only of `tier`, `tier.<component>`, numbers, and pure math functions (`speed_multi` and `energy_multi` evaluate as `1`). Expressions reading live machine state (variables, surroundings, stored resources) display as `?`. Constant-only expressions (such as `floor(200 / 2)`) fold to a number on load.

### Performance

Because expressions may evaluate every tick, avoid overly complex expressions. World-scanning functions cache results for up to 20 ticks, but calls with different arguments evaluate separately, so stacking many wide-radius `count_blocks` calls with different arguments increases tick cost.
