# Recipe System: JSON Format Reference

Recipes are defined in `config/diymultiblock/recipes/*.json`. To write one from the items already in a
machine's ports, see [Recipe Capture](./RECIPE_CAPTURE.md).

## Related Documentation

- [Conditions](./CONDITIONS.md) - what decides whether a recipe runs or stops
- [Decorators](./DECORATORS.md) - chance, bonus output, catalysts
- [Expression Reference](./EXPRESSION_REFERENCE.md) - the list of variables and functions
- [Expression Examples](./EXPRESSION_EXAMPLES.md)

---

## 1. File layout

```json
{
  "group": "machine name",
  "recipes": [
    { ... recipe definition 1 ... },
    { ... recipe definition 2 ... }
  ]
}
```

A recipe cannot hold a `"recipes"` list itself. A recipe with one (a whole file pasted inside a recipe) is not loaded, and `errors.txt` says so.

A file may hold `//` and `/* */` comments, which loading skips. Editors such as VS Code flag them as
standard JSON errors; ignore those. A file under `captured/` with comments is refused by
`/dmb recipe save`, though (see [Recipe Capture](./RECIPE_CAPTURE.md)).
The machine editor cannot open a file with such comments. For a note it keeps, write a `"_comment"` key at the top of the file, as the example machines do; loading ignores it.

The `group` at the top of the file is the group of every recipe in it. A recipe that writes its own `group` overrides it for that recipe only. A recipe with neither is in the group `"default"`, which a structure without `recipeGroup` serves. The same order holds in a file that is a bare array of recipes or a single recipe object, which have no top `group`.

## 2. Recipe properties

| Key | Type | Meaning |
|---|---|---|
| `group` | string | Recipe group (which machine the recipe belongs to). Overrides the file's `group` for this recipe only; see below |
| `duration` | number or expression | Work amount. **Not a time** (it is divided by the speed multiplier) |
| `inputs` | array | Inputs |
| `outputs` | array | Outputs |
| `conditions` | array or object | Conditions → [CONDITIONS.md](./CONDITIONS.md) |
| `conditionPolicy` | string | What happens to this recipe when `conditions` stop holding mid-run (`pause` / `abort`, default: `pause`) |
| `decorators` | array | Extended behaviour → [DECORATORS.md](./DECORATORS.md) |
| `onStart` | string or array | `var()` assignments run after the recipe starts → [Machine Variables](./EXPRESSION_REFERENCE.md#machine-variables) |
| `onComplete` | string or array | `var()` assignments run after the outputs are handed over → same |
| `tiers` | object | Required component tiers (e.g. `{"glass": 1, "casing": 3}`) |
| `priority` | number | Priority |
| `name` | string | Display name. Unless `registryName` is written, the `registryName` is made from it: lower-cased, spaces turned into `_`, and every character other than letters (of any script), digits and `_` dropped. With neither, or when nothing is left, it becomes `<group>_<n>`, where `n` is the recipe's position in its group (with `_2`, `_3`… added if that name is taken). Such a name changes when recipes are reordered, so write `registryName` when another recipe inherits from this one |
| `registryName` | string | The name inheritance refers to → §10 |
| `parent` | string | The `registryName` to inherit from → §10 |
| `abstract` | boolean | Make this an inheritance-only recipe → §10 |

> [!NOTE]
> `speedMultiplier` / `energyMultiplier` / `batchMin` / `batchMax` / `durationPolicy` are structure JSON keys.
> They are per-machine settings, so writing them in a recipe has no effect.
>
> `conditionPolicy` exists in **both**. On a structure it governs the
> [machine's own conditions](../machinery/MACHINE_CONDITIONS.md); on a recipe it governs that
> recipe's own `conditions`. They are set separately.

### Priority

Recipes are searched and run in this order.

1. **Highest required tier**: the recipe with the highest tier requirement
2. **Priority (`priority`)**: for equal tier requirements, the larger number
3. **Number of input kinds**: the recipe demanding more distinct kinds of input
4. **Total item inputs**: the recipe demanding more items in total
5. **`registryName`**: alphabetical order, as the final tie-break

## 3. Inputs and outputs

The type is decided by which key is present in the object.
`type` may also be stated explicitly.

| Key | Type | Notes |
|---|---|---|
| `item` | item | `meta` for metadata |
| `ore` | item | Ore dictionary name. An output makes the first item registered under the name |
| `fluid` | fluid | `amount` is in mB |
| `gas` | gas | `amount` is in mB |
| `energy` | energy | **Per tick by default** (an omitted `perTick` means `true`); write `"perTick": false` for a one-off total |
| `mana` | mana | Once unless `perTick` is set |
| `essentia` / `vis` | aspect | The value is an aspect name |
| `symbol` | block | Acts on a structure's symbol position → §6 |
| `structure` | structure IO | Acts on a whole arrangement of blocks → §7. Write `"type": "structure"`: with `symbol` alone the object is read as a block |
| `redstone` | redstone | The signal of redstone ports → "Redstone" below |

```json
{ "item": "minecraft:coal", "amount": 64 }
{ "fluid": "water", "amount": 1000 }
{ "energy": 100, "perTick": true }
{ "essentia": "ignis", "amount": 10 }
```

Writing `consume: false` leaves the input unconsumed (a catalyst).

A number written as an amount or a time goes up to 2147483647. A recipe with a larger number is not loaded, and its error names the key. For a larger amount, write it as an expression such as `"amount": "3000 * 1000000"`. The machine counts an expression in long, so an input can pass the limit; an output such as a fluid still gives at most 2147483647 at a time.

### `perTick` - drawn for as long as the recipe runs

Drawn all the way through the recipe rather than once at the start. A boolean turns it on; a
number sets the interval.

```json
{ "energy": 100, "perTick": true }
{ "fluid": "water", "amount": 50, "perTick": 3 }
```

> [!IMPORTANT]
> **The unit is work done, not ticks of the clock.**
> A machine at 1.5x speed does 1.5 work per tick, so it draws **1.5 units of a `perTick`
> resource per tick** as well - at interval 1 that is 1 and 2 alternating.
>
> What this buys is the total. **A recipe draws `ceil(duration / interval)` times whatever
> the speed**, so "this recipe costs 100k EU" is a property of the recipe rather than of the
> machine that happened to run it.
>
> The flip side is that **a single tick's draw comes in a lump**. A recipe drawing 100/tick
> on a 5x machine draws 500 on the ticks it draws at all, and the buffer has to take it.

> [!NOTE]
> **To let the machine change the total, write a machine property into the amount.**
> There is no switch that changes what `perTick` means per machine: it would give one idea
> two spellings, and an expression says more than a switch could.
>
> | To make it | Write |
> |---|---|
> | Cost more the faster it runs | `"energy": "100 * speed_multi"` |
> | Cost less the faster it runs | `"energy": "100 / speed_multi"` |
> | Independent of speed (default) | `"energy": 100` |
> | Follow the structure's `energyMultiplier` | `"energy": "100 * energy_multi"` |
> | Rise with the square of the tier | `"energy": "100 * tier ^ 2"` |
>
> A structure's `energyMultiplier` applies **only when a recipe reads `energy_multi`**.
> Setting it alone does nothing.

### Redstone (`redstone`)

`redstone` makes the signal of redstone ports an input or output. The value is a strength (0 - 15) and may be an expression.
A strength is not a quantity, so a batch does not raise it.

```json
{ "redstone": 8 }
{ "redstone": 8, "perTick": true }
{ "redstone": 15 }
{ "redstone": 15, "perTick": true, "strong": true }
```

| Direction | Without `perTick` | `perTick: true` |
|---|---|---|
| input | The recipe starts when the strongest signal on the redstone input ports reaches this strength. It is not checked after the start | Also checked every tick while running; the machine waits while it is too weak |
| output | A pulse of this strength on completion (gone after about half a second) | Given all through the run; gone about half a second after the run stops |

`index` limits it to the redstone ports of that number. On an output, `strong: true` also powers the blocks the port touches.
Where the structure's `redstoneOutputs` feed the same port, the stronger signal wins.
A machine without a redstone input or output port of the needed direction does not start the recipe.

## 4. Dynamic amounts

`amount` takes an expression instead of a fixed value.

```json
{
  "name": "Iron to water",
  "inputs":  [ { "item": "minecraft:iron_ingot", "amount": "tier * 10 + 5" } ],
  "outputs": [ { "fluid": "water", "amount": "energy_p * 1000" } ]
}
```

- Input: 15 at tier 1, 55 at tier 5
- Output: varies with the energy fill ratio (1000 mB when full, 500 mB at 50%)

The main properties:

| Variable | Meaning |
|---|---|
| `tier` | The machine's current tier |
| `energy_p` / `fluid_p` / `mana_p` | Fill ratio of each resource (0.0 - 1.0) |
| `progress` | Recipe progress (0.0 - 1.0) |
| `recipe_count` | Recipes processed so far |
| `time` / `day` | World time and elapsed days |

For the full list see the [Expression Reference](./EXPRESSION_REFERENCE.md);
for worked examples see the [Expression Examples](./EXPRESSION_EXAMPLES.md).

### Notes

- The result is rounded down to an integer
- Negative values are treated as 0
- The ternary operator `? :` and the logical operators `&&` / `||` are available
- The batch size is applied to amounts automatically. Multiplying by `batch` inside the expression applies it twice

## 5. Matching and rewriting an item's NBT

An item input can **match** on NBT, and an item input or output can **rewrite** it.

> [!TIP]
> `/diymultiblock nbt hand` (or the older `/diymultiblock hand`) prints the held item's id, meta
> and NBT. Use it to see what an `nbt` expression actually wrote. `/diymultiblock nbt look` does
> the same for the block you look at and its tile entity (operators only).
> `/diymultiblock nbt hand save` (operators only) writes the held item's NBT to
> `config/diymultiblock/nbt/<item>_<n>.json`, as `{ "item": "modid:name:meta", "count": 1,
> "nbt": "{...}" }`, and names the file in chat. `<item>` is the registry name with `:` as `_`
> (and the meta when not 0); `<n>` counts up from 1. A recipe does not read these files yet.

### `nbtMatch` — how strict the match is

| Value | Meaning |
|---|---|
| `ignore` (**default**) | NBT is not looked at (unless `nbt` or `nbtList` is written; see below). An enchanted book is just a book |
| `exact` | Only an **exact** NBT match is accepted |
| `none` | Only items carrying **no** NBT are accepted |

```json
{
  "item": "minecraft:paper",
  "nbtMatch": "exact",
  "nbt": [ "nbt('display.Name') = 'Ticket'", "nbt('uses') = 3i" ]
}
```

With `exact`, the assignments in `nbt` describe the whole tag: they are applied to an empty
tag, and the input must carry exactly that tag. Types count, so `3i` (int) does not match a
short `3s`; give every number its [type suffix](./EXPRESSION_REFERENCE.md).
Without `nbt`, `exact` accepts only items with no NBT. The tag is built only from plain `=`
assignments of literal values (numbers, strings and lists of them), since nothing about a machine
is known when it is built. If `nbt` holds anything else (`+=`, a value such as `tier`, or a
condition), or `nbtList` is present, the input matches by the expressions instead.

> [!WARNING]
> **`nbt` and `nbtList` match even without `nbtMatch`.** When either is written, the input
> matches by those expressions whatever `nbtMatch` says (except the `exact` case above), and an
> item with no NBT at all is refused. `ignore`, the default, applies only when neither is written.

### `nbtList` — reaching into a list-typed NBT

For lists such as `ench` (enchantments) or `Items` (an inventory).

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
| `path` | `"Items"` | NBT path of the list |
| `ops` | none | Operations on the list's entries, in the form below |

Each entry in `ops` is both the condition an element must meet and what to do with it.
**The way a value is written decides which.**

| Written as | Behaviour |
|---|---|
| `">=5"`, `"<=5"`, `">5"`, `"<5"`, `"==5"`, `"!=5"` | **Condition** - only matching elements are affected |
| `"+1"`, `"-1"` | **Relative** - added to or subtracted from the current value |
| `5` (a non-zero number) or any other string | **Absolute** - set to that value |
| `0` (the number zero) | **Remove** the element |

The example requires id 16 to be level 5 or better, removes id 20, and raises id 34 by one.

> [!WARNING]
> **A numeric `0` means remove, not "set to zero".**
> Unless the same `ops` block contains a relative change (`"+1"` and the like), in which case
> `0` is read as "set to zero" instead - `{"Slot": 0, "Count": "+1"}` makes no sense read as
> "delete slot 0". **Do not mix the two when you mean to delete.**
>
> A `0` is also "set to zero" when the entry sets data of its own besides the keys that name the element
> (`id`, `Id`, `Slot`, `Name`). `{"id": 20, "lvl": 0}` removes enchantment 20, but a potion effect
> `{"Id": 1, "Amplifier": 0, "Duration": 3600}` adds an effect of amplifier 0.

#### Potions

An output of `minecraft:potion` takes its effects from `CustomPotionEffects`, one entry of `Id`,
`Amplifier` and `Duration` (in ticks) for each:

```json
{ "item": "minecraft:potion", "meta": 8194, "amount": 1, "nbtList": {
  "path": "CustomPotionEffects",
  "ops": [ { "Id": 1, "Amplifier": 0, "Duration": 3600 } ] } }
```

A drunk potion gives these effects whatever its damage value (meta); the meta only sets its looks. At
meta 0 the item is named "Water Bottle" and its tooltip lists no effect. At any other meta it takes the
name of its first effect's potion and the tooltip lists the effects in `CustomPotionEffects`. The colour
is that of the meta's potion (Minecraft 1.7.10 has no `CustomPotionColor`), so give the meta of a potion
in the colour you want. The 8194 above is the speed potion.

#### Several lists

To work on two or more lists in one input or output, make `nbtList` an array. The single object
above still works.

```json
"nbtList": [
  { "path": "StoredEnchantments", "ops": [ { "id": 16, "lvl": ">=1" } ] },
  { "path": "ench", "ops": [ { "id": 34, "lvl": "+1" } ] }
]
```

An input matches only when **every** entry matches. Changes are applied in the written order.
The example requires id 16 in an enchanted book's `StoredEnchantments` and raises id 34 in
`ench` by one. An output can likewise give one item both potion effects
(`CustomPotionEffects`) and enchantments (`ench`).

## 6. Blocks (`symbol`)

Detects and acts on the block at a symbol position inside the structure. The naming is
consistent: `replace` (before) and `block` (after).

| Key | Meaning |
|---|---|
| `symbol` | The target symbol (from the structure definition's mappings) |
| `replace` | The ID of the condition / old block |
| `block` | The ID of the result / new block |
| `consume` | true consumes the block (input only) |
| `optional` | true lets the recipe start and finish even when the target is missing |
| `amount` | Maximum number of blocks acted on. Expressions allowed |
| `nbt` | Output: NBT written to the placed block's TileEntity. Input: conditions the target block's TileEntity must meet. Expressions allowed; `nbtList` and `nbtMatch` work as for items |

| # | Case | I/O | Example | Behaviour |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Existence check | `inputs` | `"block": "stone"` | Check that stone is there |
| 2 | Required consume | `inputs` | `"block": "stone", "consume": true` | Remove the stone on start |
| 3 | Optional consume | `inputs` | `"consume": true, "optional": true` | Remove the block on start if present |
| 4 | Input replace | `inputs` | `"replace": "A", "block": "B"` | Turn A into B on start |
| 5 | Place new | `outputs`| `"block": "gold"` | Place gold on finish |
| 6 | Required replace | `outputs`| `"replace": "stone", "block": "gold"` | Replace stone with gold on finish |
| 7 | Optional replace | `outputs`| `"replace": "stone", "block": "gold", "optional": true` | Replace stone with gold on finish if present |

> [!NOTE]
> Some TileEntities cause a crash when placed (confirmed with the Beacon under Angelica + ET Futurum).
> Please open an issue if you find a bug.

### Rewriting a block's NBT

List assignment expressions in `nbt`. The left side is the destination (the placed block's
NBT), the right side is any expression.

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

Using a symbol on the right, as in `nbt('C', ...)`, reads from another block and writes the
value here. For addition and subtraction, either repeat the destination on the right or
use `+=`.

```json
"nbt": [ "nbt('stored_energy') += 1000" ]
```

## 7. Structure IO (`structure`)

Where `symbol` counts blocks one at a time, `structure` acts on a whole arrangement — a shape
written once as a named pattern and matched or placed as a unit.

```json
{ "type": "structure", "pattern": "altar_core", "symbol": "P", "consume": true }
```

| Key | Meaning |
|---|---|
| `pattern` | The pattern's name, from a file in `config/diymultiblock/structure_io/` |
| `symbol` | The structure symbol whose blocks the pattern is anchored to |
| `amount` | How many anchors must match / are written to. Default 1 |
| `pick` | Output only. Choose the usable places `"first"` (default) or `"random"` |
| `consume` | Input only. Clears the whole matched arrangement on start |
| `optional` | Lets the recipe start and finish even when nothing matches |

An anchor counts only when every cell of the pattern matches, and the pattern turns with the
machine it sits in. The full format, the reserved characters and how the anchor is chosen are in
[Structure IO](../structures/STRUCTURE_IO.md).

## 8. Conditions and decorators

Expressive enough to warrant their own files.

- [Conditions](./CONDITIONS.md) — block, biome, weather, coordinate, NBT and expression checks
- [Decorators](./DECORATORS.md) — chance, bonus output, weighted draws, catalysts

## 9. Writing an expression as a JSON object

Some parameters take an expression object instead of a number.
For how to write one and the list of `type`s, see the
[structured form in the Expression Reference](./EXPRESSION_REFERENCE.md#6-structured-form--an-object-instead-of-a-string).
`arithmetic` accepts `+` `-` `*` `/` `%` as its `operation`, and `world_property` reads world
information (`time`, `day`, `moon_phase`).

### The short string form

Skipping the JSON hierarchy, an expression can be written directly as a string. It holds
more than a single number - logical operations work too - which is why this system calls
it a **recipe script**.

```json
"condition": "nbt('S', 'energy') > 5000",
"chance": "{ nbt('energy') / 100000.0 } * 0.8"
```

## 10. Recipe inheritance

Put shared properties on an `abstract` recipe and refer to it from others with `parent`.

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

- `inputs`, `outputs` and `conditions` are joined: the parent's entries come first, then the child's
- Every other key (`duration`, `decorators`, `tiers`, ...) is copied from the parent only when the child has none. A child that writes its own `decorators` does not get the parent's
- `registryName`, `parent` and `abstract` are not inherited. An `abstract` recipe is never loaded as a recipe
- `parent` is looked up by `registryName` across all recipe files. A name that matches nothing logs a warning and the recipe loads without the parent's contents

## 11. One recipe per material (`forEach`)

`forEach` turns one recipe into many: one for each combination of its variables. Use it to make a
plate from every ingot the ore dictionary knows.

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

With `ingotIron`, `ingotGold` and `ingotCopper` in the ore dictionary and `plateGold` and `plateCopper`
beside them, this loads `press_plate_Copper` (100 ticks) and `press_plate_Gold` (400 ticks). Iron is left
out by `except`.

Each key of `forEach` is a variable. Its value is one of three things:

| Value | Takes | `{m}` becomes, for `ingotIron` |
|---|---|---|
| `"ingot*"` | every ore dictionary name the pattern matches. `*` stands for any text | `ingotIron` |
| `{ "material": "ingot*" }` | what `*` matched in each such name. The pattern has exactly one `*` | `Iron` |
| `["Iron", "Gold"]`, `[1, 2, 3]` | the values written, in that order | the value |

- Write `{m}` inside any string of the recipe to put in the variable's value. A string that is only `"{t}"` and a number value gives a number, so `"duration": "{t}"` works
- Several variables make every combination: `"forEach": { "m": ["Iron", "Gold"], "t": [1, 2] }` makes four recipes
- Each recipe is named `<registryName>_<values>`, the values kept as written (spaces become `_`, other symbols are dropped) and joined with `_` in the order the variables are written: `press_plate_Gold`, `r_Iron_2`
- When a combination builds an `ore` name that the ore dictionary does not have (`plateIron` above), that combination is skipped and the log says so. It is not an error, because the materials differ from pack to pack
- `except` lists values to leave out. A combination is left out when any of its values is in the list
- `overrides` replaces keys for some values. Each entry names its values in `for` (one or a list); its other keys replace the recipe's keys. A combination takes every entry that names any of its values, later entries winning. `"overrides": { "Gold": { "duration": 400 } }` is the short form for one value per entry
- `forEach`, `except` and `overrides` are inherited like other keys, so a `forEach` on an `abstract` recipe expands in each child under the child's name ([inheritance](#10-recipe-inheritance))
- Recipes expand when the game finishes loading and on `/dmb reload`, once every mod has filled the ore dictionary. NEI shows each expanded recipe as an ordinary one

These go to `errors.txt` with the key they are at, and the recipe loads nothing:

- a variable name that is not letters, digits and `_`, or a value of the wrong kind
- a `{x}` that names no variable. Braces around anything other than a plain name, such as NBT text, are left alone

When every variable is a written list, a value in `for` that none of them takes is a typo: it goes to `errors.txt`, and the other recipes still load. With a variable over the ore dictionary it is not checked, because a material can be missing from one pack only (`Platinum` in the example above).

## 12. Old keys

These keys were renamed. Files are written with the new keys only. The old keys still load, with a warning in the log.

| Old key | New key | Where |
|---|---|---|
| `machine` | `group` | recipe, top of the file |
| `time` | `duration` | recipe |
| `input` | `inputs` | recipe |
| `output` | `outputs` | recipe |
| `condition` | `conditions` | recipe |
| `tier` | `tiers` | recipe |
| `localizedName` | `name` | recipe |
| `pertick` | `perTick` | input / output |
| `nbtmatch` | `nbtMatch` | input / output |
| `nbtlist` | `nbtList` | input / output |
| `pool` (elements are `{ "weight", "output": {...} }`) | `outputs` (each element carries `weight` and the output's keys flat) | `weighted_random` |
| `selections` | `symbol` + `outputs` ([decorator](./DECORATORS.md#4-random_block_output)) | `random_block_output` |

- When only the old key is present, it is read as the new key
- When both are present, the new key wins and the old one is ignored
- The warning is one line per old key per recipe reload. It does not go to `errors.txt`, because the recipe still loads and runs
- Some words mean different things in different places. The `condition` of a `requirement` decorator (one expression) is not the recipe's `condition`, and keeps its name
- `nbtMatch`, `nbtList` and `perTick` are the correct spellings. The all-lowercase forms are old keys

## 13. How recipes look in NEI

A recipe reads left to right: inputs, an arrow, outputs. Each side wraps after three columns.
The name sits at the top left with the tier buttons beside it, and the structures that run the
recipe sit at the top right as small icons; clicking one opens that structure's page. Several
recipes fit on one NEI page when they are short enough.

- Below the arrow is the work, as `Work 200` over `(10 s)`. A `duration` is work, not time, so the seconds are those at speed 1 and change with the machine's speed, as the arrow's tooltip says
- Energy is a bar beside the items, with its amount (`80 RF/t × Work 200`, or a total) as a line below the recipe
- Below the recipe, each piece of information is one line with an icon: the dimension (its own icon), a required tier (anvil), weather (water bucket), biome (sapling), blocks (stone), other conditions (comparator), redstone and similar text-only IO (redstone), and decorators that add no outputs (book). The full wording is in the tooltip
- A chance is a small percentage at the top-left of an output slot
- An item output that writes NBT is shown with it applied, so its name and enchantments read as usual. Holding Shift over it lists the rest of the NBT
- A `structure` input or output is drawn as a small turning 3D picture of its pattern; clicking it opens the pattern's page (needs BlockRenderer6343, otherwise one of its blocks stands in). A pattern of only air, which clears blocks, shows "Air" instead of a picture
- Amounts and durations written as expressions are worked out at the picked tier ([NEI and expressions](./EXPRESSION_REFERENCE.md#how-this-looks-in-nei))
- Combined conditions read `(A) and (B)`, `(A) or (B)` and `not (A)`. `xor`, `nand` and `nor` read `nand(A, B)`
- A biome condition lists its names and tags, then ranges such as `temp[0.5, ]`. An empty side has no limit
- The tooltip of an item or fluid says "Every tick" or "Every 20 ticks" for `perTick`, and "Not consumed (catalyst)" for `consume: false`. An `optional` block says "(optional)"
