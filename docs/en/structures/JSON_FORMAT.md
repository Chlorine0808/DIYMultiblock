# Structure System: JSON Format Reference

This reference describes the JSON format used to define multiblock structures. Files should be placed in `config/diymultiblock/structures/`.

## Related Documentation

- [Structure IO](./STRUCTURE_IO.md) — the same `layers` / `mappings` vocabulary used to make a
  whole arrangement of blocks one recipe input or output. Files live in
  `config/diymultiblock/structure_io/`. **The reserved symbols differ slightly**: `Q` there is the
  default anchor rather than a fixed controller.
- [Expression Reference](../recipes/EXPRESSION_REFERENCE.md) — the names a performance modifier expression can use
- [Machine Conditions](../machinery/MACHINE_CONDITIONS.md) — how to write `conditions`

---

## 1. File Structure
A file can contain a single object or an array of objects.
It may hold `//` and `/* */` comments, which loading skips (ignore the errors VS Code and other editors show for them).
The machine editor cannot open a file with such comments. For a note it keeps, write a `"_comment"` key in a structure, as the example machines do; loading ignores it.
A special object named `default` can be used to define shared mappings. Every structure in the same file takes them; a structure's own mapping for the same symbol wins.

## 2. Main Properties

| Property | Type | Description |
| :--- | :--- | :--- |
| `name` | String | Identifier (required, must be unique). When two structures share a name, in one file or in two, neither is registered and `errors.txt` names both. A structure without one is left out alone, with an error; the rest of its file still loads |
| `displayName` | String | The machine's display name (optional) |
| `icon` | String | The item that stands for the machine in NEI: on the tab of its recipe group and on the machine buttons beside a recipe's name. Written as `modid:name` or `modid:name:meta`. Without it, NEI uses the machine's blueprint (optional) |
| `recipeGroup` | String/Array | The recipe groups this structure serves. Without it, the structure serves `"default"` |
| `mappings` | Object | Character-to-block associations |
| `layers` | Array | Vertical slices of the structure (top to bottom) |
| `requirements` | Array | Structure recognition requirements (ports and the like) |
| `tintColor` | String | The machine's colour (e.g. `#FF0000`) |
| `speedMultiplier` | Float / expression | Processing speed (default: 1.0) |
| `energyMultiplier` | Float / expression | Energy consumption (default: 1.0) |
| `batchMin` | Integer / expression | Minimum batch size for recipes (default: 1) |
| `batchMax` | Integer / expression | Maximum batch size for recipes (default: 1) |
| `tier` | Integer | Machine tier (default: 0) |
| `controllerOffset` | Array `[a, b, c]` | Not used: the controller stands where `Q` is drawn. → [§7](#controlleroffset--where-the-controller-stands) |
| `externalPorts` | Array of symbols | Which port symbols may connect to the outside. → [§7](#externalports--ports-that-reach-outside) |
| `inputOnly` / `outputOnly` / `bothOnly` | Array of symbols | Fix a symbol's side IO. → [§7](#externalports--ports-that-reach-outside) |
| `tierStructures` | Array | Sub-structures that raise a tier or a count when built. → [§7](#tierstructures--building-more-raises-a-tier) |
| `modVersion` | String | Migration stamp, **written automatically**. Do not write it by hand |
| `defaultFacing` | String | The structure's default facing (`UP`, `DOWN`). **Specifies the controller's facing.** Horizontal when omitted |
| `durationPolicy` | String | When an expression-valued recipe `duration` is evaluated (`onStart` / `perTick`, default: `onStart`) |
| `conditions` | Array/Object | [Machine Conditions](../machinery/MACHINE_CONDITIONS.md) |
| `conditionPolicy` | String | What happens to a running recipe when `conditions` stop holding (`pause` / `abort`, default: `pause`) |
| `variables` | Object | The machine's variables and their initial values. → [§9](#9-machine-variables-and-redstone-outputs) |
| `periodic` | Array | Variable assignments run every few ticks. → [§9](#9-machine-variables-and-redstone-outputs) |
| `redstoneOutputs` | Array | What the redstone output ports give out. → [§9](#9-machine-variables-and-redstone-outputs) |
| `dynamic` | Boolean | Makes a running recipe re-sum its reported per-tick energy and mana totals every tick. Turns on by itself when `speedMultiplier`, `energyMultiplier`, `batchMin` or `batchMax` is an expression |

> [!NOTE]
> A structure is registered only if it passes these checks; otherwise it is left out and the error goes to `structures/errors.txt` (and `dump/load_errors.json`).
> - Every layer has the same number of rows as the first, and every row the same length as the first row.
> - Every symbol other than space, `_` and `Q` has a mapping, in `mappings` or in the `default` object.
> - Exactly one `Q` is drawn (a structure named in another structure's `tierStructures` needs none).
>
> Only files directly inside `structures/` are read; files in sub-folders are not.

## 3. Performance Modifiers

### Writing the modifiers as expressions

`speedMultiplier`, `energyMultiplier`, `batchMin` and `batchMax` accept an expression in
place of a number. Those expressions **can see the machine's own state** (`tier`, `energy`,
`item("...")` and so on - see the [Expression Reference](../recipes/EXPRESSION_REFERENCE.md)
for the available names).

```json
"speedMultiplier": "1 + tier * 0.25",
"batchMax": "clamp(floor(energy / 10000), 1, 8)"
```

| Field | Evaluated |
|---|---|
| `speedMultiplier` | Every tick while running |
| `batchMin` / `batchMax` | When a recipe starts, to pick the batch size |
| `energyMultiplier` | When a recipe reads `energy_multi` |

> [!WARNING]
> **A modifier cannot read itself.** `speed_multi` *is* the result of evaluating
> `speedMultiplier`, so `"speedMultiplier": "speed_multi * 2"` is a cycle. A modifier that
> cycles takes its neutral value (1.0 for a multiplier, 1 for a batch bound) and is reported
> once in `logs/latest.log`.
> **Reading a different modifier is fine** - `"speedMultiplier": "energy_multi"` works.

### durationPolicy

Decides when a recipe's `duration` is evaluated, for durations written as expressions. It has no effect on durations written as plain numbers.

| Value | Behaviour |
|----|------|
| `onStart` (default) | Evaluated once when the recipe starts and fixed for that run |
| `perTick` | Re-evaluated every tick, for reflecting things that change mid-run such as weather or moon phase |

> [!CAUTION]
> `perTick` moves the denominator of the progress bar. The bar jumps when the value drops,
> and the recipe completes the moment the duration falls below the work already done.

This is separate from the `dynamic` flag, which only makes a running recipe re-sum its reported
per-tick energy and mana totals every tick. It does not decide when the performance multipliers are
evaluated (see the table above); `durationPolicy` governs the recipe's work amount.

### Progress display

The controller's GUI and WAILA tooltip show recipe progress as a percentage and as
"elapsed / required" seconds (for example `45% (4.5 / 10.0 s)`). The seconds are the work
amount divided by the current `speedMultiplier`, so both change when the multiplier does.
A multiplier of 0 or less, which never finishes the recipe, shows `- / -`.

## 4. Mappings
Mappings link the characters in `layers` to block IDs.

### String Format
`"F": "diymultiblock:casing_plain:*"` (the wildcard `*` may be used for metadata)

### Object Format
```json
"S": {
  "block": "diymultiblock:casing_plain:0",
  "index": 1
}
```

`block` (or `id`) names the block. `index` numbers the ports built from this symbol, so that a recipe's or a
`redstoneOutputs` entry's `index` can pick them out; it is also accepted on the `blocks` and tiered forms below, but not on a
string or an array. There is no `max` limit: it is not read.

A port is accepted only at a symbol that lists its block, whichever form the mapping takes. A single fluid port
(`diymultiblock:fluid_output`) does not stand in for a mapped multi fluid port (`diymultiblock:fluid_output_x2`), and an item port
does not stand in for a fluid port.

### Multiple Choices
```json
"A": {
  "blocks": [
    "diymultiblock:casing_plain:0",
    "diymultiblock:casing_reinforced:0"
  ]
}
```

A `blocks` entry may also be an object, with the block ID under `id`.

```json
"A": {
  "blocks": [
    { "id": "diymultiblock:casing_plain:0" },
    { "id": "diymultiblock:casing_reinforced:0" }
  ]
}
```

> [!WARNING]
> An object entry with no `id` **disappears silently**. The structure still forms on the
> remaining choices, so it shows up as "this one block is not accepted for some reason".

### Per-part tiers

A part of the machine can carry a tier that depends on the material it was built from.
**This goes in the mapping**, not at the top level.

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

`component` names the part and `tiers` says which tier each block counts as.
When a recipe asks for `"tier": { "glass": 2 }`, the settings above make it valid only on
structures built with `minecraft:stained_glass:1`.

Right-clicking the machine blueprint in the air opens a screen that chooses the form to build. It does
not open while sneaking (sneak-right-clicking a controller builds).
Each tiered part gets a tier from its own slider, and the hologram and the build use it. Layer counts
and side structures use < > buttons, which stop at the ends of the range. A part
with no choice uses its lowest tier. Tiers are counted in the order of their numbers, so in the
example above the second glass tier builds `minecraft:stained_glass:1`. The stack size no longer
matters. The blueprint keeps the choices and lists them in its tooltip; they stay after the screen
closes and are dropped when the blueprint is given another structure. The screen also shows the
chosen form in 3D (drag to turn, scroll to zoom, the buttons below hide layers from the top) and the
materials it needs next to what the player carries.
The blueprint is not used up. A survival build swaps a block of another tier that already stands in
place for the chosen one, but only when the player carries the chosen one; the block taken out goes
into the inventory, or drops at the player's feet when it is full. A block of the structure that stands
where another block now belongs, such as the old cap when the layer count grows, is swapped the same
way when the player carries the block for that cell. Ports and other blocks that hold contents are
never moved. Cells whose block the player does not carry are left as they are, and the chat lists the
missing materials. A structure built from any tier still forms the machine.
One click builds at most StructureLib's `autoPlaceBudget` blocks (25 by default; swaps count too). A click swaps for half of that at most, places into empty cells with the rest, and uses what placing leaves for swaps again, so a tier or layer increase moves both on every click.

> [!WARNING]
> This used to be described as a top-level `tierMap`. No such field exists and nothing reads
> it, so writing one is **ignored without an error or a log line** - it shows up only as
> "I set the tier and the recipe still will not run". Put `component` and `tiers` inside
> `mappings`.

## 5. Requirements
Requirements define the internal components (ports) the machine must have.

Available types: `itemInput`, `itemOutput`, `fluidInput`, `fluidOutput`, `energyInput`, `energyOutput`, `manaInput`, `manaOutput`, `gasInput`, `gasOutput`, `essentiaInput`, `essentiaOutput`, `visInput`, `visOutput`, `redstoneOutput`, `redstoneInput`.

Any other type is ignored with a warning in `latest.log`.

### Array Format
```json
"requirements": [
    { "type": "energyInput", "min": 1 },
    { "type": "itemOutput", "min": 2 }
]
```

### Object Format
An object format using each type as a key is also supported.
```json
"requirements": {
    "energyInput": { "min": 1 },
    "itemOutput": 1,
    "fluidInput": { "min": 1, "max": 4 }
}
```
* If the value is a number, it is treated as `min`.

## 6. Reserved Symbols

The following symbols have special meanings in the structure system.

### System Reserved Symbols (Mandatory)
**These symbols cannot be overridden in `mappings`.**

| Symbol | Meaning | Description | Can a recipe point at it |
| :--- | :--- | :--- | :--- |
| `Q` | Controller | **Exactly one is required per structure** | ✅ |
| `_` | Air | Treated as a forced air block | ✅ |
| (Space) | Any | Space excluded from validation | ❌ **load error** |

### What "point at" means - that the positions are recorded

`"symbol"` is the only way a recipe reaches a structure's cells (`block` and `structure`
inputs and outputs, `per_position_probability`, `random_block_output`, `harvest_block`, and
the `nbt` expression). Only symbols whose positions are recorded can be pointed at.

**A space cannot be recorded.** It is excluded from validation, so the engine never visits
those coordinates and there is nothing to record. Writing one is a **load error** - better to
fail where it was written than to succeed at run time having acted on nothing.

> [!WARNING]
> **Placing a block at `_` un-forms the machine.**
> `_` does not mean "air", it means **"this has to be empty for the machine to stand"**, so
> naming it in a block output breaks the structure on the next check.
> Being able to take its positions is still right - particles and checks want them - so this
> is **not refused at load**. The consequence of placing there is immediate and visible.

## 7. Placement and Outside Connections

### `controllerOffset` — where the controller stands

**Not used.** The controller stands where `Q` is drawn in `layers`. The formation check, the
hologram, the auto-build and NEI all take that position, so the key changes nothing and can be
left out. Old files that have it still load.

```json
"controllerOffset": [2, 0, 2]
```

### `externalPorts` — ports that reach outside

By default the ports inside a structure only face the machine. Symbols that outside pipes and
cables may connect to are listed here.

```json
"externalPorts": ["E", "I"],
"inputOnly":  ["I"],
"outputOnly": ["O"]
```

| Key | Meaning |
|---|---|
| `externalPorts` | Symbols **allowed** to connect outwards. Per-side IO stays wrench-adjustable |
| `inputOnly` | Pins that symbol to **input**. The wrench cannot change it |
| `outputOnly` | Pins it to **output** |
| `bothOnly` | Pins it to **both** |

Values are arrays of strings, and **only the first character** is read as the symbol (`"EE"`
means `E`). Empty strings are skipped.

> [!NOTE]
> `inputOnly` and its siblings are a **separate list** from `externalPorts`. A symbol that
> should be both reachable and pinned has to appear in both.

### `tierStructures` — building more raises a tier

Sub-structures built around the machine raise a component's tier, or count towards one.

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
| `name` | **required** | The sub-structure's name. Entries without one are skipped silently. A structure named here loads without a controller `Q`; a `Q` it does draw only marks the cell that stands on the spot |
| `tier` | `1` | Tier granted when it stands (the unit counted when `mode` is `"count"`) |
| `component` | `"structure"` | Which component's tier this raises |
| `mode` | `"tier"` | `"tier"` raises a tier, `"count"` counts instances |
| `offsets` | none | Where it may be built, relative to the machine. Several entries mean several places |

An `offsets` entry may be written two ways.

- **Array** `[right, up, back]` — the spot, counted from the controller as seen standing in front
  of it. The machine's facing turns it with the machine
- **Object** `{ "target": [right, up, back], "anchor": "C" }` — also names the symbol of the
  sub-structure that stands on the spot. When the symbol appears more than once, the first one
  counts (top layer first, then front row first, then left column first), as with structure IO's
  `anchor`

Which cell of the sub-structure stands on the spot:

1. The `anchor` symbol, when written
2. Otherwise the sub-structure's `Q`. That `Q` is only a mark: the formation check skips its cell,
   and NEI and the blueprint build nothing there
3. Otherwise the corner in the bottom layer, left column and front row

With `coolant_tower` drawn as `G` over `C` over `B` (one cell per layer), `[3, 0, 0]` stands `B`
three to the right of `Q` and the tower rises from `Q`'s height. `{ "target": [-3, 0, 0], "anchor": "C" }`
stands `C` three to the left of `Q`, so the tower starts one block lower.

Either form with fewer than three numbers is **skipped silently, that entry only**. An `anchor`
that is not one symbol, such as the old `[0, 1, 0]`, is a load error and the structure does not
load. An `anchor` symbol the sub-structure does not draw is noted in the load errors; that spot
never stands.

How side structures show:

- WAILA on a formed machine lists the component tiers (for example `Tiers: booster 2, casing 3`)
- A side structure without a `Q` has no NEI page of its own. The machine's page has a slider named
  after the component; it stands the side structure that gives the chosen tier at every one of its
  `offsets`. With `mode: "count"` it fills that many `offsets` in order
- The top of the machine's page and the hologram description carry a
  "Tier: booster 2 if … stands at 1 of 2 spots" line. Looking up the usage of a side structure's
  block (for example glowstone) leads to the machine's page
- The blueprint's screen has a row named after the component too. The hologram and the build stand
  the side structure that gives the chosen tier where NEI does (0 stands none). A survival build
  stands the side structures once the machine is complete

## 8. Commands

Every command also works under the short form `/dmb` (for example `/dmb reload`).

- `/diymultiblock reload`: Reloads structure definitions, recipe definitions and tier definitions.
- `/diymultiblock errors`: Lists the errors of the last load. See [Load errors](#load-errors).
- `/diymultiblock recipe ...`: Builds a recipe from the ports of a formed machine. See [Recipe Capture](../recipes/RECIPE_CAPTURE.md).

### Load errors

Each folder writes what it could not load to `errors.txt` beside its JSON files: `structures/errors.txt`,
`recipes/errors.txt` and `structure_io/errors.txt` (the folder set by `structureIoDirectory`).

When an operator logs in, and after `/dmb reload`, chat says how many there are, for example
`DIY Multiblock!: 3 load error(s) [List]`. Pressing `[List]` runs `/dmb errors`. With no errors nothing is shown.
The automatic reload's message carries the same `[List]` when errors remain.

`/dmb errors` shows the first five errors, one line each, how many more there are, and then each `errors.txt`
that has errors with its count. The path starts at the game folder (`config/diymultiblock/recipes/errors.txt`),
so a server never shows where it keeps its files. In single player the path can be clicked to open the file.

Only operators get the notice and may run `/dmb errors`. The player of a single player world gets both even
with cheats off.

### Example machines on first launch

When the game starts and `config/diymultiblock/` does not exist at all, it writes every example machine
(eight structures with their recipes, and the Spatial Shifter's structure IO patterns) into `structures/`,
`recipes/` and `structure_io/`. The examples are enabled: they load and run like any other file.

When `config/diymultiblock/` exists, nothing is written, even if `structures/` or another folder is missing.
A deleted example therefore stays deleted. To get the examples back, delete the whole `config/diymultiblock/`
(keep a copy of your own files first).

### Automatic reload

While a world or server is running, the game watches `config/diymultiblock` and every folder below it. When a `.json` file changes
(saved by hand or by the editor), it runs the same reload as `/dmb reload` once the files have been quiet for half a second,
so saving several files at once reloads once. Changes under `dump/` and files that are not `.json` are ignored.
The reload runs on the server thread. Because it is the same reload, it also writes `dump/load_errors.json`.

The reload also brings NEI up to date on each client: the recipe tabs and their icons, the machine buttons and catalysts,
the structure pages and the blueprints in the item list. If the installed NEI cannot take a change in,
chat says so in yellow, and those parts show after a restart.

| Option (`config/diymultiblock/general.cfg`) | Default | Meaning |
|---|---|---|
| `autoReload` | `true` | Reload by itself when a JSON file changes. When `false`, use `/dmb reload` |
| `autoReloadAnnounce` | `true` | Tell players in chat which files were picked up and how many load errors remain |
| `autoReloadAnnounceToAll` | `false` | Send that message to every player instead of operators only (the player who started a single player world always gets it; LAN guests do not) |

## 9. Machine Variables and Redstone Outputs

### `variables` — declaring the machine's variables

```json
"variables": { "heat": 0, "stage": 1 }
```

Each key is a name and its value is the initial value (a number). Only declared names exist:
`var('name')` on an undeclared name reads 0 and is reported once. How to read and write them is in
the [Expression Reference](../recipes/EXPRESSION_REFERENCE.md#machine-variables).

| Event | What happens to the variables |
|---|---|
| The structure forms | Each starts at its initial value |
| Saving and reloading the world | Kept |
| The structure breaks | Cleared |
| `/diymultiblock reload` changes `variables` | Names still declared keep their value, new names take their initial value, removed names are dropped |

### `periodic` — assigning every few ticks

```json
"periodic": [
  { "interval": 20, "actions": ["var('heat') = max(0, var('heat') - 1)"] }
]
```

| Key | Default | Meaning |
|---|---|---|
| `interval` | `20` | Ticks between runs. The least is `2`; a smaller value is raised to it with a warning |
| `actions` | required | One `var()` assignment or an array of them, run in order |

`periodic` runs while the machine is formed, **including while it is paused** by redstone or by its
[conditions](../machinery/MACHINE_CONDITIONS.md). A condition such as `var('heat') < 100` would
otherwise hold the machine stopped forever.

To heat only while a recipe runs, read the machine's state: `"var('heat') += is_running * 2"`.
A recipe that wants its own rate can set it in `onStart` for `periodic` to read.

### `redstoneOutputs` — what the redstone output ports give out

```json
"redstoneOutputs": [
  { "signal": "var('heat') > 80 ? 15 : 0", "index": 1 },
  { "signal": "floor(energy_p * 15)", "color": "red", "strong": true },
  { "signal": "is_running * 15" }
]
```

| Key | Default | Meaning |
|---|---|---|
| `signal` | required | The strength, as an expression. Floored and clamped to 0 - 15 |
| `index` | any | Applies only to ports whose mapping `index` is this |
| `color` | any | Applies only to ports painted this colour (`red`, `light_blue`, ...) |
| `strong` | `false` | `true` gives the strong signal too, which powers through the block the port touches |

Each redstone output port (`diymultiblock:redstone_output`) takes **the first entry that
applies to it**; a port no entry applies to gives 0. An entry with neither `index` nor `color`
applies to every port, so put it last as the fallback.

- Evaluated every 2 ticks while formed, right after `periodic`, and also while paused.
- The port gives the vanilla weak signal on every face. Wires from other mods that read vanilla
  power, such as ProjectRed's, see the same strength.
- When the machine stops feeding a port (broken, unloaded, the port left the structure), the port
  falls to 0 within 10 ticks.
- `redstone` reads the strongest signal the machine's ports give out.
- A structure can require the port with the `redstoneOutput` requirement.
- A recipe's `redstone` output can feed the same ports; where both do, the stronger signal wins
  ([recipe redstone](../recipes/JSON_FORMAT.md)).

### Redstone input ports

A redstone input port (`diymultiblock:redstone_input`) takes a signal on every face and gives out
none. Dust lying beside it counts at its own level, even when the wire runs past the port or turns
there instead of pointing at it. `redstone_input` reads the strongest signal the machine's input ports receive (0 - 15), so
`periodic`, `conditions`, recipe conditions and `redstoneOutputs` can react to it. Unlike
`redstone_signal`, which is what reaches the controller itself, it reads the ports wherever they
sit in the structure. A structure can require the port with the `redstoneInput` requirement.
A recipe's `redstone` input reads these ports too.

## 10. Repeating Layers (`repeat`)

A layer with `repeat` may stand anywhere from `min` to `max` times in a row, and the machine forms
at any of those lengths. A chimney or a furnace body that performs better the taller it is fits in
one definition.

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
| `repeat.min` | Integer | The fewest times (0 or more; 1 when left out). With 0 the machine also forms without the layer |
| `repeat.max` | Integer | The most times (at least `min` and at least 1, with no upper limit; equal to `min` when left out) |

- The layer repeats along the order of `layers`: up and down for a horizontal machine, front to
  back for a machine whose `defaultFacing` is `UP` or `DOWN`.
- The layers before and after move with the count. With three body layers built in the example,
  the cap sits right above the third.
- When the built length lies within `min` to `max`, the machine forms at the longest count that
  matches. Every count is its own shape and is checked while the machine is unformed, so a wide
  range costs more loading and more checks.
- `slice_count` reads the count the machine formed at
  ([expression reference](../recipes/EXPRESSION_REFERENCE.md)). It is 0 for a structure without a
  repeating layer.
- These are load errors:
  - the layer with `repeat` holds the controller `Q`
  - `min` below 0, `max` below `min`, or `max` below 1

### Several repeats, and sets of layers that repeat together

A structure may have any number of layers with `repeat`. To repeat several layers together, write
a set with `name`, `repeat` and `layers` inside `layers`. The set stands its layers, in order,
`min` to `max` times in a row.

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

- Repeating layers and sets are both called repeats, told apart by name. An unnamed repeat is
  `layer <index>`, the index counting layers from 0.
- A layer's `name` is optional. Give one only where a repeat, a set or `slice_count('...')` needs
  it. The structure wand writes its scans without layer names.
- `slice_count('body')` reads one repeat's count; the bare `slice_count` is the total of all
  repeats.
- Counts are taken greedily from the front: the first repeat is tried from its `max` down, and
  for each of its counts the later repeats from theirs. The first combination that matches forms.
- An unformed machine checks every combination of counts. When there are more than 1024 (the
  product of each repeat's `max - min + 1`), loading writes a warning to `errors.txt`; the
  structure still registers.
- Loading also warns when neighbouring repeats can read as the same shape. A repeat with the same
  rows right after `body` makes "body twice, the next once" look like "body once, the next twice",
  and the front repeat takes the longer count. Put a different layer between them to avoid it.
- These are load errors:
  - two repeats share a name
  - a set without `repeat`, an empty set, or a set inside a set
  - a layer inside a set that has its own `repeat`
  - a set that holds the controller `Q`
- `layers[index]` in an error counts layers with the sets flattened.

> [!NOTE]
> **The hologram and the auto-build show the count chosen on the blueprint (`min` when unset).**
> Right-click the blueprint in the air and set the count on the row named after the repeat. The NEI structure page has a slider per repeat, named after it
> (for example `Body`), that shows any count from `min` to `max` (unset means `min`).
> The top of the NEI page and the hologram description carry a "Repeats: body x1-8" line
> ("Repeats: body x1-4, coil x0-3" with several), and WAILA on a formed machine shows the count it
> formed with, or "body ×3, coil ×2" with several repeats.

> [!NOTE]
> **When structure IO or anything else points at a cell by coordinates, point before the
> repeating layer.** Cell coordinates follow the shape the machine formed at, so cells after the
> repeating layer move with the count. Pointing by symbol works at any count. A sub-structure in
> `tierStructures` is checked in its `min` form even if it has `repeat`. The load reports this in
> `errors.txt` (the structure still loads), and the editor shows it as a warning.
