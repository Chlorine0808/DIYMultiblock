# Structure JSON Reference

This reference documents the JSON format for defining multiblock machine structures, performance multipliers, machine conditions, side structures, and repeating layers. Place definition files directly under `config/diymultiblock/structures/`.

## Related Documentation

- [Machine Editor](../workflow/editor.md) — Edit structures with forms and a 3D preview
- [Commands, Auto-Reload, and Config Management](../workflow/commands-and-reload.md) — `/dmb reload`, auto-reload, `errors.txt`, and first-launch examples
- [Structure IO Reference](./structure-io.md) — Use the same `layers` / `mappings` syntax to treat block arrangements as recipe inputs or outputs
- [Conditions](../recipes/conditions.md) — Condition types supported in `conditions`
- [Expression Reference and Examples](../recipes/expressions.md) — Variables and functions usable in multipliers and machine variables

---

## 1. File Structure and Registration Rules

Each file can contain either a single structure object or an array of structure objects.

- **Comments**: Use the `"_comment"` key (ignored on load). While the JSON loader skips `//` and `/* */` comments, **the Machine Editor cannot open files containing them**, so `"_comment"` is recommended.
- **Shared mappings (`default`)**: Defining an object with `"name": "default"` shares its `mappings` across every structure in the same file. If a structure defines the same symbol in its own `mappings`, the structure's mapping takes priority.

### Registration Validation Rules

A structure is registered only if it passes all of the following checks. Failed structures are skipped and recorded in `structures/errors.txt` and `dump/load_errors.json`.

- Every layer has the same number of rows as the first layer, and every row has the same length as the first row.
- Every symbol other than space, `_`, and `Q` has a mapping in `mappings` or `default`.
- The structure contains exactly 1 controller `Q`.
- Each entry in `requirements` has a `min` of 0 or more and a `max` no less than `min`.
- `name` is present and unique across all files (if two structures share a `name`, **neither is registered** and both are logged in `errors.txt`; if `name` is missing, only that structure is skipped).

---

## 2. Top-Level Properties

### Basic Properties

| Property | Type | Description |
| :--- | :--- | :--- |
| `name` | String | Structure identifier (required, unique) |
| `displayName` | String | Display name for the machine (optional) |
| `icon` | String | Item NEI uses to represent this machine on the recipe group tab and beside recipe names. Defaults to the Blueprint |
| `recipeGroup` | String / Array | Matching recipe group(s). Defaults to `"default"` |
| `mappings` | Object | Maps character symbols to blocks ([§3](#3-mappings-and-reserved-symbols)) |
| `layers` | Array | Vertical layers of the structure from top to bottom. Each entry is an array of row strings, `{ "rows": [...] }`, or a repeating set |
| `requirements` | Array / Object | Required port counts for structure formation ([§4](#4-requirements-and-external-connections)) |
| `tintColor` | String | Machine tint color (for example, `#FF0000`) |
| `tier` | Integer | Currently unused. The machine's tier is the lowest of its component tiers, or 1 if it has none |
| `speedMultiplier` | Float / Expression | Processing speed multiplier (default: `1.0`; [§5](#5-performance-multipliers-and-progress-display-advanced)) |
| `energyMultiplier` | Float / Expression | Energy consumption multiplier (default: `1.0`) |
| `batchMin` | Integer / Expression | Minimum recipe batch size (default: `1`) |
| `batchMax` | Integer / Expression | Maximum recipe batch size (default: `1`) |
| `modVersion` | String | Migration version written automatically on export. Do not set manually |

### Advanced Properties

| Property | Type | Description |
| :--- | :--- | :--- |
| `durationPolicy` | String | Evaluation timing for expression-based recipe `duration` (`onStart` or `perTick`, default: `onStart`) |
| `dynamic` | Boolean | Recalculates per-tick energy and mana totals reported by the running recipe every tick. Enabled automatically when any of `speedMultiplier`, `energyMultiplier`, `batchMin`, or `batchMax` is an expression |
| `defaultFacing` | String | Default structure facing (`UP` or `DOWN`) for the controller. Defaults to horizontal |
| `externalPorts` | Array (symbols) | Symbols allowed to connect externally ([§4](#4-requirements-and-external-connections)) |
| `inputOnly` / `outputOnly` / `bothOnly` | Array (symbols) | Pins side IO for the listed symbols ([§4](#4-requirements-and-external-connections)) |
| `conditions` | Array / Object | Machine-wide operating conditions ([§6](#6-machine-conditions)) |
| `conditionPolicy` | String | Behavior when `conditions` break mid-recipe (`pause` or `abort`, default: `pause`) |
| `variables` | Object | Machine variables and initial values ([§7](#7-machine-variables-periodic-actions-and-redstone-io-advanced)) |
| `periodic` | Array | Variable assignments executed every N ticks ([§7](#7-machine-variables-periodic-actions-and-redstone-io-advanced)) |
| `redstoneOutputs` | Array | Signal strengths for redstone output ports ([§7](#7-machine-variables-periodic-actions-and-redstone-io-advanced)) |
| `tierStructures` | Array | Side structures that raise component tiers or counts ([§8](#8-tier-boosts-with-tierstructures-advanced)) |

---

## 3. Mappings and Reserved Symbols

`mappings` links character symbols in `layers` to block IDs. In every format, a port is accepted only at symbols that explicitly include that port block (a single fluid port `diymultiblock:fluid_output` does not satisfy a multi fluid port `diymultiblock:fluid_output_x2`, and an item port cannot stand in for a fluid port).

Symbols are case-sensitive: `F` and `f` are two different symbols.

### String Form

`"F": "diymultiblock:casing_plain:*"` (use `*` as a wildcard for metadata)

### Object Form (With Port Index `index`)

```json
"S": {
  "block": "diymultiblock:casing_plain:0",
  "index": 1
}
```

- Specify the block with `block` (or `id`).
- `index` assigns a port number to ports placed at this symbol so recipes and `redstoneOutputs` can target them by `index`. You can also use `index` in `blocks` and tier mappings (not in string or array forms).
- `max` count limits are not supported here and are ignored.

### Multiple Candidates

```json
"A": {
  "blocks": [
    "diymultiblock:casing_plain:0",
    "diymultiblock:casing_reinforced:0"
  ]
}
```

Entries in `blocks` can also be objects specifying the block ID with `id`:

```json
"A": {
  "blocks": [
    { "id": "diymultiblock:casing_plain:0" },
    { "id": "diymultiblock:casing_reinforced:0" }
  ]
}
```

> [!WARNING]
> If you omit `id` in an object entry, **that candidate is silently ignored without an error**. Because the remaining candidates still allow the structure to form, this appears as one specific block not being recognized.

### Per-Component Tiers

Assign tiers per component based on which block the player builds with. Define this inside `mappings`, not at the top level.

```json
"mappings": {
  "G": {
    "component": "glass",
    "tiers": {
      "minecraft:stained_glass:0": 1,
      "minecraft:stained_glass:1": 2
    }
  },
  "C": {
    "component": "casing",
    "tiers": {
      "diymultiblock:casing_reinforced:0": 1,
      "diymultiblock:casing_reinforced:1": 2,
      "diymultiblock:casing_reinforced:2": 3
    }
  }
}
```

- `component` names the component, and `tiers` maps each block ID to its tier value.
- If a recipe specifies `"tier": { "glass": 2 }`, it runs only on a machine built with `minecraft:stained_glass:1` in the example above.
- The structure forms with any defined tier. For blueprint tier selection and survival building behavior, see [Player Guide](../gameplay/README.md#1-building-machines-and-blueprints).

### Reserved Symbols

The following three symbols are reserved and cannot be overridden in `mappings`:

| Symbol | Meaning | Description | Usable in Recipe `"symbol"`? |
| :--- | :--- | :--- | :--- |
| `Q` | Controller | Exactly 1 is required per structure (except side structures) | ✅ |
| `_` | Air | Requires an air block | ✅ |
| (space) | Any | Ignored during validation | ❌ Load error |

Recipes can reference cells inside a structure only through `"symbol"` (`block` and `structure` IO, `per_position_probability`, `random_block_output`, `harvest_block`, and `nbt` expressions). Because space coordinates are not recorded when a structure forms, referencing a space in a recipe causes a load error.

> [!WARNING]
> **Placing a block on `_` breaks the machine.** Because `_` requires air for the structure to remain valid, outputting a block to `_` causes the next structure check to fail. (It is not a load error because reading `_` coordinates for particles or checks is valid.)

---

## 4. Requirements and External Connections

### Requirements (`requirements`)

Define how many ports of each type the structure must contain.

Write `requirements` as an array or as an object keyed by port type (a plain number acts as `min`):

```json
"requirements": [
  { "type": "energyInput", "min": 1 },
  { "type": "itemOutput", "min": 2 }
]
```

```json
"requirements": {
  "energyInput": { "min": 1 },
  "itemOutput": 1,
  "fluidInput": { "min": 1, "max": 4 }
}
```

Valid types are `itemInput`, `itemOutput`, `fluidInput`, `fluidOutput`, `energyInput`, `energyOutput`, `manaInput`, `manaOutput`, `gasInput`, `gasOutput`, `essentiaInput`, `essentiaOutput`, `visInput`, `visOutput`, `redstoneOutput`, and `redstoneInput`. Unknown type names log a warning in `logs/latest.log` and are ignored.

### External Connections (`externalPorts` / `inputOnly` / `outputOnly` / `bothOnly`)

List any symbols where players may connect external pipes or cables in `externalPorts`.

```json
"externalPorts": ["E", "I"],
"inputOnly":  ["I"],
"outputOnly": ["O"]
```

| Key | Meaning |
|---|---|
| `externalPorts` | Symbols that allow external connections. Players can toggle each side's IO with a Wrench |
| `inputOnly` | Pins the symbol to input only (cannot be changed with a Wrench) |
| `outputOnly` | Pins the symbol to output only |
| `bothOnly` | Pins the symbol to both input and output |

- `inputOnly`, `outputOnly`, and `bothOnly` are **separate lists** from `externalPorts`. To allow external connections while pinning direction, include the symbol in both lists.

---

## 5. Performance Multipliers and Progress Display (Advanced)

### Writing Multipliers as Expressions

`speedMultiplier`, `energyMultiplier`, `batchMin`, and `batchMax` accept [expressions](../recipes/expressions.md) in place of numbers. Expressions can read machine state such as `tier`, `energy`, and `item("...")`.

```json
"speedMultiplier": "1 + tier * 0.25",
"batchMax": "clamp(floor(energy / 10000), 1, 8)"
```

| Field | Evaluation Timing |
|---|---|
| `speedMultiplier` | Every tick while running |
| `batchMin` / `batchMax` | When a recipe starts (determining batch size) |
| `energyMultiplier` | Whenever a recipe reads `energy_multi` |

> [!WARNING]
> **A multiplier cannot reference itself.** Because `speed_multi` is the evaluated result of `speedMultiplier`, `"speedMultiplier": "speed_multi * 2"` creates a circular reference. A circular factor falls back to its neutral value (`1.0` for multipliers, `1` for batch) and logs an error once in `logs/latest.log`. Referencing a different factor (such as `"speedMultiplier": "energy_multi"`) works.

### `durationPolicy`

Controls when expression-based recipe `duration` values are evaluated (numeric `duration` values are unaffected).

| Value | Behavior |
|---|---|
| `onStart` (default) | Evaluated once when the recipe starts and fixed for the run |
| `perTick` | Re-evaluated every tick. Use this when duration should react to changing conditions such as weather or moon phase |

> [!CAUTION]
> With `perTick`, the denominator of the progress bar changes dynamically. If the duration drops below the work already completed, the recipe finishes immediately.

`durationPolicy` is separate from `dynamic`. The `dynamic` flag only re-sums per-tick energy and mana reported by the running recipe; it does not change when multipliers are evaluated.

### Progress Display

The controller GUI and WAILA display recipe progress as a percentage and `elapsed / total` seconds (for example, `45% (4.5 / 10.0 s)`). Seconds are calculated by dividing work by the current `speedMultiplier`, so both numbers shift if the multiplier changes. If the multiplier is `0` or less and progress stops, it displays `- / -`.

---

## 6. Machine Conditions

Add `conditions` at the top level of a structure definition to stop the entire machine regardless of the active recipe. If there is only one condition, you can write a single object instead of an array.

```json
{
  "name": "rain_collector",
  "conditions": [
    { "weather": "RAIN" }
  ],
  "conditionPolicy": "abort",
  "layers": [ "..." ]
}
```

```json
"conditions": { "weather": "RAIN" }
```

- Machine conditions support the same condition types as recipes (weather, biome, dimension, block, coordinate offsets, expressions, and logical operators; see [Conditions](../recipes/conditions.md)).
- Use expressions to inspect the machine's own state (for example, `{ "expression": "energy > 1000" }`).
- Multiple conditions are combined with **AND**: the machine stops if any condition fails. Wrap conditions in `or` when any one condition is enough:

```json
"conditions": [ { "or": [ { "weather": "RAIN" }, { "weather": "THUNDER" } ] } ]
```

### When a Condition Breaks Mid-Recipe (`conditionPolicy`)

| Value | Behavior |
|---|---|
| `pause` (default) | Resumes where it left off once conditions pass again. Consumed inputs are not lost |
| `abort` | Cancels the recipe. **Consumed inputs are not refunded** |

A structure's `conditionPolicy` does not apply when energy or another resource runs out mid-run. The [recipe's `conditionPolicy`](../recipes/format.md#running-out-mid-run) decides that.

An unknown `conditionPolicy` value logs a warning and falls back to `pause`.

> [!WARNING]
> **Unparseable conditions are dropped rather than treated as false.** Check `structures/errors.txt` or look for `"Dropping a machine condition"` in the log. The structure still registers with the remaining valid conditions.

Condition text in the GUI is translated using the client's language setting and supports custom translations via `"description"`. See [Conditions](../recipes/conditions.md#5-player-display-text-and-custom-descriptions-advanced).

---

## 7. Machine Variables, Periodic Actions, and Redstone IO (Advanced)

### `variables` — Declaring Machine Variables

```json
"variables": { "heat": 0, "stage": 1 }
```

Keys are variable names and values are numeric initial values. Only declared names exist; reading an undeclared name with `var('name')` returns `0` and logs a warning once. For reading and writing details, see [Expression Reference and Examples](../recipes/expressions.md#machine-variables-var).

| Event | Variable Behavior |
|---|---|
| Structure forms | Initialized to their initial values |
| World saved and reloaded | Values are preserved |
| Structure breaks | Values are cleared |
| `variables` changed via `/dmb reload` | Remaining variables keep their values, added variables start at their initial values, and removed variables are discarded |

### `periodic` — Assigning Every N Ticks

```json
"periodic": [
  { "interval": 20, "actions": ["var('heat') = max(0, var('heat') - 1)"] }
]
```

| Key | Default | Meaning |
|---|---|---|
| `interval` | `20` | Execution interval in ticks. Minimum is `2`; lower values log a warning and are raised to `2` |
| `actions` | Required | One `var()` assignment expression or an array of them, executed in order |

`periodic` runs whenever the machine is formed, **even while stopped by redstone or machine conditions**. This prevents a machine stopped by `var('heat') < 100` from locking up permanently without cooling down.

To heat up only while a recipe runs, read machine state such as `"var('heat') += is_running * 2"`. To vary heat per recipe, set a variable in the recipe's `onStart` and read it in `periodic`.

### `redstoneOutputs` — Redstone Output Ports

```json
"redstoneOutputs": [
  { "signal": "var('heat') > 80 ? 15 : 0", "index": 1 },
  { "signal": "floor(energy_p * 15)", "color": "red", "strong": true },
  { "signal": "is_running * 15" }
]
```

| Key | Default | Meaning |
|---|---|---|
| `signal` | Required | Expression for signal strength, truncated and clamped to `0–15` |
| `index` | Unset | Targets only ports whose mapping has this `index` |
| `color` | Unset | Targets only ports painted this color (`red`, `light_blue`, etc.) |
| `strong` | `false` | When `true`, also emits strong power through adjacent blocks |

- Each Redstone Output Port (`diymultiblock:redstone_output`) uses the **first matching entry** in the list. A port matching no entry outputs `0`. An entry with neither `index` nor `color` matches every port, so place it last as a default.
- Evaluated every 2 ticks immediately after `periodic` while the machine is formed (even when stopped).
- Emits vanilla weak redstone power on all 6 sides. When disconnected from the machine (broken, unloaded, or removed from the structure), the signal drops to `0` within 10 ticks.
- Read the highest emitted signal with `redstone`, and require a port with `redstoneOutput` in `requirements`.
- Recipe `redstone` outputs can also drive the same ports; if both emit, the stronger signal wins ([Recipe JSON Reference](../recipes/format.md#redstone-io)).

### Redstone Input Ports

A Redstone Input Port (`diymultiblock:redstone_input`) receives signals from all sides.

- `redstone_input` returns the highest signal (`0–15`) received across all redstone input ports on the machine and is readable in `periodic`, `conditions`, recipe conditions, and `redstoneOutputs` (use `redstone_signal` for signal directly on the controller).
- Require a port with `redstoneInput` in `requirements`. Recipe `redstone` inputs also read these ports.

---

## 8. Tier Boosts with `tierStructures` (Advanced)

Building side structures around the main machine can raise a component's tier or count.

```json
"tierStructures": [
  {
    "name": "coolant_tower",
    "tier": 2,
    "component": "cooling",
    "mode": "tier",
    "offsets": [
      [3, 0, 0],
      { "target": [-3, 0, 0], "anchor": "C" }
    ]
  }
]
```

| Key | Default | Meaning |
|---|---|---|
| `name` | Required | Side structure name. Entries without `name` are skipped without error. Referenced side structures load even without a controller `Q`; placing `Q` acts as an anchor marker |
| `tier` | `1` | Tier granted when formed (not used in `mode: "count"`) |
| `component` | `"structure"` | Component name whose tier increases |
| `mode` | `"tier"` | `"tier"` raises the tier; `"count"` counts the placement spots that formed (1 per spot; the `tier` value is not added). Read either in expressions with `component_tier('component name')`. To scale the count, multiply in the expression, such as `component_tier('cooling') * 2` |
| `offsets` | None | Placement spots relative to the main controller (multiple allowed) |

The blocks and ports of a formed side structure count as part of the machine, and a recipe's `symbol` also matches cells with the same symbol in the side structure. A side structure that does not form adds none of its blocks or ports, even where part of it matched.

A component's tier is the lowest tier among the cells with that component name. When a side structure for the same component forms, its value replaces the component's tier. The machine's tier (`tier` in expressions) is the lowest of all component tiers, and a `mode: "count"` value is also included in that minimum.

### `offsets` and Anchor Cells (`anchor`)

Each entry in `offsets` uses one of two forms:

- **Array `[right, up, back]`**: Position counted from the controller as seen facing the controller. Rotates automatically with the machine's facing.
- **Object `{ "target": [right, up, back], "anchor": "C" }`**: Also chooses which symbol of the side structure sits on the spot. If that symbol appears multiple times, the first occurrence is used (top layer, front row, left column first).

The anchor cell of the side structure is chosen in this order:

1. The cell of the specified `anchor` symbol.
2. Otherwise, the side structure's `Q` cell (this `Q` is only a marker; it is not checked during formation and neither NEI nor blueprints place anything there).
3. If there is no `Q`, the bottom-left-front corner.

For example, if `coolant_tower` is defined top-to-bottom as `G`, `C`, `B` (1 block per layer), `[3, 0, 0]` places `B` 3 blocks right of `Q` so the tower starts at `Q`'s height, whereas `{ "target": [-3, 0, 0], "anchor": "C" }` places `C` 3 blocks left of `Q` so the tower starts 1 block lower.

- Entries with fewer than 3 coordinates are skipped without error.
- If `anchor` is not a single character (such as the old `[0, 1, 0]` format), loading fails and the structure is not registered. If `anchor` names a symbol absent from the side structure, it is recorded in the error list and that spot never forms.

### Worked Examples of Counting `offsets`

Each spot specifies how many blocks right, up, and back to move from controller `Q` while facing it. The side structure's anchor cell lands on that spot. In the two examples below, the side structure is a one-block pillar `B` without `Q`, so the anchor cell is `B` itself. The main structure occupies one block around `Q` on every side, so a value of 3 leaves a one-block gap next to it.

**L shape**: one pillar 3 blocks right and one 3 blocks back. The figure is a top view with the front at the bottom; the column headings are distances to the right.

```text
Right -1  0  1  2  3
    .  B  .  .  .   back 3  ← [0, 0, 3]
    .  .  .  .  .   back 2
    C  C  C  .  .   back 1
    C  Q  C  .  B   back 0  ← [3, 0, 0]
    C  C  C  .  .   back -1
```

```json
[
  {
    "name": "l_shaped_demo",
    "mappings": { "C": "minecraft:iron_block" },
    "layers": [
      { "rows": ["CCC", "CQC", "CCC"] }
    ],
    "tierStructures": [
      {
        "name": "l_shaped_pillar",
        "component": "booster",
        "mode": "count",
        "offsets": [
          [3, 0, 0],
          [0, 0, 3]
        ]
      }
    ]
  },
  {
    "name": "l_shaped_pillar",
    "mappings": { "B": "minecraft:gold_block" },
    "layers": [
      { "rows": ["B"] }
    ]
  }
]
```

Because `mode` is `"count"`, `component_tier('booster')` is 2 when both spots have a pillar and 1 when only one does.

**Left-right pair**: pillars 3 blocks to the left and right of `Q`. Right is positive and left is negative, so flipping the sign of the first value of the right spot gives the left spot (the Machine Editor's "+ spot" button adds the flipped spot the same way).

```text
Right -3  -2  -1   0   1   2   3
    B   .   C   Q   C   .   B   back 0
```

```json
[
  {
    "name": "twin_demo",
    "mappings": { "C": "minecraft:iron_block" },
    "layers": [
      { "rows": ["CCC", "CQC", "CCC"] }
    ],
    "tierStructures": [
      {
        "name": "twin_pillar",
        "component": "booster",
        "mode": "count",
        "offsets": [
          [3, 0, 0],
          [-3, 0, 0]
        ]
      }
    ]
  },
  {
    "name": "twin_pillar",
    "mappings": { "B": "minecraft:gold_block" },
    "layers": [
      { "rows": ["B"] }
    ]
  }
]
```

In both examples, turning the machine turns the whole picture around `Q`.

### In-Game Display

- **WAILA**: Formed machines display each component's tier (for example, `Tiers: booster 2, casing 3`).
- **NEI**: Side structures without `Q` do not get their own page; instead, the main structure's page shows a slider for the component and a note such as `Tier: booster 2 if … stands at 1 of 2 spots` (`tier` mode places qualifying side structures on all `offsets`; `count` mode places the chosen count starting from the first offset). Checking uses of blocks in a side structure also opens the main machine's page.
- **Blueprints**: The blueprint configuration screen adds a row for the component and builds/previews the selected tier's side structures.

---

## 9. Repeating Layers (`repeat`)

Adding `repeat` to a layer lets the machine form with that layer stacked anywhere from `min` to `max` times in a row. This lets you define variable-height machines such as chimneys or blast furnaces in one structure file.

```json
{
  "name": "tall_furnace",
  "layers": [
    { "rows": ["CCC", "CCC", "CCC"] },
    { "name": "body", "rows": ["CCC", "C_C", "CCC"], "repeat": { "min": 1, "max": 8 } },
    { "rows": ["CIC", "OQE", "CCC"] }
  ],
  "speedMultiplier": "1 + 0.5 * (slice_count - 1)"
}
```

| Key | Type | Description |
| :--- | :--- | :--- |
| `repeat.min` | Integer | Minimum count (`>= 0`, default `1`). Setting `0` allows the machine to form without this layer |
| `repeat.max` | Integer | Maximum count (`>= min` and `>= 1`, no upper cap; defaults to `min`) |

- Layers extend along the `layers` axis (vertically for horizontal machines, or along depth when `defaultFacing` is `UP` or `DOWN`). Surrounding layers shift accordingly.
- If the built stack fits within `min`–`max`, the machine forms with the largest valid count. Machines test counts from the largest down, every tick while unformed and every 5 ticks once formed, so wide ranges increase load and check cost.
- Read the formed count in expressions with `slice_count` (total across all repeats) or `slice_count('body')` (by name). Structures without repeats return `0`. If a structure's own expression names a repeat it does not have, it reads `0` and a warning is logged to `errors.txt`.

### Multiple Repeats and Repeating Sets

A structure can have multiple repeating layers. To repeat several layers together as one unit, place a set object with `name`, `repeat`, and `layers` inside `layers`:

```json
"layers": [
  { "rows": ["CCC", "CCC", "CCC"] },
  { "name": "body", "rows": ["CCC", "C_C", "CCC"], "repeat": { "min": 1, "max": 4 } },
  { "name": "coil", "repeat": { "min": 0, "max": 3 }, "layers": [
    { "rows": ["GGG", "G_G", "GGG"] },
    { "rows": ["CCC", "C_C", "CCC"] }
  ] },
  { "rows": ["CIC", "OQE", "CCC"] }
]
```

- Repeating layers and repeating sets are both referred to as repeats and distinguished by `name`. Only layers referenced by repeats, sets, or `slice_count('...')` need a `name`.
- Earlier repeats prefer larger counts first during matching.
- If total combinations (the product of `max - min + 1` across repeats) exceed 1,024, even with a single repeat, a warning about a possible heavy load is logged to `errors.txt` (the structure still registers). This overhead continues even after the structure forms, because the machine still tests combinations from largest to smallest every 5 ticks.
- If adjacent repeats can produce identical shapes, a warning is also logged to `errors.txt` (the structure still registers; separate them with a distinct layer in between).
- The following cause load errors:
  - A repeating layer or set contains controller `Q`
  - `min < 0`, `max < min`, or `max < 1`
  - Two or more repeats share the same `name`
  - A set lacks `repeat`, is empty, contains a nested set, or contains a layer with its own `repeat`

> [!NOTE]
> - Blueprint holograms and auto-building use the layer counts chosen in the blueprint GUI. The NEI structure page shows sliders per repeat (for example, `Repeats: body x1-8`), and WAILA displays the formed counts.
> - When referencing coordinates in Structure IO, anchor to cells before repeating layers (cells after a repeating layer shift with the layer count; symbol-based references work regardless of count).
> - Setting `repeat` on a `tierStructures` side structure always matches at its `min` count.
