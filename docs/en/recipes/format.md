# Recipe JSON Reference

This reference documents the JSON format for defining multiblock machine recipes. Place recipe files under `config/diymultiblock/recipes/` encoded in UTF-8.

To generate recipes from a formed machine's ports in game, see [Recipe Capture](../workflow/recipe-capture.md). To edit recipes with forms, see [Machine Editor](../workflow/editor.md).

## Related Documentation

- [Conditions](./conditions.md) — Operating and stop conditions
- [Decorators](./decorators.md) — Success chance, bonus outputs, weighted draws, block harvesting, and catalysts
- [Expression Reference and Examples](./expressions.md) — Dynamic amounts, NBT, variables, and functions
- [Structure IO Reference](../structures/structure-io.md) — Pattern definitions for `structure` inputs and outputs

---

## 1. File Structure and Groups

A recipe file can be an object with `group` and `recipes`, a plain array of recipes, or a single recipe object.

```text
{
  "group": "machine_name",
  "recipes": [
    { ... recipe definition 1 ... },
    { ... recipe definition 2 ... }
  ]
}
```

- **Group priority**: Each recipe's own `group` → the file's top-level `group` → `"default"` (runs on structures with no `recipeGroup`). Array-only and single-recipe files have no top-level `group`, so they use each recipe's `group` → `"default"`.
- **Comments**: `//` and `/* */` comments are skipped on load. However, adding comments to files under `captured/` causes `/dmb recipe save` to refuse overwriting them, and the Machine Editor cannot open files with comments. To keep notes compatible with the editor, put them in a top-level `"_comment"` key (ignored on load).

---

## 2. Recipe Properties and Priority

| Key | Type | Meaning |
|---|---|---|
| `group` | String | Target recipe group (links to a machine's `recipeGroup`). Overrides the file's `group` for this recipe. NEI's heading shows the display name of the machine that runs the group, or the group's own name when several machines share it and none has the same name as the group |
| `duration` | Number / Expression | Amount of work — **not time** (divided by the machine's speed multiplier) |
| `inputs` | Array | List of inputs ([§3](#3-inputs-and-outputs)) |
| `outputs` | Array | List of outputs ([§3](#3-inputs-and-outputs)) |
| `conditions` | Array / Object | Recipe-specific conditions ([Conditions](./conditions.md)) |
| `conditionPolicy` | String | Behavior when this recipe's `conditions` fail, or an input it consumes with `perTick` runs out, mid-run (`pause` or `abort`, default: `pause`) |
| `onStart` | String / Array | `var()` assignments run after the recipe starts ([Expression Reference](./expressions.md#machine-variables-var)) |
| `onComplete` | String / Array | `var()` assignments run after outputs are delivered |
| `decorators` | Array | Extensions such as chance, bonus outputs, and block harvesting ([Decorators](./decorators.md)) |
| `tiers` | Object | Required tier per component (for example, `{"glass": 1, "casing": 3}`) |
| `priority` | Number | Recipe selection priority |
| `name` | String | Display name. If `registryName` is omitted, one is derived from `name` (lowercased, spaces turned into `_`, characters other than letters, digits, and `_` removed). If both are missing or empty, `<group>_<n>` is used (`_2`, `_3`, ... on collision). Because derived names depend on order, always set `registryName` explicitly on parent recipes |
| `registryName` | String | Identifier used by inheritance and logs ([§7](#7-recipe-inheritance-and-foreach)) |
| `parent` | String | `registryName` of the parent recipe to inherit from |
| `abstract` | Boolean | Marks a recipe as inheritance-only (never runs on its own) |
| `forEach` / `except` / `overrides` | Object / Array | Batch-expands recipes per material or variable ([§7](#expanding-recipes-per-material-foreach)) |

> [!NOTE]
> `speedMultiplier`, `energyMultiplier`, `batchMin`, `batchMax`, and `durationPolicy` belong in **structure JSON** (they are ignored if placed in a recipe).
>
> Both structure JSON and recipes have `conditionPolicy`: the structure's applies to machine-wide conditions, and the recipe's applies to that recipe's own `conditions` and to running out of an input it consumes with `perTick`.

### Selection Priority

When multiple recipes match, the machine selects one in this order:

1. Highest required tier
2. Highest `priority`
3. Most distinct input types
4. Highest total item input count
5. `registryName` (ascending alphabetical order if still tied)

---

## 3. Inputs and Outputs

Resource types are inferred automatically from the keys present (or specified explicitly with `type`).

| Key | Type | Notes |
|---|---|---|
| `item` | Item | Use `meta` for metadata. An input without it matches metadata 0 only (use `32767` to accept any) |
| `ore` | Item | Ore Dictionary name. On outputs, produces the first registered item |
| `fluid` | Fluid | `amount` in mB |
| `gas` | Gas | `amount` in mB |
| `energy` | Energy | **Per tick by default** (`perTick` defaults to `true`). Set `"perTick": false` for a one-time total |
| `mana` | Mana | One-time unless `perTick` is set |
| `essentia` / `vis` | Aspect | Value is the aspect name. An `essentia` input without an `amount` takes 8. The `amount` of `vis` is in centi-vis (100 is 1 vis), and an input without one takes 10 per tick, unless `perTick` is given. For either input, 0 or less is a load error |
| `symbol` | Block | Checks or modifies blocks at a structure symbol ([§5](#5-blocks-symbol)) |
| `structure` | Structure IO | Checks or places a block arrangement ([§6](#6-structure-io-structure)). Requires `"type": "structure"` (`symbol` alone is treated as a block) |
| `redstone` | Redstone | Signal on redstone ports ([below](#redstone-io)) |

```json
{ "item": "minecraft:coal", "amount": 64 }
{ "fluid": "water", "amount": 1000 }
{ "energy": 100, "perTick": true }
{ "essentia": "ignis", "amount": 10 }
```

- **Catalysts (non-consumed inputs)**: Set `"consume": false` so the input is required without being consumed. Assignments in such an input's `nbt` are not applied either, so a catalyst cannot count its uses in NBT.
- **Inputs and outputs sharing ports**: Consumed inputs are checked together, so two inputs never count the same item (a recipe asking for one `cobblestone` by name and one by ore name needs two). If matching in listed order fails, the most restrictive input (accepting the fewest item types) is matched first. Outputs are checked together too: a recipe does not start without room for all of them, and on completion it waits until all of them fit. Catalysts, start-time inputs, and `perTick` inputs do not compete with one another.
- **Port indexing**: Set `index` to target only ports assigned that same `index` in the structure's mappings (except vis inputs).
- **Numeric limit**: Literal amounts and durations are capped at `2147483647` (higher literals cause a load error). For larger values, write an expression such as `"amount": "3000 * 1000000"` (inputs, item outputs and fluid outputs use `long` at runtime; other outputs are still capped at `2147483647` per output).

### `perTick` (Continuous Consumption and Production)

Resources with `perTick` are consumed or produced continuously while running instead of all at once. Pass a boolean or a numeric interval (measured in work):

```json
{ "energy": 100, "perTick": true }
{ "fluid": "water", "amount": 50, "perTick": 3 }
```

> [!IMPORTANT]
> **`perTick` intervals are measured in work, not real ticks.** A machine with a `1.5` speed multiplier does `1.5` work per tick, so it consumes `1.5` `perTick` steps per tick (with interval `1`, alternating 1 and 2 steps per tick).
>
> Total steps per run remain `ceil(duration / interval)` regardless of speed, but faster machines draw more per real tick. Size port buffers to handle peak per-tick draw.

To scale total consumption with machine performance, write the amount as an expression. A structure's `energyMultiplier` takes effect only when the recipe references `energy_multi`:

| Goal | Expression |
|---|---|
| Higher total cost on faster machines | `"energy": "100 * speed_multi"` |
| Lower total cost on faster machines | `"energy": "100 / speed_multi"` |
| Independent of speed (default) | `"energy": 100` |
| Follow structure's `energyMultiplier` | `"energy": "100 * energy_multi"` |
| Scale with tier squared | `"energy": "100 * tier ^ 2"` |

#### Running Out Mid-Run

When an input consumed with `perTick` (energy, mana, a fluid, an item, or any other type) runs out mid-run, the recipe's `conditionPolicy` decides what happens:

| Value | Behavior |
|---|---|
| `pause` (default) | Waits until there is enough, then resumes where it left off |
| `abort` | Cancels the recipe. **Nothing consumed at the start or while running is refunded** |

- Either way, a tick that is short of one `perTick` input consumes none of the others.
- An `abort` recipe does not start until everything consumed at the start and on the first tick is available. A machine with a high speed multiplier needs several steps' worth for one tick.
- Even with `abort`, the recipe waits when a `"consume": false` input or a `perTick` redstone input is not met, or when there is no output space.

> [!WARNING]
> After being canceled, an `abort` recipe starts again as soon as its inputs and resources are available. A machine whose supply cannot keep up keeps losing inputs.

### Redstone IO

`redstone` reads or emits signals on redstone ports. Values are signal strengths (`0–15`) and accept expressions. Because strength is not a quantity, batch size does not scale it.

```json
{ "redstone": 8 }
{ "redstone": 8, "perTick": true }
{ "redstone": 15 }
{ "redstone": 15, "perTick": true, "strong": true }
```

| Direction | Without `perTick` | With `perTick: true` |
|---|---|---|
| `inputs` | Starts if the strongest signal on redstone input ports meets this level (not checked afterward) | Checked every tick while running; waits if signal drops below this level |
| `outputs` | Emits a pulse of this strength on completion (fades after ~0.5 seconds) | Emits continuously while running (fades ~0.5 seconds after stopping) |

- Use `index` to target specific port indexes, and `"strong": true` on outputs for strong power through adjacent blocks.
- If the structure's `redstoneOutputs` also drives the same port, the stronger signal wins.
- Recipes with redstone IO do not start on machines lacking the corresponding redstone port.

### Dynamic Amounts (Expressions)

`amount` accepts [expressions](./expressions.md) in place of fixed numbers:

```json
{
  "name": "Iron to water",
  "inputs":  [ { "item": "minecraft:iron_ingot", "amount": "tier * 10 + 5" } ],
  "outputs": [ { "fluid": "water", "amount": "energy_p * 1000" } ]
}
```

- Results truncate to integers, and negative values become `0`.
- Batch size multiplies amounts automatically (multiplying by `batch` inside the expression applies it twice).
- Alongside string expressions, you can also use the JSON object [structured form](./expressions.md#7-structured-form-json-object-syntax).

---

## 4. Item NBT and `nbtList`

Item inputs and outputs support matching NBT (inputs) and modifying NBT (both inputs and outputs).

> [!TIP]
> Run `/dmb nbt hand` (`/dmb hand`) in game to inspect your held item's ID, metadata, and NBT, or `/dmb nbt look` for the TileEntity NBT of the block you are looking at. Run `/dmb nbt hand save` to save the held item's NBT to `config/diymultiblock/nbt/<item>_<n>.json`.

### Matching Modes (`nbtMatch`)

| Value | Meaning |
|---|---|
| `ignore` (default) | Ignores NBT (unless `nbt` or `nbtList` is set). Enchanted books match plain books |
| `exact` | Accepts only items whose NBT matches completely |
| `none` | Accepts only items with no NBT |

```json
{
  "item": "minecraft:paper",
  "nbtMatch": "exact",
  "nbt": [ "nbt('display.Name') = 'Ticket'", "nbt('uses') = 3i" ]
}
```

- With `exact`, `nbt` assignments define the entire expected tag. Applying those assignments to an empty tag must match the input item's tag including value types (`3i` and `3s` differ; add [type suffixes](./expressions.md#type-suffixes) to numbers). `exact` without `nbt` accepts only items with no NBT.
- Only literal `=` assignments build the expected tag; using `+=`, variables such as `tier`, conditional expressions, or `nbtList` switches to expression-based matching.

> [!WARNING]
> **Adding `nbt` or `nbtList` enables NBT matching even without `nbtMatch`.** Whenever either is present (outside the `exact` case above), the lines are evaluated as expressions. The default `ignore` applies only when both are omitted.
>
> - An item without NBT is checked as an empty NBT. With `!has_nbt('owner')` or `nbt('uses') < 3`, a fresh item with no NBT is accepted.
> - An `nbt` made only of assignments (other than `exact`) has no condition, so an item without NBT is accepted too.
> - With `nbtList`, an item that does not have the target list is not accepted.

### Checking Item NBT

Conditions in an input's `nbt` accept only items for which every line holds. Inside these lines, `nbt('key')` and `has_nbt('key')` read the NBT of the item in the slot.

```json
"inputs": [{
  "item": "minecraft:paper",
  "amount": 1,
  "nbt": [
    "!has_nbt('owner')",
    "nbt('uses') < 3"
  ]
}]
```

- The example above accepts paper that has no `owner` and a `uses` below 3, including fresh paper with no `uses`.
- Compare string NBT as in `nbt('owner') == 'Steve'`.
- Assignment lines (`=`, `+=`, `-=`, `*=`, `/=`) are not conditions. They write to the items left in the slot after consumption. The right side's `nbt('key')` also reads the item's value from before any write. If no assignment lines are present, the remaining items receive no NBT.
- `nbt('C', 'key')` reads the TileEntity at structure symbol `C`. An `nbt('key')` in the same input's `amount` or `meta` expression reads the machine itself.

### Recipes That Make Blueprints

A controller does not run without a Blueprint, so a machine meant for survival needs a way to get one. Writing the structure's `name` into the `customStructure` tag produces a Blueprint for that machine.

```json
"outputs": [{
  "item": "diymultiblock:machine_blueprint",
  "amount": 1,
  "nbt": [ "nbt('customStructure') = 'MyMachine'" ]
}]
```

Setting `group` to `BlueprintMaker` makes it craftable in the example Blueprint Maker. Copy a recipe from the bundled `recipes/blueprint_maker.json`, then change its `registryName`, `name`, marker item, and structure `name`. If two recipes share a marker, one of them never runs.

### `nbtList` (Matching and Editing List NBT)

Matches and modifies list-type NBT such as `ench` (enchantments) or `Items` (inventories):

```json
"nbtList": {
  "path": "ench",
  "ops": [
    { "id": 16, "lvl": ">=5" },
    { "id": 20, "lvl": 0 },
    { "id": 34, "lvl": "+1" }
  ]
}
```

| Key | Default | Meaning |
|---|---|---|
| `path` | `"Items"` | Key of the target list (top level only; no dotted paths) |
| `ops` | None | Array of conditions and operations on list elements |

Each value in an `ops` entry decides whether it is a condition or an edit:

| Syntax | Action |
|---|---|
| `">=5"`, `"<=5"`, `">5"`, `"<5"`, `"==5"`, `"!=5"` | Condition |
| `"+1"`, `"-1"` | Add to or subtract from the current value |
| `5` (number or plain string) | Set / overwrite value |
| `0` | Delete the element |

> [!WARNING]
> **A numeric `0` means "delete", not "set to 0".** Exceptions: if the same `ops` entry includes a relative change (such as `{"Slot": 0, "Count": "+1"}`) or writes at least one non-key field besides `id` / `Id` / `Slot` / `Name` (such as a potion effect `{"Id": 1, "Amplifier": 0, "Duration": 3600}`), `0` is treated as setting 0. Do not mix explicit deletions with other writes.

#### Potion Outputs

`minecraft:potion` outputs read effects from `CustomPotionEffects` (each entry takes `Id`, `Amplifier`, and `Duration` in ticks):

```json
{ "item": "minecraft:potion", "meta": 8194, "amount": 1, "nbtList": {
  "path": "CustomPotionEffects",
  "ops": [ { "Id": 1, "Amplifier": 0, "Duration": 3600 } ] } }
```

> [!WARNING]
> Drinking effects come from `CustomPotionEffects`, while metadata controls appearance and liquid color. **Metadata `0` displays as a Water Bottle and hides effects in the tooltip, so use a nonzero metadata matching the potion color you want.**

#### Working with Multiple Lists

To operate on two or more lists in one input or output, write `nbtList` as an array (a single object also works):

```json
"nbtList": [
  { "path": "StoredEnchantments", "ops": [ { "id": 16, "lvl": ">=1" } ] },
  { "path": "ench", "ops": [ { "id": 34, "lvl": "+1" } ] }
]
```

On inputs, an item is accepted only when every operation holds; on outputs, edits apply in order.

---

## 5. Blocks (`symbol`)

`symbol` detects or modifies blocks at a symbol position inside the structure. Keys are standardized on `replace` (before) and `block` (after).

| Key | Meaning |
|---|---|
| `symbol` | Target symbol from the structure's mappings |
| `replace` | Required / pre-change block ID |
| `block` | Resulting / post-change block ID |
| `consume` | Set `true` to remove the block (inputs only) |
| `optional` | Set `true` to let the recipe start and finish even if no target block exists |
| `amount` | Maximum number of blocks to affect (accepts expressions) |
| `nbt` | On outputs, NBT written to the placed block's TileEntity; on inputs, conditions the target block's TileEntity must satisfy ([details](#checking-block-nbt)). `nbtList` also works |
| `nbtMatch` | Inputs only. `none` accepts only blocks with no NBT |

Write block IDs as `modid:name`, `modid:name:meta`, or `modid:name:*` (`minecraft:` cannot be left out).

On outputs the `block` meta must be a number of 0 or more: `modid:name:*` or a negative number is a load error (the recipe is skipped and the reason is logged to `errors.txt`). The wildcard works only in `replace` and in inputs.

| # | Case | Section | Example Keys | Behavior |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Presence check | `inputs` | `"block": "minecraft:stone"` | Requires stone to be present |
| 2 | Required consume | `inputs` | `"block": "minecraft:stone", "consume": true` | Removes stone on start |
| 3 | Optional consume | `inputs` | `"consume": true, "optional": true` | Removes any block if present on start |
| 4 | Input transform | `inputs` | `"replace": "A", "block": "B"` | Transforms A into B on start |
| 5 | Place block | `outputs` | `"block": "minecraft:gold_block"` | Places gold on completion |
| 6 | Required replace | `outputs` | `"replace": "minecraft:stone", "block": "minecraft:gold_block"` | Replaces stone with gold on completion |
| 7 | Optional replace | `outputs` | `"replace": "minecraft:stone", "block": "minecraft:gold_block", "optional": true` | Replaces stone with gold if present on completion |

> [!NOTE]
> Some TileEntities may crash when placed (observed with beacons under Angelica + Et Futurum). Report any crashes on the issue tracker.

### Checking Block NBT

Conditions in an input's `nbt` accept only blocks for which every line holds. `nbt('key')` and `has_nbt('key')` read the target block's NBT.

```json
"inputs": [{
  "symbol": "C",
  "block": "modid:battery",
  "nbt": [
    "has_nbt('energy')",
    "!has_nbt('owner')",
    "nbt('energy') >= 1000",
    "nbt('energy') -= 1000"
  ]
}]
```

- Assignment lines (`=`, `+=`, `-=`, and so on) are not conditions; they change the target block when the recipe starts. They do not check whether the current value is sufficient, so add a `>=` condition as shown above.
- With `nbt` or `nbtList`, a block without a TileEntity is not accepted (even with only `!has_nbt(...)`).
- Compare string NBT as in `nbt('owner') == 'Steve'`.
- Blocks do not support exact NBT matching like items do. `"nbtMatch": "exact"` alone works like `none`, and is ignored when `nbt` or `nbtList` is present. A TileEntity that saves anything besides its coordinates and `id` counts as having NBT.

### Writing Block NBT

Write assignment expressions in `nbt`. The left side writes to the placed block's NBT; the right side can be any expression, including reading another structure symbol's block via `nbt('C', ...)`:

```json
"outputs": [{
  "symbol": "D",
  "block": "modid:battery",
  "nbt": [
    "nbt('energy') = nbt('C', 'stored_power')",
    "nbt('tier') = tier.casing"
  ]
}]
```

`+=`, `-=`, `*=`, and `/=` start from the value of the block that was at the output position:

```json
"outputs": [{
  "symbol": "D",
  "replace": "modid:battery",
  "block": "modid:battery",
  "nbt": [ "nbt('stored_energy') += 1000" ]
}]
```

- If a block is still present on completion, its value at that moment is used; if it was consumed by an input, its value when the recipe started is used. A missing key defaults to `0`.
- Only the keys written in the expressions carry over. Other NBT takes the placed block's defaults (or stays as it was when a block is replaced with the same block).
- An output's `nbtList` does not inherit the previous block's list; it starts from an empty list.
- Outputs of `per_position_probability` and `random_block_output` do not inherit the values of blocks consumed by inputs.

---

## 6. Structure IO (`structure`)

Whereas `symbol` operates on block counts, `structure` treats an entire block arrangement as one unit:

```json
{ "type": "structure", "pattern": "altar_core", "symbol": "P", "consume": true }
```

| Key | Meaning |
|---|---|
| `pattern` | Pattern name (defined under `config/diymultiblock/structure_io/`) |
| `symbol` | Structure symbol used as the pattern's anchor |
| `amount` | Number of anchor spots required to match or place (default: `1`) |
| `pick` | Outputs only: `"first"` (default) or `"random"` among valid spots |
| `consume` | Inputs only: removes the entire matched arrangement |
| `optional` | Allows the recipe to start and finish without matching |

For pattern syntax, anchor rules, chances, and shape generation, see [Structure IO Reference](../structures/structure-io.md).

---

## 7. Recipe Inheritance and `forEach`

### Recipe Inheritance (`abstract` / `parent`)

Group shared properties in an `abstract` recipe and inherit them from child recipes via `parent`:

```json
{
  "registryName": "base_miner",
  "abstract": true,
  "duration": 200,
  "inputs": [ ... ]
}
```

```json
{ "parent": "base_miner", "outputs": [ ... ] }
```

- `inputs`, `outputs`, and `conditions` concatenate with the parent's entries first and the child's entries after.
- All other keys (`duration`, `decorators`, `tiers`, etc.) are inherited only if omitted by the child (defining `decorators` on a child replaces the parent's `decorators`).
- `registryName`, `parent`, and `abstract` are not inherited, and `abstract` recipes never register as runnable recipes.
- `parent` searches by `registryName` across all recipe files. If no match is found, a warning is logged and the child loads without a parent.

### Expanding Recipes per Material (`forEach`)

Use `forEach` to generate one recipe per variable combination from a single definition:

```json
{
  "registryName": "press_plate",
  "group": "press",
  "duration": 100,
  "forEach": { "m": { "material": "ingot*" } },
  "except": ["Iron"],
  "overrides": [ { "for": ["Gold", "Platinum"], "duration": 400 } ],
  "inputs": [ { "ore": "ingot{m}" } ],
  "outputs": [ { "ore": "plate{m}" } ]
}
```

If the Ore Dictionary contains `ingotIron`, `ingotGold`, `ingotCopper`, `plateGold`, and `plateCopper`, this expands into `press_plate_Copper` (work 100) and `press_plate_Gold` (work 400), skipping `Iron` because of `except`.

Each key in `forEach` is a variable name and accepts three forms:

| Value | Expands Over | `{m}` for `ingotIron` |
|---|---|---|
| `"ingot*"` | Every matching Ore Dictionary name (`*` matches any text) | `ingotIron` |
| `{ "material": "ingot*" }` | Only the `*` portion of matching names (must contain exactly one `*`) | `Iron` |
| `["Iron", "Gold"]`, `[1, 2, 3]` | Listed values in order | That value |

- `{m}` inside any string in the recipe is replaced with the variable's value. If the entire string is `"{t}"` and the value is numeric, the result becomes a number (`"duration": "{t}"`).
- Multiple variables generate all combinations (for example, 2 × 2 = 4 recipes).
- Generated recipe names follow `<registryName>_<value>` (preserving case, converting spaces to `_`, removing symbols, and joining multiple variables with `_` in order).
- Combinations whose expanded `ore` name does not exist in the Ore Dictionary are skipped and logged (not an error).
- `except` lists values to exclude; any combination containing a listed value is skipped.
- `overrides` replaces keys per value. Each entry applies to recipes matching `for` (a single value or an array); if multiple entries match, the later one wins. For single-value overrides, you can also write `"overrides": { "Gold": { "duration": 400 } }`.
- `forEach`, `except`, and `overrides` are inherited. A `forEach` on an `abstract` parent expands per child under each child's name.
- Invalid variable names (characters other than letters, digits, and `_`), invalid value formats, or references to undefined variables `{x}` are logged to `errors.txt` and generate no recipes. (Non-variable braces such as NBT text are left untouched.)
- When all variables are explicit lists, a `for` value that can never match is flagged in `errors.txt` as a typo (not checked when Ore Dictionary patterns are used).
- For a working example, see the bundled Pressurized Crusher recipe `crusher_ingot_to_dust`, which expands over every `ingot*` and crushes each ingot into the matching `dust{m}`.

---

## 8. How Recipes Appear in NEI

- **Work and time**: Displayed below the arrow on two lines, such as `Work 200` and `(10 s)` (seconds are at speed 1 and vary with machine speed).
- **Structure IO**: Renders a small rotating 3D preview of the pattern; click it to open the detail page (requires BlockRenderer6343).
- **Expressions and logical conditions**: Expression amounts and durations evaluate at the selected tier ([Expression Reference](./expressions.md#how-expressions-appear-in-nei)). Logical conditions display as `(A) and (B)`, `(A) or (B)`, `not (A)`, or `nand(A, B)`, and biome temperature/humidity ranges display as `temp[0.5, ]`.
