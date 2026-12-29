# Decorators

Decorators add extra behavior during or at the end of a recipe, such as success chances, bonus outputs, weighted draws, block harvesting, and catalyst requirements. They support the same three writing forms as conditions (explicit `type`, type as key, or inferred from properties).

## Related Documentation

- [Recipe JSON Reference](./format.md)
- [Conditions](./conditions.md)
- [Expression Reference and Examples](./expressions.md)
- [Structure IO Reference](../structures/structure-io.md)

---

## 1. Decorator Types and Basic Format

| `type` | Behavior | Keys Used for Inference |
|---|---|---|
| `chance` | Sets recipe success rate (produces nothing on failure) | `chance` |
| `bonus` | Produces extra outputs with a probability | `chance` + `outputs` |
| `weighted_random` | Draws outputs from a weighted list | `outputs` (entries with `weight`) / `rolls` |
| `requirement` | Checks extra conditions or catalysts while running ([§5](#5-the-requirement-decorator)) | `condition` / `requirements` |
| `harvest_block` | Mines removed blocks and collects their drops ([§4](#4-mining-blocks-with-harvest_block)) | `fortune` / `silkTouch` / `shear` / `harvestLevel` |
| `per_position_probability` | Replaces a block output per coordinate with a probability | `chance` + `symbol` + `output` |
| `bonus_block_output` | Places additional block outputs with a probability | `chance` + `outputs` (first entry has `type: "block"`) |
| `random_block_output` | Picks `count` cells of a symbol and places one block per cell by weight ([§3](#3-block-decorators-and-when-to-use-each-advanced)) | `symbol` + `outputs` (without `chance`) |

```json
"decorators": [
  {
    "chance": 0.5
  },
  {
    "bonus": {
      "chance": 0.1,
      "outputs": [{ "item": "minecraft:diamond", "amount": 1 }]
    }
  },
  {
    "type": "weighted_random",
    "outputs": [
      { "weight": 70, "item": "minecraft:flint",  "amount": 1 },
      { "weight": 30, "item": "minecraft:gravel", "amount": 1 }
    ]
  }
]
```

- In `weighted_random`, omitting `rolls` defaults to `1`, and omitting `weight` defaults to `1`.
- Total weights in one `outputs` list (`weighted_random` or `random_block_output`) are capped at `2147483647` (weights `<= 0` are excluded).
- In `per_position_probability`, `output` needs its own `symbol`. In `bonus_block_output`, each entry in `outputs` needs both its own `symbol` and `"type": "block"`; omitting `"type": "block"` prevents the recipe from loading.
- In `per_position_probability` and `bonus_block_output`, `chance` is required; omitting it or setting it to `null` causes a load error.
- `chance` accepts expressions as well as numbers (for example, `"chance": "0.1 + tier * 0.05"`). Machine stats such as `tier` are fixed at recipe start, so modifying the structure mid-run does not change the chance ([Expression Reference](./expressions.md#6-supported-fields-and-evaluation-timing)).

---

## 2. Random Draws and Batch Scaling (Advanced)

Instead of carrying mutable RNG state, decorators draw from the machine's evaluation seed. This guarantees the following properties:

| Property | Behavior |
|---|---|
| Consistent within a run | Repeated checks return the same outcome, even across save/load or chunk reloads |
| Varies between runs | Start tick and recipe count are mixed into the seed, so the next run rolls fresh |
| Varies between machines | The machine's coordinates are mixed into the seed |
| Varies per block position | `per_position_probability` and `random_block_output` also mix in block coordinates |
| Independent per decorator | Each index in `decorators` uses its own stream (non-rolling decorators like `requirement` and `harvest_block` also count toward the index). Two `bonus` entries roll independently |

> [!NOTE]
> A recipe's `chance` rolls once per run and remembers the result. Waiting for full output ports does not reroll it.

### Interaction with Batch Size

Because a batch size of `n` bundles `n` recipe runs into one operation, **rolls also happen `n` times**:

- `bonus` / `bonus_block_output`: Rolls `n` times and outputs once per hit.
- `weighted_random`: Draws `rolls × n` outputs.
- `random_block_output`: Picks `count × n` cells (if this exceeds available candidate cells, fills all candidates without error).
- `per_position_probability`: **Does not scale with batch** because it decides per cell whether to replace.

When `chance` or `count` is an expression, it re-evaluates on each of the `n` iterations. Expressions containing `random()` can vary between iterations, so totals may not be an exact multiple of `n`.

> [!TIP]
> **Do not multiply by `batch` in your expression.** The mod applies batch scaling automatically; writing `"count": "5 * batch"` applies it twice.

---

## 3. Block Decorators and When to Use Each (Advanced)

### `random_block_output`

Picks `count` cells of a symbol and places one block on each cell by weighted draw:

```json
{
  "type": "random_block_output",
  "symbol": "O",
  "count": 2,
  "outputs": [
    { "weight": 3, "replace": "minecraft:glass", "block": "minecraft:stained_glass:14" },
    { "weight": 1, "replace": "minecraft:glass", "block": "minecraft:stained_glass:11" }
  ]
}
```

| Key | Default | Meaning |
|---|---|---|
| `symbol` | Required | Symbol whose cells are candidates |
| `count` | All candidate cells | Number of cells to place on (accepts expressions) |
| `outputs` | Required | Array of block outputs (each entry's `weight` defaults to `1`) |

- **Candidate cells** are cells of `symbol` where at least one entry in `outputs` can be placed (when `replace` is set, only cells holding that block).
- The machine picks `count` candidates and rolls independently on each cell among **only the outputs valid for that cell**, so one run can produce a mix of blocks.
- Omitting `count` places on every candidate cell (useful for painting a whole floor by weight). If `count` exceeds candidate count, all candidates are filled.
- Entries in `outputs` may include `symbol`, but a mismatch with the decorator's `symbol` causes a load error.
- The legacy `selections` key still loads with a warning.

### Picking One Block Type per Run (Using `weighted_random` Instead)

To pick **only one block type for the entire run** rather than rolling per cell, put block outputs inside `weighted_random`:

```json
{
  "type": "weighted_random",
  "outputs": [
    { "weight": 3, "symbol": "O", "replace": "minecraft:glass", "block": "minecraft:stained_glass:14" },
    { "weight": 1, "symbol": "O", "replace": "minecraft:glass", "block": "minecraft:stained_glass:11" }
  ]
}
```

If the chosen output cannot be placed (for example, no cell matches `replace`), nothing is placed and no reroll occurs. `structure` outputs also work in `weighted_random` (to roll a different pattern per placement spot, use `alternatives` in Structure IO instead).

---

## 4. Mining Blocks with `harvest_block`

Collects drops from blocks removed or overwritten by block IO instead of deleting them. Applies to both blocks consumed by inputs and blocks overwritten by outputs.

```json
"decorators": [
  { "type": "harvest_block", "harvestLevel": 2, "fortune": 3 }
]
```

| Key | Default | Meaning |
|---|---|---|
| `harvestLevel` | `0` (number or expression) | Refuses to start if any target block requires a higher harvest level |
| `fortune` | `0` | Fortune level applied to drops |
| `silkTouch` | `false` | Silk Touch (collects the block itself) |
| `shear` | `false` | Shears (collects `IShearable` blocks such as leaves and vines intact) |

### When Harvesting Happens

| Moment | Action |
|---|---|
| Before recipe start | Checks input and output cells; refuses to start if any block exceeds `harvestLevel` |
| Right before removing inputs | Mines blocks removed by `consume: true` block inputs (drops are delivered on completion with other outputs, waiting if ports are full) |
| Right before placing outputs | Mines blocks overwritten by block outputs (they go in after the other outputs, and overflow that does not fit in ports drops into the world) |

> [!WARNING]
> **`harvestLevel` defaults to `0` (wooden pickaxe).** Forgetting it prevents the recipe from starting if even one iron ore (level 1) is present (omitting it logs a warning on load). Because expressions are supported, `"harvestLevel": "tier"` lets higher tiers mine harder blocks.

If both `silkTouch` and `shear` are `true`, `silkTouch` takes priority.

---

## 5. The `requirement` Decorator

Specifies `condition` (an additional condition), `requirements` (catalysts), or both:

```json
"decorators": [
  {
    "type": "requirement",
    "condition": "tier.glass >= 2",
    "requirements": [
      { "item": "minecraft:redstone", "amount": 10 },
      { "energy": 10000 }
    ]
  }
]
```

- Each entry in `requirements` uses input syntax and is **not consumed**. It is checked at start and every tick while running; if missing, the recipe stops.
- You can achieve the same effect with `"inputs": [ { "item": "minecraft:redstone", "amount": 10, "consume": false } ]`. Using `requirement` lets you share catalysts on a `parent` recipe (note that if a child defines its own `decorators`, it replaces the parent's `decorators`).
- This is unrelated to structure JSON `requirements` (which specify required port counts).

---

## 6. How Decorators Appear in NEI

Decorators that add outputs place slots in the recipe output area with a percentage in the top-left corner and a description line in the tooltip. Decorators that do not add outputs appear as a single info line with a book icon at the bottom of the recipe.

| `type` | Visual Example | Tooltip Line |
|---|---|---|
| `chance` | `25%` on all guaranteed outputs | `Success chance 25% (no output on failure)` |
| `bonus` | `10%` on each entry in `outputs` | (No extra line; chance is shown in the corner `%`) |
| `weighted_random` | Weight ratio (`70%` / `30%`) on each entry in `outputs` | `Outputs 1 of the following by weight (70 / 30):` |
| `requirement` | Catalysts appear in inputs with a dashed border and `C` mark; condition appears as info line `Additional condition: *condition*` | None |
| `harvest_block` | Info line `Mines blocks and outputs drops (Fortune 3, up to harvest level 2)` | None |
| `per_position_probability` | `5%` on `output` | `Each L cell becomes this with 5% chance:` |
| `bonus_block_output` | `50%` on each entry in `outputs` | `50% chance of these extra blocks:` |
| `random_block_output` | Weight ratio on each entry in `outputs` | `Picks 2 cell(s) of O and places one of these on each, by weight (3 / 1):` |

- Expression-based `chance` values evaluate at the selected tier while keeping the raw expression in the tooltip (shows `?%` if it cannot be calculated from tier alone).
- `harvest_block` does not list drop items because drops depend on the target blocks.
- `consume: false` inputs display as catalysts in the same way.
- Searching NEI for an item or block also finds recipes that output or place it through decorators.
